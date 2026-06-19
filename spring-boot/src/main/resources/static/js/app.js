/* ═══════════════════════════════════════════════════════════════════════════
   AURA STORE — Dashboard JS
   ═══════════════════════════════════════════════════════════════════════════ */

// ── Auth guard ────────────────────────────────────────────────────────────────
const TOKEN    = localStorage.getItem('jwt_token');
const USERNAME = localStorage.getItem('username') || 'User';
const ROLE     = localStorage.getItem('role') || '';
const IS_ADMIN = ROLE === 'ROLE_ADMIN';

if (!TOKEN) window.location.href = '/login.html';

// Populate sidebar user
document.getElementById('user-name').textContent  = USERNAME;
document.getElementById('user-role').textContent  = IS_ADMIN ? 'Administrator' : 'Staff';
document.getElementById('user-avatar').textContent = USERNAME.charAt(0).toUpperCase();
if (IS_ADMIN) document.getElementById('topbar-add-btn').style.display = 'inline-flex';

// ── API helper ────────────────────────────────────────────────────────────────
async function api(url, opts = {}) {
    const res = await fetch(url, {
        ...opts,
        headers: { 'Content-Type': 'application/json', 'Authorization': `Bearer ${TOKEN}`, ...(opts.headers || {}) }
    });
    if (res.status === 401) { logout(); return null; }
    return res;
}

function logout() { localStorage.clear(); window.location.href = '/login.html'; }

// ── State ─────────────────────────────────────────────────────────────────────
let products   = [];
let categories = [];
let sales      = [];
let sellItem   = null;
let currentPage = 'overview';

// ── Navigation ────────────────────────────────────────────────────────────────
const PAGE_META = {
    overview:  { title: 'Overview',       sub: 'Your store at a glance'     },
    inventory: { title: 'Inventory',      sub: 'Manage products & stock'    },
    sales:     { title: 'Sales',          sub: 'Record sales & view revenue' },
    alerts:    { title: 'Stock Alerts',   sub: 'Items needing attention'    },
};

function navigate(page) {
    // Update sidebar active state
    document.querySelectorAll('.nav-item').forEach(el => el.classList.toggle('active', el.dataset.page === page));

    // Show correct page
    document.querySelectorAll('.page').forEach(el => el.classList.remove('active'));
    document.getElementById(`page-${page}`).classList.add('active');

    // Topbar meta
    const meta = PAGE_META[page] || {};
    document.getElementById('topbar-title').textContent = meta.title || page;
    document.getElementById('topbar-sub').textContent   = meta.sub   || '';

    // Add product button only on inventory (admin)
    document.getElementById('topbar-add-btn').style.display =
        (page === 'inventory' && IS_ADMIN) ? 'inline-flex' : 'none';

    currentPage = page;
    closeSidebar();

    // Load page data
    if (page === 'sales')  { renderSellGrid(); loadSalesSummary(); loadSalesHistory(); }
    if (page === 'alerts') renderAlerts();
}

// ── Sidebar mobile ────────────────────────────────────────────────────────────
function toggleSidebar() {
    document.getElementById('sidebar').classList.toggle('open');
    document.getElementById('sidebar-overlay').classList.toggle('open');
}
function closeSidebar() {
    document.getElementById('sidebar').classList.remove('open');
    document.getElementById('sidebar-overlay').classList.remove('open');
}

// ── Bootstrap ─────────────────────────────────────────────────────────────────
document.addEventListener('DOMContentLoaded', async () => {
    await Promise.all([loadProducts(), loadCategories(), loadOverview()]);
});
5
// ── Products ──────────────────────────────────────────────────────────────────
async function loadProducts() {
    const res = await api('/api/products');
    if (!res) return;
    products = await res.json();
    updateInventoryStats();
    applyFilters();
    renderAlerts();
    updateBadges();
}

async function loadCategories() {
    const res = await api('/api/categories');
    if (!res) return;
    categories = await res.json();
    ['category-filter', 'categoryId'].forEach(id => {
        const el = document.getElementById(id);
        if (!el) return;
        const firstOpt = id === 'category-filter' ? '<option value="">All Categories</option>' : '<option value="">— None —</option>';
        el.innerHTML = firstOpt + categories.map(c => `<option value="${c.id}">${esc(c.name)}</option>`).join('');
    });
}

function updateInventoryStats() {
    const low = products.filter(p => p.stockStatus === 'LOW_STOCK').length;
    const out = products.filter(p => p.stockStatus === 'OUT_OF_STOCK').length;
    set('inv-total', products.length);
    set('inv-low',   low);
    set('inv-out',   out);
    set('ov-total-products', products.length);
    set('ov-low-stock',      low);
    set('ov-out-stock',      out);
}

function updateBadges() {
    const critical = products.filter(p => p.stockStatus !== 'IN_STOCK').length;
    const low      = products.filter(p => p.stockStatus === 'LOW_STOCK').length;
    const badgeLow = document.getElementById('badge-low');
    const badgeAlerts = document.getElementById('badge-alerts');
    if (low > 0) { badgeLow.textContent = low; badgeLow.style.display = 'inline'; }
    if (critical > 0) { badgeAlerts.textContent = critical; badgeAlerts.style.display = 'inline'; }
}

// ── Filters ───────────────────────────────────────────────────────────────────
function applyFilters() {
    const q     = (document.getElementById('search-input')?.value || '').toLowerCase();
    const catId = document.getElementById('category-filter')?.value || '';
    const stock = document.getElementById('stock-filter')?.value || '';

    const filtered = products.filter(p => {
        const matchQ   = p.name.toLowerCase().includes(q);
        const matchCat = !catId || categories.find(c => String(c.id) === catId)?.name === p.categoryName;
        const matchS   = !stock || p.stockStatus === stock;
        return matchQ && matchCat && matchS;
    });
    renderProductGrid(filtered, 'product-grid', true);
}

// ── Product grid ──────────────────────────────────────────────────────────────
function renderProductGrid(list, containerId, withActions) {
    const grid = document.getElementById(containerId);
    if (!list.length) {
        grid.innerHTML = `<div class="empty-state"><div class="empty-icon">📦</div><p>No products found</p></div>`;
        return;
    }
    grid.innerHTML = list.map((p, i) => productCard(p, i, withActions)).join('');
}

function productCard(p, i, withActions) {
    const del = (withActions && IS_ADMIN)
        ? `<button class="btn btn-danger btn-sm" onclick="deleteProduct(${p.id})">Delete</button>` : '';
    const edit = withActions
        ? `<button class="btn btn-secondary btn-sm" onclick="openEditModal(${p.id})">Edit</button>` : '';

    return `
    <div class="product-card" style="animation-delay:${i*0.05}s">
        <span class="stock-badge ${p.stockStatus}">${fmtStatus(p.stockStatus)}</span>
        <div class="card-name">${esc(p.name)}</div>
        <div class="card-desc">${esc(p.description || 'No description')}</div>
        ${p.categoryName ? `<div class="card-category">📂 ${esc(p.categoryName)}</div>` : ''}
        <div class="card-price">$${fmt(p.price)}</div>
        <div class="card-stock-info">Stock: <strong>${p.stock}</strong> · Alert ≤ ${p.lowStockThreshold}</div>
        <div class="card-actions">${edit}${del}</div>
    </div>`;
}

// ── Overview ──────────────────────────────────────────────────────────────────
async function loadOverview() {
    const [sumRes] = await Promise.all([api('/api/sales/summary')]);
    if (sumRes) {
        const s = await sumRes.json();
        set('ov-today-rev',   '$' + fmt(s.todayRevenue));
        set('ov-week-rev',    '$' + fmt(s.weekRevenue));
        set('ov-total-sales', s.totalSales);
    }
    // Recent sales
    const sRes = await api('/api/sales');
    if (sRes) {
        sales = await sRes.json();
        const tbody = document.getElementById('ov-recent-sales');
        const recent = sales.slice(0, 5);
        tbody.innerHTML = recent.length
            ? recent.map(s => `
                <tr>
                    <td class="td-muted">#${s.id}</td>
                    <td>${esc(s.customerName || '—')}</td>
                    <td>${s.items.length}</td>
                    <td class="td-amount">$${fmt(s.total)}</td>
                </tr>`).join('')
            : `<tr><td colspan="4" class="table-empty">No sales yet</td></tr>`;
    }
    // Critical stock overview
    const crit = products.filter(p => p.stockStatus !== 'IN_STOCK').slice(0, 6);
    const critTbody = document.getElementById('ov-critical-stock');
    critTbody.innerHTML = crit.length
        ? crit.map(p => `
            <tr>
                <td>${esc(p.name)}</td>
                <td class="${p.stock === 0 ? 'td-muted' : ''}">${p.stock}</td>
                <td><span class="stock-badge ${p.stockStatus}">${fmtStatus(p.stockStatus)}</span></td>
            </tr>`).join('')
        : `<tr><td colspan="3" class="table-empty">All products are well stocked ✓</td></tr>`;
}

// ── Sales ─────────────────────────────────────────────────────────────────────
async function loadSalesSummary() {
    const res = await api('/api/sales/summary');
    if (!res) return;
    const s = await res.json();
    set('sal-today',     '$' + fmt(s.todayRevenue));
    set('sal-week',      '$' + fmt(s.weekRevenue));
    set('sal-total-rev', '$' + fmt(s.totalRevenue));
    set('sal-count',     s.totalSales);
}

async function loadSalesHistory() {
    const res = await api('/api/sales');
    if (!res) return;
    sales = await res.json();
    renderSalesTable(sales);
}

function renderSalesTable(list) {
    const tbody = document.getElementById('sales-tbody');
    tbody.innerHTML = list.length
        ? list.map(s => `
            <tr>
                <td class="td-muted">#${s.id}</td>
                <td>${fmtDT(s.soldAt)}</td>
                <td>${esc(s.customerName || '—')}</td>
                <td>${s.items.length} item${s.items.length !== 1 ? 's' : ''}</td>
                <td class="td-amount">$${fmt(s.total)}</td>
                <td><button class="btn btn-ghost btn-sm" onclick="openDetailModal(${s.id})">View</button></td>
            </tr>`).join('')
        : `<tr><td colspan="6" class="table-empty">No sales recorded yet</td></tr>`;
}

function filterHistory() {
    const from = document.getElementById('date-from').value;
    const to   = document.getElementById('date-to').value;
    if (!from && !to) { renderSalesTable(sales); return; }
    renderSalesTable(sales.filter(s => {
        const d = new Date(s.soldAt);
        return (!from || d >= new Date(from)) && (!to || d <= new Date(to + 'T23:59:59'));
    }));
}

function clearDates() {
    document.getElementById('date-from').value = '';
    document.getElementById('date-to').value   = '';
    renderSalesTable(sales);
}

// ── Sell grid ─────────────────────────────────────────────────────────────────
function renderSellGrid() {
    const q     = (document.getElementById('sell-search')?.value || '').toLowerCase();
    const list  = products.filter(p => p.stock > 0 && p.name.toLowerCase().includes(q));
    const grid  = document.getElementById('sell-grid');
    if (!list.length) {
        grid.innerHTML = `<div class="empty-state"><div class="empty-icon">💨</div><p>No products in stock</p></div>`;
        return;
    }
    grid.innerHTML = list.map((p, i) => `
        <div class="product-card" style="animation-delay:${i*0.05}s">
            <span class="stock-badge ${p.stockStatus}">${fmtStatus(p.stockStatus)}</span>
            <div class="card-name">${esc(p.name)}</div>
            <div class="card-desc">${esc(p.description || '')}</div>
            ${p.categoryName ? `<div class="card-category">📂 ${esc(p.categoryName)}</div>` : ''}
            <div class="card-price">$${fmt(p.price)}</div>
            <div class="card-stock-info">Available: <strong>${p.stock}</strong></div>
            <div class="card-actions">
                <button class="btn btn-success" style="flex:1;justify-content:center" onclick="openSellModal(${p.id})">
                    💰 Sell
                </button>
            </div>
        </div>`).join('');
}

function filterSellGrid() { renderSellGrid(); }

// ── Alerts page ───────────────────────────────────────────────────────────────
function renderAlerts() {
    const outList = products.filter(p => p.stockStatus === 'OUT_OF_STOCK');
    const lowList = products.filter(p => p.stockStatus === 'LOW_STOCK');

    const outTbody = document.getElementById('alert-out-tbody');
    if (outTbody) outTbody.innerHTML = outList.length
        ? outList.map(p => `
            <tr>
                <td><strong>${esc(p.name)}</strong></td>
                <td class="td-muted">${esc(p.categoryName || '—')}</td>
                <td>$${fmt(p.price)}</td>
                <td><span class="stock-badge OUT_OF_STOCK">✗ Out of Stock</span></td>
                <td><button class="btn btn-secondary btn-sm" onclick="openEditModal(${p.id})">Restock</button></td>
            </tr>`).join('')
        : `<tr><td colspan="5" class="table-empty">✓ No out-of-stock products</td></tr>`;

    const lowTbody = document.getElementById('alert-low-tbody');
    if (lowTbody) lowTbody.innerHTML = lowList.length
        ? lowList.map(p => `
            <tr>
                <td><strong>${esc(p.name)}</strong></td>
                <td class="td-muted">${esc(p.categoryName || '—')}</td>
                <td><strong style="color:var(--amber)">${p.stock}</strong></td>
                <td class="td-muted">${p.lowStockThreshold}</td>
                <td>$${fmt(p.price)}</td>
                <td><button class="btn btn-secondary btn-sm" onclick="openEditModal(${p.id})">Restock</button></td>
            </tr>`).join('')
        : `<tr><td colspan="6" class="table-empty">✓ No low-stock products</td></tr>`;
}

// ── Sell modal ────────────────────────────────────────────────────────────────
function openSellModal(id) {
    sellItem = products.find(p => p.id === id);
    if (!sellItem) return;
    document.getElementById('sell-product-id').value = id;
    document.getElementById('sell-customer').value   = '';
    document.getElementById('sell-qty').value        = 1;
    document.getElementById('sell-qty').max          = sellItem.stock;
    document.getElementById('sell-banner').innerHTML = `
        <div class="spb-icon">📦</div>
        <div><div class="spb-name">${esc(sellItem.name)}</div>
        <div class="spb-meta">$${fmt(sellItem.price)} / unit &nbsp;·&nbsp; ${sellItem.stock} available</div></div>`;
    updateSellTotal();
    openModal('sell-modal');
}

function updateSellTotal() {
    if (!sellItem) return;
    const qty = parseInt(document.getElementById('sell-qty').value) || 0;
    document.getElementById('sell-total').textContent = '$' + fmt((sellItem.price * qty).toFixed(2));
}

document.getElementById('sell-qty').addEventListener('input', updateSellTotal);

document.getElementById('sell-form').onsubmit = async e => {
    e.preventDefault();
    const pid = parseInt(document.getElementById('sell-product-id').value);
    const qty = parseInt(document.getElementById('sell-qty').value);
    const cust = document.getElementById('sell-customer').value.trim();

    if (qty < 1) { toast('Quantity must be at least 1', 'error'); return; }

    const res = await api('/api/sales', {
        method: 'POST',
        body: JSON.stringify({ customerName: cust || null, items: [{ productId: pid, quantity: qty }] })
    });
    if (!res) return;
    if (res.ok) {
        closeModal('sell-modal');
        toast('Sale recorded successfully!', 'success');
        await loadProducts();
        renderSellGrid();
        loadSalesSummary();
        loadSalesHistory();
        loadOverview();
    } else {
        const err = await res.json();
        toast(err.message || 'Sale failed', 'error');
    }
};

// ── Sale detail modal ─────────────────────────────────────────────────────────
function openDetailModal(id) {
    const sale = sales.find(s => s.id === id);
    if (!sale) return;
    document.getElementById('detail-title').textContent = `Sale #${sale.id}`;
    document.getElementById('detail-body').innerHTML = `
        <div class="sale-detail-meta">
            <div class="sdm-item"><span class="sdm-label">Date</span><span class="sdm-value">${fmtDT(sale.soldAt)}</span></div>
            <div class="sdm-item"><span class="sdm-label">Customer</span><span class="sdm-value">${esc(sale.customerName || 'Walk-in')}</span></div>
            <div class="sdm-item"><span class="sdm-label">Total</span><span class="sdm-value" style="color:var(--green)">$${fmt(sale.total)}</span></div>
        </div>
        <table class="data-table">
            <thead><tr><th>Product</th><th>Qty</th><th>Unit Price</th><th>Subtotal</th></tr></thead>
            <tbody>
                ${sale.items.map(item => `
                    <tr>
                        <td>${esc(item.productName)}</td>
                        <td>${item.quantity}</td>
                        <td>$${fmt(item.unitPrice)}</td>
                        <td class="td-amount">$${fmt(item.subtotal)}</td>
                    </tr>`).join('')}
            </tbody>
            <tfoot>
                <tr>
                    <td colspan="3" style="padding:0.9rem 1.25rem;border-top:1px solid var(--border);font-weight:700">Total</td>
                    <td style="padding:0.9rem 1.25rem;border-top:1px solid var(--border)" class="td-amount">$${fmt(sale.total)}</td>
                </tr>
            </tfoot>
        </table>`;
    openModal('detail-modal');
}

// ── Product modal (add / edit) ────────────────────────────────────────────────
function openProductModal() {
    document.getElementById('modal-title').textContent = 'Add Product';
    document.getElementById('product-form').reset();
    document.getElementById('product-id').value = '';
    document.getElementById('lowStockThreshold').value = 5;
    openModal('product-modal');
}

async function openEditModal(id) {
    const res = await api(`/api/products/${id}`);
    if (!res) return;
    const p = await res.json();
    document.getElementById('modal-title').textContent         = 'Edit Product';
    document.getElementById('product-id').value                = p.id;
    document.getElementById('name').value                      = p.name;
    document.getElementById('description').value               = p.description || '';
    document.getElementById('price').value                     = p.price;
    document.getElementById('stock').value                     = p.stock;
    document.getElementById('lowStockThreshold').value         = p.lowStockThreshold;
    const match = categories.find(c => c.name === p.categoryName);
    document.getElementById('categoryId').value = match ? String(match.id) : '';
    openModal('product-modal');
}

document.getElementById('product-form').onsubmit = async e => {
    e.preventDefault();
    const id      = document.getElementById('product-id').value;
    const catId   = document.getElementById('categoryId').value;
    const payload = {
        name: document.getElementById('name').value,
        description: document.getElementById('description').value,
        price: parseFloat(document.getElementById('price').value),
        stock: parseInt(document.getElementById('stock').value),
        lowStockThreshold: parseInt(document.getElementById('lowStockThreshold').value) || 5,
        categoryId: catId ? parseInt(catId) : null
    };
    const res = await api(id ? `/api/products/${id}` : '/api/products', {
        method: id ? 'PUT' : 'POST', body: JSON.stringify(payload)
    });
    if (!res) return;
    if (res.ok) {
        toast(`Product ${id ? 'updated' : 'created'} successfully!`, 'success');
        closeModal('product-modal');
        await loadProducts();
    } else {
        const err = await res.json();
        toast(err.message || 'Failed to save', 'error');
    }
};

async function deleteProduct(id) {
    if (!confirm('Delete this product?')) return;
    const res = await api(`/api/products/${id}`, { method: 'DELETE' });
    if (res && (res.ok || res.status === 204)) {
        toast('Product deleted', 'success'); await loadProducts();
    } else toast('Failed to delete', 'error');
}

// ── Modal helpers ─────────────────────────────────────────────────────────────
function openModal(id)  { document.getElementById(id).classList.add('open'); }
function closeModal(id) { document.getElementById(id).classList.remove('open'); }

// Close on backdrop click
document.querySelectorAll('.modal').forEach(m => {
    m.addEventListener('click', e => { if (e.target === m) m.classList.remove('open'); });
});

// ── Toast ─────────────────────────────────────────────────────────────────────
function toast(msg, type = 'success') {
    const icons = { success: '✓', error: '✕', warning: '⚠' };
    const el = document.createElement('div');
    el.className = `toast ${type}`;
    el.innerHTML = `<span class="toast-icon">${icons[type] || '•'}</span><span>${esc(msg)}</span>`;
    document.getElementById('toast-container').appendChild(el);
    requestAnimationFrame(() => el.classList.add('show'));
    setTimeout(() => { el.classList.remove('show'); setTimeout(() => el.remove(), 300); }, 3500);
}

// ── Utils ─────────────────────────────────────────────────────────────────────
function fmt(v)      { return parseFloat(v || 0).toFixed(2); }
function set(id, v)  { const el = document.getElementById(id); if (el) el.textContent = v; }
function esc(str)    { const d = document.createElement('div'); d.appendChild(document.createTextNode(String(str))); return d.innerHTML; }
function fmtDT(iso)  { if (!iso) return '—'; const d = new Date(iso); return d.toLocaleDateString() + ' ' + d.toLocaleTimeString([], {hour:'2-digit',minute:'2-digit'}); }
function fmtStatus(s){ return { IN_STOCK:'✓ In Stock', LOW_STOCK:'⚠ Low Stock', OUT_OF_STOCK:'✗ Out of Stock' }[s] || s; }
