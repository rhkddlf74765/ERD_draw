const API_BASE = ""; // 같은 서버면 빈 문자열. (다르면 "http://localhost:8080")

async function request(url, { method, body } = {}) {
    const res = await fetch(API_BASE + url, {
        method,
        headers: body ? { "Content-Type": "application/json" } : undefined,
        body: body ? JSON.stringify(body) : undefined,
    });

    const data = await res.json().catch(() => ({}));
    if (!res.ok) return { ok: false, status: res.status, data };
    return { ok: true, status: res.status, data };
}

/** POST: 새로운 라인 추가 */
export function addLine(userId, content){
    return request(`/api/users/${encodeURIComponent(userId)}/lines`, {
        method: "POST",
        body: { content }, // 서버에서 새로운 lineNum을 할당하여 응답 가능
    });
}

/** PATCH: 기존 라인 내용 수정 */
export function updateLine(userId, lineNumber, content) {
    return request(`/api/users/${encodeURIComponent(userId)}/lines/${lineNumber}`, {
        method: "PATCH",
        body: { content },
    });
}

/** DELETE: 삭제 */
export function deleteLine(userId, lineNumber) {
    return request(`/api/users/${encodeURIComponent(userId)}/lines/${lineNumber}`, {
        method: "DELETE",
    });
}