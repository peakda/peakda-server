import { request } from './api.js';
import { initLayout } from './layout.js';
import { confirmAction, emptyTableRow, escapeHtml, renderPagination, setLoading, showToast } from './ui.js';

const PAGE_SIZE = 20;
const TABLE_COLUMNS = 5;
const TYPE_LABELS = { ATTRACTION: '관광지', LOCAL: '사용자 장소' };

const searchForm = document.querySelector('#spots-search-form');
const searchButton = document.querySelector('#spots-search-button');
const queryInput = document.querySelector('#spots-query');
const typeSelect = document.querySelector('#spots-type');
const hiddenSelect = document.querySelector('#spots-hidden');
const memoInput = document.querySelector('#spots-memo');
const tbody = document.querySelector('#spots-tbody');
const pagination = document.querySelector('#spots-pagination');

const state = { page: 0 };

await initLayout({
  title: '명소 노출 관리',
  description: '검색·탐색에 나오면 안 되는 장소 숨김',
});

searchForm.addEventListener('submit', async (event) => {
  event.preventDefault();
  await loadSpots(0);
});
typeSelect.addEventListener('change', () => loadSpots(0));
hiddenSelect.addEventListener('change', () => loadSpots(0));
tbody.addEventListener('click', handleAction);

await loadSpots(0);

async function loadSpots(page) {
  state.page = page;
  searchButton.disabled = true;
  setLoading(tbody, TABLE_COLUMNS, '스팟을 불러오는 중입니다.');
  try {
    const response = await request('/api/admin/spots', {
      query: {
        q: queryInput.value.trim(),
        type: typeSelect.value,
        hiddenByAdmin: hiddenSelect.value,
        page,
        size: PAGE_SIZE,
      },
    });
    renderRows(response.content || []);
    renderPagination(pagination, response, loadSpots);
  } catch (error) {
    tbody.innerHTML = emptyTableRow(TABLE_COLUMNS, error.message || '스팟 목록을 불러오지 못했습니다.');
    pagination.replaceChildren();
    showToast(error.message || '스팟 목록을 불러오지 못했습니다.', 'error');
  } finally {
    searchButton.disabled = false;
  }
}

function renderRows(spots) {
  if (!spots.length) {
    tbody.innerHTML = emptyTableRow(TABLE_COLUMNS, '검색 결과가 없습니다.');
    return;
  }
  tbody.innerHTML = spots.map((spot) => `
    <tr data-spot-id="${escapeHtml(String(spot.id))}">
      <td>
        <div class="cell-primary">${escapeHtml(spot.name)}</div>
        <div class="cell-secondary">${escapeHtml(spot.address || '-')} · ID ${escapeHtml(String(spot.id))}</div>
      </td>
      <td class="cell-nowrap">${escapeHtml(TYPE_LABELS[spot.type] || spot.type)}</td>
      <td class="cell-nowrap">${categoryCell(spot)}</td>
      <td class="cell-nowrap">${exposureBadge(spot)}</td>
      <td class="cell-nowrap">${actionButton(spot)}</td>
    </tr>
  `).join('');
}

function categoryCell(spot) {
  if (!spot.categoryCodes?.length) return '<span class="muted">-</span>';
  const codes = escapeHtml(spot.categoryCodes.join(' › '));
  return spot.categoryExcluded ? `${codes} <span class="badge badge-warning">제외 분류</span>` : codes;
}

function exposureBadge(spot) {
  if (spot.hiddenByAdmin) return '<span class="badge badge-hidden">관리자 숨김</span>';
  if (!spot.visible) return '<span class="badge badge-neutral">비노출 (명소 기준 밖)</span>';
  return '<span class="badge badge-success">노출</span>';
}

function actionButton(spot) {
  const hide = !spot.hiddenByAdmin;
  return `<button class="button button-small ${hide ? 'button-danger' : 'button-secondary'}" type="button"
    data-action="${hide ? 'hide' : 'unhide'}" data-spot-id="${escapeHtml(String(spot.id))}"
    data-spot-name="${escapeHtml(spot.name)}">${hide ? '숨김' : '숨김 해제'}</button>`;
}

async function handleAction(event) {
  const button = event.target.closest('[data-action]');
  if (!button) return;
  const hide = button.dataset.action === 'hide';
  const name = button.dataset.spotName;
  const confirmed = await confirmAction({
    title: hide ? '명소 숨김' : '명소 숨김 해제',
    message: hide
      ? `"${name}"을(를) 검색·탐색·찜 목록에서 숨길까요? 기록과 찜은 지우지 않습니다.`
      : `"${name}"의 숨김을 해제할까요? 관광지는 명소 기준에 맞을 때만 다시 노출됩니다.`,
    confirmLabel: hide ? '숨김' : '숨김 해제',
    danger: hide,
  });
  if (!confirmed) return;

  try {
    button.disabled = true;
    const updated = await request(`/api/admin/spots/${encodeURIComponent(button.dataset.spotId)}/visibility`, {
      method: 'PATCH',
      body: { hidden: hide, memo: memoInput.value.trim() || null },
    });
    showToast(hide ? '숨겼습니다.' : (updated.visible ? '숨김을 해제했습니다.' : '숨김을 해제했지만 명소 기준 밖이라 노출되지 않습니다.'));
    await loadSpots(state.page);
  } catch (error) {
    showToast(error.message || '노출 상태를 바꾸지 못했습니다.', 'error');
    button.disabled = false;
  }
}
