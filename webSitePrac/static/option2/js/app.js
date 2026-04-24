// js/app.js
// ===== 서버 API 기본 설정 =====
// 아래 URL 규칙은 "추천안"입니다.
// - POST   /api/users/{userId}/lines (추가)
// - PATCH  /api/users/{userId}/lines/{lineNumber} (수정)
// - DELETE /api/users/{userId}/lines/{lineNumber} (삭제)
// - POST   /api/users/{userId}/draw (그리기)
const API_BASE = "http://localhost:8080";

// ⚠️ 이 값들은 서버 enum 이름과 반드시 일치해야 합니다.
// UserRequestDTO는 displayMode/executionPolicy를 enum으로 받는 구조입니다.
const EXEC_REALTIME = "REALTIME";
const EXEC_MANUAL   = "MANUAL";

// displayMode도 서버 enum 이름에 맞춰야 합니다.
// 아래는 "그럴 가능성이 높은" 이름으로 넣어둔 것이고,
// 서버의 DisplayMode enum이 다르면 value를 바꿔야 합니다.
const DISPLAY_REPO_A = "REPO_A";
const DISPLAY_REPO_B = "REPO_B";
const DISPLAY_BOTH   = "BOTH";

// ===== DOM =====
const editorRoot = document.getElementById("editor-root");
const realtimeToggle = document.getElementById("realtime-toggle");
const drawBtn = document.getElementById("draw-btn");
const displayModeSelect = document.getElementById("display-mode");
const userIdInput = document.getElementById("user-id");

const repoAEl = document.getElementById("repo-a");
const repoBEl = document.getElementById("repo-b");

const canvas = document.getElementById("diagram-canvas");
const overlay = document.getElementById("diagram-overlay");
const ctx = canvas.getContext("2d");

// ===== 상태 =====
let lineCount = -1;
// lineNumber -> lastSentContent (수정 감지 및 생성/수정 판단용)
const lastSentMap = new Map();

// ===== 공통 유틸 =====
function getUserId() {
    const v = (userIdInput.value || "").trim();
    // userId가 비어있으면 요청 자체가 의미없으니, 최소한의 안전장치
    return v.length > 0 ? v : null;
}

function getExecutionPolicy() {
    return realtimeToggle.checked ? EXEC_REALTIME : EXEC_MANUAL;
}

function getDisplayMode() {
    return displayModeSelect.value;
}

function setDrawButtonVisibility() {
    // 실시간 OFF일 때만 Draw 버튼 표시
    const isRealtime = realtimeToggle.checked;
    drawBtn.style.display = isRealtime ? "none" : "inline-block";
}

function resizeCanvasToContainer() {
    // CSS로 width/height가 100%여도 캔버스 실제 픽셀 크기는 별도라서 맞춰줘야 선명합니다.
    const rect = canvas.getBoundingClientRect();
    const dpr = window.devicePixelRatio || 1;
    canvas.width = Math.floor(rect.width * dpr);
    canvas.height = Math.floor(rect.height * dpr);
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
}

window.addEventListener("resize", () => {
    resizeCanvasToContainer();
});

// ===== 라인 UI 생성/관리 =====
function createLineItem(lineNumber, initialValue = "") {
    const item = document.createElement("div");
    item.className = "line-item";
    item.id = `item-${lineNumber}`;

    item.innerHTML = `
    <div class="line-wrapper">
      <div class="line-number">${lineNumber}</div>
      <input type="text" class="input-field" id="input-${lineNumber}" placeholder="내용을 입력하세요..." />
      <button class="delete-line-btn" aria-label="delete" title="삭제">×</button>
    </div>
    <div id="res-${lineNumber}" class="response-msg"></div>
  `;

    const inputEl = item.querySelector(`#input-${lineNumber}`);
    const deleteBtn = item.querySelector(".delete-line-btn");

    inputEl.value = initialValue;

    // Enter/Tab 처리
    inputEl.addEventListener("keydown", async (e) => {
        // Tab 들여쓰기(기존 로직 유지)
        if (e.key === "Tab") {
            e.preventDefault();
            const isIndented = inputEl.classList.contains("indent-1");
            if (e.shiftKey) {
                if (isIndented) inputEl.classList.remove("indent-1");
            } else {
                if (!isIndented) inputEl.classList.add("indent-1");
            }
            return;
        }

        // Enter: 해당 줄 확정 -> POST 또는 PATCH 전송
        if (e.key === "Enter") {
            e.preventDefault();
            const text = inputEl.value.trim();
            if (text === "") return;

            const ok = await handleLineSave(lineNumber, text, { reason: "enter" });
            if (!ok) {
                inputEl.select();
                return;
            }

            // 다음 줄로 이동/생성
            if (lineNumber === lineCount) addNewLine();
            else focusLine(lineNumber + 1);
        }
    });

    // 수정(Update) 처리: 포커스 빠질 때 값이 바뀌었으면 PATCH 전송
    inputEl.addEventListener("blur", async () => {
        const text = inputEl.value.trim();
        if (text === "") return;

        const lastSent = lastSentMap.get(lineNumber);
        // 이미 한번 전송된 적이 있고(isUpdate), 내용이 변경된 경우에만 PATCH 호출
        if (lastSent !== undefined && lastSent !== text) {
            await handleLineSave(lineNumber, text, { reason: "update" });
        }
    });

    // 삭제(Delete) 처리
    deleteBtn.addEventListener("click", async () => {
        await deleteLine(lineNumber);
    });

    return item;
}

function addNewLine(initialValue = "") {
    lineCount += 1;
    const item = createLineItem(lineCount, initialValue);
    editorRoot.appendChild(item);
    const input = document.getElementById(`input-${lineCount}`);
    input.focus();
}

function focusLine(lineNumber) {
    const input = document.getElementById(`input-${lineNumber}`);
    if (input) input.focus();
}

function showLineStatus(lineNumber, type, msg) {
    const res = document.getElementById(`res-${lineNumber}`);
    if (!res) return;
    res.style.display = "block";
    res.className = "response-msg";
    if (type === "loading") res.innerText = "⏳ 분석 중.";
    if (type === "success") {
        res.className = "response-msg status-success";
        res.innerText = "✅ " + msg;
    }
    if (type === "error") {
        res.className = "response-msg status-error";
        res.innerText = "❌ " + msg;
    }
}

// ===== 서버 통신 =====
function buildDto(lineNumber, content) {
    return {
        displayMode: getDisplayMode(),
        executionPolicy: getExecutionPolicy(),
        content,
        lineNumber
    };
}

/**
 * 생성(POST)과 수정(PATCH)을 분리하여 처리하는 저장 핸들러
 */
async function handleLineSave(lineNumber, content, { reason }) {
    const userId = getUserId();
    if (!userId) {
        showLineStatus(lineNumber, "error", "User ID를 먼저 입력하세요.");
        userIdInput.focus(); // 보완: ID 입력창으로 포커스
        return false;
    }

    showLineStatus(lineNumber, "loading");

    const dto = buildDto(lineNumber, content);

    // 이전에 서버에 전송한 적이 있는지 확인 (Map에 값이 있으면 수정, 없으면 생성)
    const isUpdate = lastSentMap.has(lineNumber);
    const method = isUpdate ? "PATCH" : "POST";

    // 생성 시에는 목록(/lines)에, 수정 시에는 특정 항목(/lines/{num})에 요청
    const url = `${API_BASE}/api/users/${encodeURIComponent(userId)}/lines/${lineNumber}`;

    try {
        const response = await fetch(url, {
            method: method,
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(dto)
        });

        const data = await safeJson(response);

        if (!response.ok) {
            showLineStatus(lineNumber, "error", data?.message || "서버 오류");
            return false;
        }

        // 전송 성공 → lastSent 갱신
        lastSentMap.set(lineNumber, content);

        // 라인별 메세지
        showLineStatus(lineNumber, "success", data?.message || (isUpdate ? "수정 반영" : "입력 반영"));

        // 실시간 모드면 즉시 렌더링, 수동 모드면 Draw 눌렀을 때만 전체 렌더링
        if (getExecutionPolicy() === EXEC_REALTIME) {
            applyServerState(data);
        }

        return true;
    } catch (e) {
        showLineStatus(lineNumber, "error", "서버 연결 실패");
        return false;
    }
}

async function deleteLine(lineNumber) {
    const userId = getUserId();
    if (!userId) {
        showLineStatus(lineNumber, "error", "User ID를 먼저 입력하세요.");
        return false;
    }

    // DELETE는 body를 안 쓰는 게 호환성이 좋아서(프록시/서버 설정 이슈),
    // displayMode/executionPolicy는 query로 보냅니다.
    const displayMode = getDisplayMode();
    const executionPolicy = getExecutionPolicy();

    showLineStatus(lineNumber, "loading");

    try {
        const url =
            `${API_BASE}/api/users/${encodeURIComponent(userId)}/lines/${lineNumber}` +
            `?displayMode=${encodeURIComponent(displayMode)}` +
            `&executionPolicy=${encodeURIComponent(executionPolicy)}`;

        const response = await fetch(url, { method: "DELETE" });
        const data = await safeJson(response);

        if (!response.ok) {
            showLineStatus(lineNumber, "error", data?.message || "삭제 실패");
            return false;
        }

        // UI에서 제거 (라인 번호는 유지: gap 허용)
        const item = document.getElementById(`item-${lineNumber}`);
        if (item) item.remove();

        lastSentMap.delete(lineNumber);

        // 실시간 모드면 즉시 렌더링
        if (getExecutionPolicy() === EXEC_REALTIME) {
            applyServerState(data);
        }

        return true;
    } catch (e) {
        showLineStatus(lineNumber, "error", "서버 연결 실패");
        return false;
    }
}

/**
 * 수동 모드 전용: 전체 라인 수집 및 그리기 요청
 */
async function drawAll() {
    const userId = getUserId();
    if (!userId) {
        alert("User ID를 먼저 입력해주세요.");
        userIdInput.focus();
        return;
    }

    resizeCanvasToContainer();
    overlay.style.display = "none";

    // 보완: 현재 에디터에 있는 모든 라인 수집
    const allLines = [];
    for (let i = 0; i <= lineCount; i++) {
        const input = document.getElementById(`input-${i}`);
        if (input && input.value.trim() !== "") {
            allLines.push({
                lineNumber: i,
                content: input.value.trim(),
                isIndented: input.classList.contains("indent-1")
            });
        }
    }

    // 수동 모드 DTO 구성
    const dto = {
        displayMode: getDisplayMode(),
        executionPolicy: EXEC_MANUAL,
        lines: allLines // 보완: 전체 데이터 포함
    };

    try {
        const response = await fetch(
            `${API_BASE}/api/users/${encodeURIComponent(userId)}/draw`,
            {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify(dto)
            }
        );

        const data = await safeJson(response);

        if (!response.ok) {
            // 어디에 표시할지 애매해서 0번 줄에 표시
            showLineStatus(0, "error", data?.message || "Draw 실패");
            return;
        }

        applyServerState(data);
    } catch (e) {
        showLineStatus(0, "error", "서버 연결 실패");
    }
}

async function safeJson(response) {
    try {
        return await response.json();
    } catch {
        return null;
    }
}

// ===== 서버 응답 → Repo/Diagram 렌더링 =====
// 서버 응답 포맷은 네가 구현할 거라 했으니,
// 아래 키들은 "권장"이며, 실제 응답에 맞춰 여기만 살짝 바꾸면 됩니다.
function applyServerState(data) {
    // 1) Repo 렌더
    // 권장 응답 예시:
    // data.repoA, data.repoB: [{ lineNumber, details }, ...] 또는 문자열
    updateRepoView(repoAEl, data?.repoA);
    updateRepoView(repoBEl, data?.repoB);

    // 2) Diagram 렌더
    // 권장 응답 예시:
    // data.diagram: { nodes:[{id,x,y,w,h,label}], edges:[{from,to}] }
    if (data?.diagram) {
        overlay.style.display = "none";
        renderDiagram(data.diagram);
    } else {
        overlay.style.display = "flex";
        clearCanvas();
    }
}

function updateRepoView(container, repoData) {
    if (!container) return;

    // displayMode에 따라 숨길 수도 있음(클라에서도 한번 더 안전하게)
    const mode = getDisplayMode();
    if (container.id === "repo-a" && mode === DISPLAY_REPO_B) {
        container.innerHTML = `<p class="repo-empty">DisplayMode가 Repo B only 입니다.</p>`;
        return;
    }
    if (container.id === "repo-b" && mode === DISPLAY_REPO_A) {
        container.innerHTML = `<p class="repo-empty">DisplayMode가 Repo A only 입니다.</p>`;
        return;
    }

    if (!repoData) {
        container.innerHTML = `<p class="repo-empty">표시할 데이터가 없습니다.</p>`;
        return;
    }

    // 문자열이면 그대로 프리뷰
    if (typeof repoData === "string") {
        container.innerHTML = `<pre class="storage-details" style="margin:0;">${escapeHtml(repoData)}</pre>`;
        return;
    }

    // 배열이면 카드 렌더
    if (Array.isArray(repoData)) {
        if (repoData.length === 0) {
            container.innerHTML = `<p class="repo-empty">표시할 데이터가 없습니다.</p>`;
            return;
        }

        container.innerHTML = "";
        for (const it of repoData) {
            const card = document.createElement("div");
            card.className = "storage-card";
            const ln = it.lineNumber ?? it.lineNum ?? "-";
            const details = it.details ?? JSON.stringify(it, null, 2);
            card.innerHTML = `
        <div class="storage-line">Line Reference: ${ln}</div>
        <div class="storage-details">${escapeHtml(details)}</div>
      `;
            container.appendChild(card);
        }
        return;
    }

    // 그 외 객체면 JSON 출력
    container.innerHTML = `<pre class="storage-details" style="margin:0;">${escapeHtml(JSON.stringify(repoData, null, 2))}</pre>`;
}

function escapeHtml(str) {
    return String(str)
        .replaceAll("&", "&amp;")
        .replaceAll("<", "&lt;")
        .replaceAll(">", "&gt;")
        .replaceAll('"', "&quot;")
        .replaceAll("'", "&#039;");
}

// ===== Diagram(Canvas) 렌더링: CSR =====
function clearCanvas() {
    resizeCanvasToContainer();
    ctx.clearRect(0, 0, canvas.width, canvas.height);
}

function renderDiagram(diagram) {
    resizeCanvasToContainer();
    ctx.clearRect(0, 0, canvas.width, canvas.height);

    const nodes = Array.isArray(diagram.nodes) ? diagram.nodes : [];
    const edges = Array.isArray(diagram.edges) ? diagram.edges : [];

    // 노드 index
    const map = new Map();
    for (const n of nodes) map.set(n.id, n);

    // 선(관계) 먼저
    for (const e of edges) {
        const a = map.get(e.from);
        const b = map.get(e.to);
        if (!a || !b) continue;

        const ax = (a.x ?? 0) + (a.w ?? 120) / 2;
        const ay = (a.y ?? 0) + (a.h ?? 60) / 2;
        const bx = (b.x ?? 0) + (b.w ?? 120) / 2;
        const by = (b.y ?? 0) + (b.h ?? 60) / 2;

        ctx.beginPath();
        ctx.moveTo(ax, ay);
        ctx.lineTo(bx, by);
        ctx.stroke();
    }

    // 노드(엔티티 박스)
    for (const n of nodes) {
        const x = n.x ?? 20;
        const y = n.y ?? 20;
        const w = n.w ?? 140;
        const h = n.h ?? 70;
        const label = n.label ?? n.id ?? "Entity";

        ctx.strokeRect(x, y, w, h);
        ctx.font = "14px monospace";
        ctx.fillText(label, x + 10, y + 24);
    }
}

// ===== 초기화 =====
function init() {
    setDrawButtonVisibility();
    resizeCanvasToContainer();

    // 이벤트
    realtimeToggle.addEventListener("change", () => {
        setDrawButtonVisibility();
    });

    displayModeSelect.addEventListener("change", () => {
        // displayMode는 다음 요청부터 반영되며,
        // 실시간 모드면 "다음 입력" 때 repo/diagram이 다시 그려질 겁니다.
    });

    drawBtn.addEventListener("click", () => {
        drawAll();
    });

    // 0번 줄 생성
    addNewLine("");
}

init();