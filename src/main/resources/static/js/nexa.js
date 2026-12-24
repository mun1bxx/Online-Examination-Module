// NexaAssess Enterprise Portal Utilities v3.0
(function () {
  const savedTheme = localStorage.getItem('nexa-theme') || 'light';
  document.documentElement.setAttribute('data-theme', savedTheme);
})();

function toggleTheme() {
  const current = document.documentElement.getAttribute('data-theme') || 'light';
  const next = current === 'dark' ? 'light' : 'dark';
  document.documentElement.setAttribute('data-theme', next);
  localStorage.setItem('nexa-theme', next);
  updateThemeIcons(next);
}

function updateThemeIcons(theme) {
  document.querySelectorAll('[data-theme-icon]').forEach(el => {
    el.setAttribute('data-lucide', theme === 'dark' ? 'sun' : 'moon');
  });
  if (window.lucide) lucide.createIcons();
}

function toggleSidebar() {
  const sb = document.getElementById('appSidebar');
  if (sb) sb.classList.toggle('open');
}

function filterTableRows(inputId, tableId) {
  const q = (document.getElementById(inputId)?.value || '').toLowerCase().trim();
  const rows = document.querySelectorAll(`#${tableId} tbody tr`);
  rows.forEach(row => {
    row.style.display = row.innerText.toLowerCase().includes(q) ? '' : 'none';
  });
}

function filterCards(inputId, containerId, cardSelector) {
  const q = (document.getElementById(inputId)?.value || '').toLowerCase().trim();
  const cards = document.querySelectorAll(`#${containerId} ${cardSelector}`);
  cards.forEach(card => {
    card.style.display = card.innerText.toLowerCase().includes(q) ? '' : 'none';
  });
}

// Ctrl+K / Cmd+K Quick Command Palette
function openCommandPalette() {
  const bd = document.getElementById('cmdBackdrop');
  if (bd) {
    bd.classList.add('open');
    const inp = document.getElementById('cmdSearch');
    if (inp) { inp.value = ''; filterCommands(''); setTimeout(() => inp.focus(), 40); }
  }
}

function closeCommandPalette() {
  const bd = document.getElementById('cmdBackdrop');
  if (bd) bd.classList.remove('open');
}

function filterCommands(query) {
  const q = (query || '').toLowerCase().trim();
  document.querySelectorAll('#cmdList .cmd-item').forEach(item => {
    item.style.display = item.innerText.toLowerCase().includes(q) ? 'flex' : 'none';
  });
}

document.addEventListener('keydown', (e) => {
  if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k') {
    e.preventDefault();
    const bd = document.getElementById('cmdBackdrop');
    if (bd && bd.classList.contains('open')) closeCommandPalette();
    else openCommandPalette();
  } else if (e.key === 'Escape') {
    closeCommandPalette();
  }
});

document.addEventListener('DOMContentLoaded', () => {
  const theme = localStorage.getItem('nexa-theme') || 'light';
  updateThemeIcons(theme);
  if (window.lucide) lucide.createIcons();
});
