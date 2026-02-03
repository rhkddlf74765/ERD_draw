export function createDiagramRenderer(canvas, overlayEl) {
    const ctx = canvas.getContext("2d");
    const ro = new ResizeObserver(() => resizeCanvasToParent());
    ro.observe(canvas.parentElement);

    function resizeCanvasToParent() {
        const rect = canvas.parentElement.getBoundingClientRect();
        const dpr = window.devicePixelRatio || 1;

        canvas.width = Math.floor(rect.width * dpr);
        canvas.height = Math.floor(rect.height * dpr);

        canvas.style.width = `${Math.floor(rect.width)}px`;
        canvas.style.height = `${Math.floor(rect.height)}px`;

        ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    }

    resizeCanvasToParent();

    function render(diagram) {
        // diagram이 없으면 안내만
        if (!diagram || (!diagram.nodes?.length && !diagram.edges?.length)) {
            overlayEl.style.display = "flex";
            clear();
            return;
        }

        overlayEl.style.display = "none";
        clear();

        const nodes = diagram.nodes ?? [];
        const edges = diagram.edges ?? [];

        // edges 먼저
        for (const e of edges) {
            const from = nodes.find(n => n.id === e.from);
            const to = nodes.find(n => n.id === e.to);
            if (!from || !to) continue;

            const fx = (from.x ?? 50) + (from.w ?? 180) / 2;
            const fy = (from.y ?? 50) + 20;
            const tx = (to.x ?? 250) + (to.w ?? 180) / 2;
            const ty = (to.y ?? 250) + 20;

            ctx.beginPath();
            ctx.moveTo(fx, fy);
            ctx.lineTo(tx, ty);
            ctx.stroke();
        }

        // nodes
        for (const n of nodes) {
            const x = n.x ?? 50;
            const y = n.y ?? 50;
            const w = n.w ?? 180;
            const h = n.h ?? 44;

            ctx.strokeRect(x, y, w, h);
            ctx.fillText(String(n.label ?? n.id ?? "Node"), x + 10, y + 26);
        }
    }

    function clear() {
        const rect = canvas.getBoundingClientRect();
        ctx.clearRect(0, 0, rect.width, rect.height);
    }

    return { render };
}
