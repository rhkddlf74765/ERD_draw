/**
 * ERD Editor Logic
 */

let lineCount = 0;
const API_URL = 'http://localhost:8080/api/test-input';

// DOM Elements
const realtimeToggle = document.getElementById('realtime-toggle');
const drawBtn = document.getElementById('draw-btn');
const editorRoot = document.getElementById('editor-root');
const storageView = document.getElementById('storage-view');

// 초기 이벤트 바인딩
document.addEventListener('DOMContentLoaded', () => {
    initFirstLine();
    realtimeToggle.addEventListener('change', toggleDrawMode);
    drawBtn.addEventListener('click', handleDrawAll);
});

function initFirstLine() {
    const firstInput = document.getElementById('input-0');
    if (firstInput) {
        firstInput.addEventListener('keydown', (e) => handleKeyDown(e, 0));
    }
}

function toggleDrawMode() {
    const isRealtime = realtimeToggle.checked;
    drawBtn.style.display = isRealtime ? "none" : "inline-block";
}

async function handleKeyDown(event, currentLine) {
    const inputEl = event.target;

    // Tab 키 처리 (들여쓰기)
    if (event.key === 'Tab') {
        event.preventDefault();
        if (event.shiftKey) {
            inputEl.classList.remove('indent-1');
        } else {
            inputEl.classList.add('indent-1');
        }
        return;
    }

    // Enter 키 처리
    if (event.key === 'Enter') {
        event.preventDefault();
        const val = inputEl.value.trim();
        if (val === "") return;

        if (realtimeToggle.checked) {
            const isSuccess = await sendToServer(val, currentLine);
            if (isSuccess) proceedToNextLine(currentLine);
            else inputEl.select();
        } else {
            proceedToNextLine(currentLine);
        }
    }
}

function proceedToNextLine(currentLine) {
    if (currentLine === lineCount) {
        addNewLine();
    } else {
        const nextInput = document.getElementById(`input-${currentLine + 1}`);
        if (nextInput) nextInput.focus();
    }
}

function addNewLine() {
    lineCount++;
    const newItem = document.createElement('div');
    newItem.className = 'line-item';
    newItem.id = `item-${lineCount}`;

    newItem.innerHTML = `
        <div class="line-wrapper">
            <div class="line-number">${lineCount}</div>
            <input type="text" class="input-field" id="input-${lineCount}">
        </div>
        <div id="res-${lineCount}" class="response-msg"></div>
    `;

    editorRoot.appendChild(newItem);

    const nextInput = document.getElementById(`input-${lineCount}`);
    nextInput.addEventListener('keydown', (e) => handleKeyDown(e, lineCount));
    nextInput.focus();
}

async function handleDrawAll() {
    const inputs = document.querySelectorAll('.input-field');
    for (let i = 0; i < inputs.length; i++) {
        const val = inputs[i].value.trim();
        if (val !== "") {
            await sendToServer(val, i);
        }
    }
}

async function sendToServer(text, lineNumber) {
    const resView = document.getElementById(`res-${lineNumber}`);
    if (!resView) return false;

    resView.style.display = "block";
    resView.className = "response-msg";
    resView.innerText = "⏳ 분석 중...";

    try {
        const response = await fetch(API_URL, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
                content: text,
                lineNum: lineNumber
            })
        });

        const data = await response.json();

        if (response.ok) {
            resView.className = "response-msg status-success";
            resView.innerText = "✅ " + data.message;
            updateStorageView(data.allEntities);
            return true;
        } else {
            resView.className = "response-msg status-error";
            resView.innerText = "❌ " + (data.message || "오류가 발생했습니다.");
            return false;
        }
    } catch (err) {
        resView.className = "response-msg status-error";
        resView.innerText = "🚨 서버 연결 실패: 스프링 서버 상태를 확인하세요.";
        return false;
    }
}

function updateStorageView(entities) {
    if (!entities || entities.length === 0) return;

    storageView.innerHTML = "";
    entities.forEach(entity => {
        const card = document.createElement('div');
        card.className = 'storage-card';
        card.innerHTML = `
            <div class="storage-line">Line Reference: ${entity.lineNum}</div>
            <div class="storage-details">${entity.details}</div>
        `;
        storageView.appendChild(card);
    });
}