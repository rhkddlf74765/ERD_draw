export const state = {
    lineCount: 0,
    drawMode: true, // true: 실시간(ON), false: 수동(OFF)
    workspaceId: "local-dev-workspace",
    clientId: (crypto?.randomUUID?.() ?? String(Date.now())),
    version: 0,

    // 서버가 내려줄 수 있는 데이터(선택)
    repoA: null,
    repoB: null,
    diagram: null,
};
