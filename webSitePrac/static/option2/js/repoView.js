function clear(el) {
    while (el.firstChild) el.removeChild(el.firstChild);
}

/**
 * Repo Viewer 렌더링
 * - 새 응답 포맷(권장): repoA.items / repoB.items
 * - 하위 호환: allEntities 가 오면 그걸 카드로 렌더링
 */
export function renderRepo(containerEl, repoDto, fallbackAllEntities) {
    clear(containerEl);

    // 1) 권장 포맷: repoDto.items
    const items = repoDto?.items;

    if (Array.isArray(items) && items.length > 0) {
        for (const item of items) {
            const card = document.createElement("div");
            card.className = "storage-card";
            card.innerHTML = `
        <div class="storage-line">${escapeHtml(item.line ?? item.lineNum ?? "")}</div>
        <div class="storage-details">${escapeHtml(item.details ?? item.text ?? item.title ?? "")}</div>
      `;
            containerEl.appendChild(card);
        }
        return;
    }

    // 2) 하위 호환: allEntities
    if (Array.isArray(fallbackAllEntities) && fallbackAllEntities.length > 0) {
        for (const entity of fallbackAllEntities) {
            const card = document.createElement("div");
            card.className = "storage-card";
            card.innerHTML = `
        <div class="storage-line">Line Reference: ${escapeHtml(entity.lineNum ?? "")}</div>
        <div class="storage-details">${escapeHtml(entity.details ?? "")}</div>
      `;
            containerEl.appendChild(card);
        }
        return;
    }

    // 3) 아무 것도 없으면 빈 상태
    const p = document.createElement("p");
    p.className = "repo-empty";
    p.textContent = "표시할 데이터가 없습니다.";
    containerEl.appendChild(p);
}

function escapeHtml(v) {
    const s = String(v ?? "");
    return s
        .replaceAll("&", "&amp;")
        .replaceAll("<", "&lt;")
        .replaceAll(">", "&gt;")
        .replaceAll('"', "&quot;")
        .replaceAll("'", "&#039;");
}
