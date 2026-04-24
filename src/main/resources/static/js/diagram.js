export function createDiagramRenderer(canvas, overlayEl) {
  const ctx = canvas.getContext('2d');
  const resizeObserver = new ResizeObserver(() => resizeCanvas());
  resizeObserver.observe(canvas.parentElement);

  function resizeCanvas() {
    const rect = canvas.parentElement.getBoundingClientRect();
    const dpr = window.devicePixelRatio || 1;

    canvas.width = Math.floor(rect.width * dpr);
    canvas.height = Math.floor(rect.height * dpr);
    canvas.style.width = `${Math.floor(rect.width)}px`;
    canvas.style.height = `${Math.floor(rect.height)}px`;
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
  }

  resizeCanvas();

  function clear() {
    const rect = canvas.getBoundingClientRect();
    ctx.clearRect(0, 0, rect.width, rect.height);
  }

  function drawArrow(fromX, fromY, toX, toY) {
    const headLength = 10;
    const angle = Math.atan2(toY - fromY, toX - fromX);

    ctx.beginPath();
    ctx.moveTo(fromX, fromY);
    ctx.lineTo(toX, toY);
    ctx.strokeStyle = '#64748b';
    ctx.lineWidth = 1.4;
    ctx.stroke();

    ctx.beginPath();
    ctx.moveTo(toX, toY);
    ctx.lineTo(toX - headLength * Math.cos(angle - Math.PI / 6), toY - headLength * Math.sin(angle - Math.PI / 6));
    ctx.lineTo(toX - headLength * Math.cos(angle + Math.PI / 6), toY - headLength * Math.sin(angle + Math.PI / 6));
    ctx.closePath();
    ctx.fillStyle = '#64748b';
    ctx.fill();
  }

  function drawNode(node) {
    const x = Number(node.x ?? 40);
    const y = Number(node.y ?? 40);
    const width = Number(node.w ?? node.width ?? 220);
    const attributes = Array.isArray(node.attributes) ? node.attributes : [];
    const baseHeight = 58;
    const rowHeight = 22;
    const height = Number(node.h ?? node.height ?? (baseHeight + Math.max(attributes.length, 1) * rowHeight));
    const title = String(node.label ?? node.name ?? node.id ?? 'Entity');

    ctx.save();
    ctx.fillStyle = '#ffffff';
    ctx.strokeStyle = '#2563eb';
    ctx.lineWidth = 1.5;
    roundRect(ctx, x, y, width, height, 14);
    ctx.fill();
    ctx.stroke();

    ctx.fillStyle = '#eff6ff';
    roundRect(ctx, x, y, width, 40, 14, true, true, false, false);
    ctx.fill();

    ctx.fillStyle = '#0f172a';
    ctx.font = 'bold 15px Segoe UI';
    ctx.fillText(title, x + 14, y + 25);

    ctx.strokeStyle = '#dbe4f0';
    ctx.beginPath();
    ctx.moveTo(x, y + 40);
    ctx.lineTo(x + width, y + 40);
    ctx.stroke();

    ctx.font = '13px Cascadia Mono';
    ctx.fillStyle = '#334155';
    const rows = attributes.length > 0 ? attributes : (node.fields ?? []);
    rows.forEach((attribute, index) => {
      const line = typeof attribute === 'string'
        ? attribute
        : `${attribute.name ?? attribute.label ?? 'field'}${attribute.type ? ` : ${attribute.type}` : ''}`;
      ctx.fillText(line, x + 14, y + 64 + rowHeight * index);
    });

    ctx.restore();
    return { x, y, width, height };
  }

  function render(diagram) {
    if (!diagram || (!diagram.nodes?.length && !diagram.edges?.length)) {
      overlayEl.style.display = 'flex';
      clear();
      return;
    }

    overlayEl.style.display = 'none';
    clear();

    const nodes = Array.isArray(diagram.nodes) ? diagram.nodes : [];
    const edges = Array.isArray(diagram.edges) ? diagram.edges : [];

    const rectMap = new Map();
    nodes.forEach((node) => {
      rectMap.set(node.id, drawNode(node));
    });

    edges.forEach((edge) => {
      const fromRect = rectMap.get(edge.from);
      const toRect = rectMap.get(edge.to);
      if (!fromRect || !toRect) return;

      const fromX = fromRect.x + fromRect.width / 2;
      const fromY = fromRect.y + fromRect.height;
      const toX = toRect.x + toRect.width / 2;
      const toY = toRect.y;
      drawArrow(fromX, fromY, toX, toY);

      const label = edge.label ?? edge.type;
      if (label) {
        const midX = (fromX + toX) / 2;
        const midY = (fromY + toY) / 2;
        ctx.fillStyle = '#475569';
        ctx.font = '12px Segoe UI';
        ctx.fillText(String(label), midX + 6, midY - 4);
      }
    });
  }

  return {
    render,
    clear,
  };
}

function roundRect(ctx, x, y, width, height, radius, tl = true, tr = true, br = true, bl = true) {
  ctx.beginPath();
  ctx.moveTo(x + (tl ? radius : 0), y);
  ctx.lineTo(x + width - (tr ? radius : 0), y);
  if (tr) ctx.quadraticCurveTo(x + width, y, x + width, y + radius);
  else ctx.lineTo(x + width, y);
  ctx.lineTo(x + width, y + height - (br ? radius : 0));
  if (br) ctx.quadraticCurveTo(x + width, y + height, x + width - radius, y + height);
  else ctx.lineTo(x + width, y + height);
  ctx.lineTo(x + (bl ? radius : 0), y + height);
  if (bl) ctx.quadraticCurveTo(x, y + height, x, y + height - radius);
  else ctx.lineTo(x, y + height);
  ctx.lineTo(x, y + (tl ? radius : 0));
  if (tl) ctx.quadraticCurveTo(x, y, x + radius, y);
  else ctx.lineTo(x, y);
  ctx.closePath();
}
