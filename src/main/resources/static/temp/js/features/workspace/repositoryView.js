export function renderRepoByMode(dom) {
  const container = dom.repoB.parentElement;
  if (!container) {
    return;
  }
  container.style.removeProperty('display');
}

export function renderSql(container, sqlContent) {
  const value = (sqlContent ?? '').trim();
  if (!value) {
    container.innerHTML = '<p class="repo-empty">SQL 결과가 아직 없습니다.</p>';
    return;
  }

  container.innerHTML = '';
  const block = document.createElement('pre');
  block.className = 'sql-output';
  block.textContent = value;
  container.appendChild(block);
}

export function renderRepo(container, repoData, label) {
  if (!container) {
    return;
  }

  container.innerHTML = '';
  const items = Array.isArray(repoData) ? repoData : [];

  if (items.length === 0) {
    container.innerHTML = `<p class="repo-empty">No data for repo ${label}.</p>`;
    return;
  }

  items.forEach((item) => {
    const card = document.createElement('div');
    card.className = 'storage-card';
    card.innerHTML = `
      <div class="storage-line">Line Reference: ${escapeHtml(item.lineNumber ?? '-')}</div>
      <div class="storage-title">${escapeHtml(item.title ?? item.name ?? `Repo ${label}`)}</div>
      <div class="storage-details">${escapeHtml(item.details ?? JSON.stringify(item))}</div>
    `;
    container.appendChild(card);
  });
}

export function renderStoredDiagram(project, diagramRenderer, relationalDiagramRenderer, dom, state) {
  const erdDiagram = project?.erdDiagram?.diagramData;
  const relationalDiagram = project?.relationalDiagram?.diagramData;

  if (hasDiagramContent(erdDiagram)) {
    state.activeDiagramType = 'erd';
    diagramRenderer.render(erdDiagram);
  } else {
    diagramRenderer.clear();
  }

  if (hasDiagramContent(relationalDiagram)) {
    relationalDiagramRenderer.render(relationalDiagram);
  } else {
    relationalDiagramRenderer.clear();
  }

  dom.renderStatus.textContent = hasDiagramContent(erdDiagram) ? 'Stored ERD diagram' : 'Idle';
}

export function escapeHtml(value) {
  return String(value ?? '')
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;')
    .replaceAll("'", '&#039;');
}

export function formatDate(iso) {
  if (!iso) return '-';
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) return '-';
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')} ${String(date.getHours()).padStart(2, '0')}:${String(date.getMinutes()).padStart(2, '0')}`;
}

function hasDiagramContent(diagram) {
  return Boolean(diagram && (diagram.nodes?.length || diagram.edges?.length));
}
