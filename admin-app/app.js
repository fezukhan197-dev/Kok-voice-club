import { initializeApp } from 'https://www.gstatic.com/firebasejs/10.14.1/firebase-app.js';
import {
  getAuth,
  GoogleAuthProvider,
  signInWithPopup,
  signOut,
  onAuthStateChanged,
} from 'https://www.gstatic.com/firebasejs/10.14.1/firebase-auth.js';

const MASTER_ADMIN_EMAIL = 'fezukhan197@gmail.com';
const API_KEY_STORAGE = 'kok_admin_firebase_web_api_key';

let authInstance = null;
let currentUser = null;
let selectedUserUid = null;
let currentEconomy = null;

const el = (id) => document.getElementById(id);

function showToast(msg) {
  const t = el('toast');
  t.textContent = msg;
  t.classList.remove('hidden');
  setTimeout(() => t.classList.add('hidden'), 3800);
}

function fmtCoins(val) {
  const n = Number(val) || 0;
  if (Math.abs(n) >= 1_000_000_000) return `${(n / 1_000_000_000).toFixed(2)}B`;
  if (Math.abs(n) >= 1_000_000) return `${(n / 1_000_000).toFixed(2)}M`;
  if (Math.abs(n) >= 1_000) return `${(n / 1_000).toFixed(1)}K`;
  return String(n);
}

function escapeHtml(raw) {
  return String(raw ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

async function apiFetch(path, options = {}) {
  if (!currentUser) throw new Error('Not signed in');
  const token = await currentUser.getIdToken();
  const resp = await fetch(path, {
    ...options,
    headers: {
      'Content-Type': 'application/json',
      Authorization: `Bearer ${token}`,
      ...(options.headers || {}),
    },
  });
  const data = await resp.json().catch(() => ({}));
  if (!resp.ok) {
    throw new Error(data.error || `HTTP ${resp.status}`);
  }
  return data;
}

async function bootstrapAuth() {
  const cfg = await fetch('/api/config/public').then((r) => r.json());
  let apiKey = (cfg.firebaseApiKey || localStorage.getItem(API_KEY_STORAGE) || '').trim();
  if (!apiKey) {
    el('api-key-box').classList.remove('hidden');
  }

  const initFirebaseWithKey = (key) => {
    const app = initializeApp({
      apiKey: key,
      authDomain: cfg.authDomain || `${cfg.projectId}.firebaseapp.com`,
      projectId: cfg.projectId,
    });
    authInstance = getAuth(app);
    onAuthStateChanged(authInstance, async (user) => {
      if (!user) {
        currentUser = null;
        el('auth-gate').classList.remove('hidden');
        el('admin-shell').classList.add('hidden');
        return;
      }
      const email = (user.email || '').trim().toLowerCase();
      if (email !== MASTER_ADMIN_EMAIL || !user.emailVerified) {
        el('auth-error').textContent = `Access denied for ${user.email || 'unknown account'}. Only ${MASTER_ADMIN_EMAIL} is allowed.`;
        await signOut(authInstance);
        return;
      }
      currentUser = user;
      el('auth-error').textContent = '';
      el('admin-email-badge').textContent = user.email;
      el('auth-gate').classList.add('hidden');
      el('admin-shell').classList.remove('hidden');
      await refreshAll();
    });
  };

  if (apiKey) {
    initFirebaseWithKey(apiKey);
  }

  el('google-signin-btn').addEventListener('click', async () => {
    try {
      el('auth-error').textContent = '';
      if (!authInstance) {
        const manualKey = el('firebase-api-key-input').value.trim();
        if (!manualKey) {
          el('auth-error').textContent = 'Enter your Firebase Web API Key or set FIREBASE_WEB_API_KEY on the server.';
          return;
        }
        localStorage.setItem(API_KEY_STORAGE, manualKey);
        initFirebaseWithKey(manualKey);
      }
      const provider = new GoogleAuthProvider();
      provider.setCustomParameters({ login_hint: MASTER_ADMIN_EMAIL });
      await signInWithPopup(authInstance, provider);
    } catch (err) {
      el('auth-error').textContent = err?.message || 'Google Sign-In failed.';
    }
  });
}

async function refreshAll() {
  try {
    const [overview, usersRes] = await Promise.all([
      apiFetch('/api/admin/overview'),
      apiFetch(`/api/admin/users?q=${encodeURIComponent(el('user-search-input').value.trim())}`),
    ]);

    renderOverview(overview);
    renderUsers(usersRes.users || []);
    renderOrders(overview.orders || []);
    renderGifts(overview.gifts || []);
    renderEconomy(overview.economy || {});
    renderRooms(overview.rooms || []);
    renderLogs(overview.logs || []);
  } catch (err) {
    showToast(`Error: ${err.message}`);
  }
}

function renderOverview(data) {
  const s = data.stats || {};
  const cards = [
    ['Total Users', s.totalUsers || 0],
    ['Live Rooms', s.liveRooms || 0],
    ['Verified Revenue', `₹${(s.totalRevenueInr || 0).toLocaleString('en-IN')}`],
    ['Pending Orders', s.pendingOrders || 0],
    ['Coins Circulation', fmtCoins(s.totalCirculationCoins || 0)],
    ['Platform SP', fmtCoins(s.totalSp || 0)],
    ['Fraud Alerts', s.alertCount || 0],
  ];
  el('stats-grid').innerHTML = cards
    .map(
      ([label, val]) =>
        `<div class="stat-card"><div class="stat-label">${escapeHtml(label)}</div><div class="stat-value">${escapeHtml(val)}</div></div>`
    )
    .join('');

  const alerts = data.alerts || [];
  if (alerts.length === 0) {
    el('alerts-list').innerHTML = '<div class="muted">No suspicious transactions detected.</div>';
  } else {
    el('alerts-list').innerHTML = alerts
      .map(
        (a) =>
          `<div class="alert-item ${escapeHtml(a.severity)}"><strong>[${escapeHtml(a.severity)}] ${escapeHtml(
            a.title
          )}</strong><div class="muted">${escapeHtml(a.detail)}</div></div>`
      )
      .join('');
  }
}

function renderUsers(users) {
  el('users-table-wrap').innerHTML = `
    <table>
      <thead>
        <tr>
          <th>KOK ID</th>
          <th>Username</th>
          <th>VIP / Lv</th>
          <th>Available</th>
          <th>Bonus</th>
          <th>SP</th>
          <th>Status</th>
          <th>Action</th>
        </tr>
      </thead>
      <tbody>
        ${users
          .map(
            (u) => `
          <tr>
            <td><strong>ID:${escapeHtml(u.kokDisplayId || u.userId)}</strong><br><span class="muted">${escapeHtml(u.email)}</span></td>
            <td>${escapeHtml(u.username)}</td>
            <td>${escapeHtml(u.vipTier)} • Lv ${escapeHtml(u.userLevel)}</td>
            <td>${fmtCoins(u.availableCoins)}</td>
            <td>${fmtCoins(u.bonusCoins)}</td>
            <td>${fmtCoins(u.sp)}</td>
            <td>${escapeHtml(u.onlineStatus)}</td>
            <td><button class="btn-outline small inspect-user-btn" data-uid="${escapeHtml(u.userId)}">Manage</button></td>
          </tr>`
          )
          .join('')}
      </tbody>
    </table>`;

  document.querySelectorAll('.inspect-user-btn').forEach((btn) => {
    btn.addEventListener('click', () => inspectUser(btn.dataset.uid));
  });
}

async function inspectUser(uid) {
  try {
    selectedUserUid = uid;
    const res = await apiFetch(`/api/admin/users/${encodeURIComponent(uid)}`);
    const u = res.user;
    el('user-inspector').classList.remove('hidden');
    el('inspected-user-title').textContent = `${u.username} (ID:${u.kokDisplayId || u.userId})`;
    el('inspected-user-meta').innerHTML = `
      <span class="pill gold">Available: ${fmtCoins(u.availableCoins)}</span>
      <span class="pill gold">Bonus: ${fmtCoins(u.bonusCoins)}</span>
      <span class="pill">SP: ${Number(u.sp || 0).toLocaleString('en-US')}</span>
      <span class="pill">Level: ${u.userLevel || 1}</span>
      <span class="pill">VIP: ${escapeHtml(u.vipTier || 'NONE')}</span>
      <span class="pill">UID: ${escapeHtml(u.userId)}</span>
    `;
    el('sp-target-input').value = u.sp || 0;
    el('vip-tier-select').value = u.vipTier || 'NONE';

    const txs = res.transactions || [];
    el('inspected-user-tx').innerHTML = `
      <table>
        <thead><tr><th>Tx ID</th><th>Type</th><th>Title</th><th>Amount</th><th>Status</th></tr></thead>
        <tbody>
          ${txs
            .map(
              (t) => `
            <tr>
              <td>${escapeHtml(t.txId || t.id)}</td>
              <td>${escapeHtml(t.txType || 'LEGACY')}</td>
              <td>${escapeHtml(t.title)}</td>
              <td>${Number(t.amount) >= 0 ? '+' : ''}${fmtCoins(t.amount)}</td>
              <td>${escapeHtml(t.status || 'SUCCESS')}</td>
            </tr>`
            )
            .join('')}
        </tbody>
      </table>`;
  } catch (err) {
    showToast(`Inspect failed: ${err.message}`);
  }
}

function renderOrders(orders) {
  el('orders-table-wrap').innerHTML = `
    <table>
      <thead>
        <tr>
          <th>Order ID</th>
          <th>User ID</th>
          <th>Amount</th>
          <th>Coins</th>
          <th>Method / Ref</th>
          <th>Status</th>
          <th>Admin Actions</th>
        </tr>
      </thead>
      <tbody>
        ${orders
          .map(
            (o) => `
          <tr>
            <td><strong>${escapeHtml(o.orderId || o.id)}</strong></td>
            <td>${escapeHtml(o.kokDisplayId || o.userId)}</td>
            <td>₹${escapeHtml(o.amountInr)}</td>
            <td>${fmtCoins(o.coins)}</td>
            <td>${escapeHtml(o.paymentMethod)}<br><span class="muted">${escapeHtml(o.gatewayPaymentId || o.failureReason || '')}</span></td>
            <td><strong>${escapeHtml(o.status)}</strong></td>
            <td>
              ${
                o.status === 'PENDING'
                  ? `<button class="btn-green resolve-order-btn" data-id="${escapeHtml(o.orderId || o.id)}" data-decision="APPROVE">Approve</button>
                     <button class="btn-danger-outline small resolve-order-btn" data-id="${escapeHtml(o.orderId || o.id)}" data-decision="FAIL">Fail</button>`
                  : o.status === 'SUCCESS'
                  ? `<button class="btn-danger-outline small resolve-order-btn" data-id="${escapeHtml(o.orderId || o.id)}" data-decision="REFUND">Refund</button>`
                  : `<span class="muted">Closed</span>`
              }
            </td>
          </tr>`
          )
          .join('')}
      </tbody>
    </table>`;

  document.querySelectorAll('.resolve-order-btn').forEach((btn) => {
    btn.addEventListener('click', async () => {
      try {
        await apiFetch(`/api/admin/orders/${encodeURIComponent(btn.dataset.id)}/resolve`, {
          method: 'POST',
          body: JSON.stringify({ decision: btn.dataset.decision, note: `Admin ${btn.dataset.decision}` }),
        });
        showToast(`Order ${btn.dataset.id} -> ${btn.dataset.decision}`);
        await refreshAll();
      } catch (err) {
        showToast(`Order error: ${err.message}`);
      }
    });
  });
}

function renderGifts(gifts) {
  el('gifts-table-wrap').innerHTML = `
    <table>
      <thead><tr><th>Sender</th><th>Receiver</th><th>Gift</th><th>Coins</th><th>SP Awarded</th><th>Room</th></tr></thead>
      <tbody>
        ${gifts
          .map(
            (g) => `
          <tr>
            <td>${escapeHtml(g.senderName)} (${escapeHtml(g.senderKokDisplayId || g.senderId)})</td>
            <td>${escapeHtml(g.receiverName)} (${escapeHtml(g.receiverKokDisplayId || g.receiverId)})</td>
            <td>${escapeHtml(g.quantity)}× ${escapeHtml(g.giftName)}</td>
            <td>${fmtCoins(g.totalCoins)}</td>
            <td>${fmtCoins(g.spAwarded)} SP</td>
            <td>${escapeHtml(g.roomId)}</td>
          </tr>`
          )
          .join('')}
      </tbody>
    </table>`;
}

function renderEconomy(economy) {
  currentEconomy = economy;
  el('eco-daily-bonus').value = economy.dailyBonusCoins ?? 100000;
  el('eco-welcome-bonus').value = economy.welcomeBonusCoins ?? 5000000;
  el('eco-referral-bonus').value = economy.referralRewardCoins ?? 500000;

  const milestones = [10, 20, 30, 40, 50, 60, 70, 80, 90, 100];
  const overrides = economy.levelBonusOverrides || {};
  el('eco-milestones-grid').innerHTML = milestones
    .map(
      (lv) => `
      <div>
        <label>Level ${lv} Bonus</label>
        <input class="eco-ms-input" data-lv="${lv}" type="number" min="0" value="${Number(overrides[lv] || 0)}" />
      </div>`
    )
    .join('');

  const packs = economy.rechargePackages || [];
  el('eco-packages-wrap').innerHTML = `
    <table>
      <thead><tr><th>Pack ID</th><th>Label</th><th>Price (INR)</th><th>Available Coins</th><th>Badge Tag</th><th>Enabled</th></tr></thead>
      <tbody>
        ${packs
          .map(
            (p, idx) => `
          <tr data-pack-idx="${idx}">
            <td><strong>${escapeHtml(p.id)}</strong></td>
            <td><input class="pack-label" value="${escapeHtml(p.label)}" /></td>
            <td><input class="pack-price" type="number" min="1" value="${Number(p.priceInr)}" /></td>
            <td><input class="pack-coins" type="number" min="1" value="${Number(p.coins)}" /></td>
            <td><input class="pack-tag" value="${escapeHtml(p.tag || '')}" placeholder="POPULAR" /></td>
            <td><input class="pack-enabled" type="checkbox" ${p.enabled !== false ? 'checked' : ''} /></td>
          </tr>`
          )
          .join('')}
      </tbody>
    </table>`;
}

function renderRooms(rooms) {
  el('rooms-table-wrap').innerHTML = `
    <table>
      <thead><tr><th>Room ID</th><th>Name</th><th>Owner</th><th>Online</th><th>Rocket Lv / Coins</th><th>Actions</th></tr></thead>
      <tbody>
        ${rooms
          .map(
            (r) => `
          <tr>
            <td><strong>${escapeHtml(r.roomId || r.id)}</strong></td>
            <td>${escapeHtml(r.name)}</td>
            <td>${escapeHtml(r.ownerName)}</td>
            <td>${escapeHtml(r.onlineCount || 0)}</td>
            <td>Lv ${escapeHtml(r.rocketLevel || 0)} • ${fmtCoins(r.rocketCoins || 0)}</td>
            <td>
              <button class="btn-outline small room-act-btn" data-id="${escapeHtml(r.roomId || r.id)}" data-act="BOOST_ROCKET">Boost Rocket</button>
              <button class="btn-outline small room-act-btn" data-id="${escapeHtml(r.roomId || r.id)}" data-act="RESET_ROCKET">Reset Rocket</button>
              <button class="btn-danger-outline small room-act-btn" data-id="${escapeHtml(r.roomId || r.id)}" data-act="CLOSE_ROOM">Close</button>
            </td>
          </tr>`
          )
          .join('')}
      </tbody>
    </table>`;

  document.querySelectorAll('.room-act-btn').forEach((btn) => {
    btn.addEventListener('click', async () => {
      try {
        await apiFetch(`/api/admin/rooms/${encodeURIComponent(btn.dataset.id)}/action`, {
          method: 'POST',
          body: JSON.stringify({ action: btn.dataset.act }),
        });
        showToast(`Room ${btn.dataset.id}: ${btn.dataset.act}`);
        await refreshAll();
      } catch (err) {
        showToast(`Room error: ${err.message}`);
      }
    });
  });
}

function renderLogs(logs) {
  el('logs-table-wrap').innerHTML = `
    <table>
      <thead><tr><th>Admin</th><th>Action</th><th>Target</th><th>Details</th></tr></thead>
      <tbody>
        ${logs
          .map(
            (l) => `
          <tr>
            <td>${escapeHtml(l.adminEmail)}</td>
            <td><strong>${escapeHtml(l.action)}</strong></td>
            <td>${escapeHtml(l.targetUid)}</td>
            <td>${escapeHtml(l.details)}</td>
          </tr>`
          )
          .join('')}
      </tbody>
    </table>`;
}

// Navigation tabs & action bindings
document.querySelectorAll('.tab-btn').forEach((btn) => {
  btn.addEventListener('click', () => {
    document.querySelectorAll('.tab-btn').forEach((b) => b.classList.remove('active'));
    document.querySelectorAll('.tab-panel').forEach((p) => p.classList.add('hidden'));
    btn.classList.add('active');
    el(`tab-${btn.dataset.tab}`).classList.remove('hidden');
  });
});

el('refresh-all-btn').addEventListener('click', refreshAll);
el('user-search-btn').addEventListener('click', refreshAll);
el('close-inspector-btn').addEventListener('click', () => el('user-inspector').classList.add('hidden'));
el('signout-btn').addEventListener('click', () => authInstance && signOut(authInstance));

el('apply-coin-btn').addEventListener('click', async () => {
  if (!selectedUserUid) return;
  try {
    const delta = Number(el('coin-delta').value);
    const bucket = el('coin-bucket').value;
    const reason = el('coin-reason').value.trim() || 'Master Admin adjustment';
    await apiFetch(`/api/admin/users/${encodeURIComponent(selectedUserUid)}/adjust-coins`, {
      method: 'POST',
      body: JSON.stringify({ bucket, delta, reason }),
    });
    showToast('Coins updated!');
    await inspectUser(selectedUserUid);
    await refreshAll();
  } catch (err) {
    showToast(`Coin error: ${err.message}`);
  }
});

el('apply-sp-btn').addEventListener('click', async () => {
  if (!selectedUserUid) return;
  try {
    const sp = Number(el('sp-target-input').value);
    const reason = el('sp-reason-input').value.trim() || 'Admin SP update';
    await apiFetch(`/api/admin/users/${encodeURIComponent(selectedUserUid)}/sp-level`, {
      method: 'POST',
      body: JSON.stringify({ sp, reason }),
    });
    showToast('SP & Level updated!');
    await inspectUser(selectedUserUid);
    await refreshAll();
  } catch (err) {
    showToast(`SP error: ${err.message}`);
  }
});

el('apply-cosmetics-btn').addEventListener('click', async () => {
  if (!selectedUserUid) return;
  try {
    await apiFetch(`/api/admin/users/${encodeURIComponent(selectedUserUid)}/cosmetics`, {
      method: 'POST',
      body: JSON.stringify({
        vipTier: el('vip-tier-select').value,
        grantMedalId: el('grant-medal-select').value,
        grantFrameId: el('grant-frame-select').value,
      }),
    });
    showToast('VIP, Medals & Frames updated!');
    await inspectUser(selectedUserUid);
    await refreshAll();
  } catch (err) {
    showToast(`Cosmetics error: ${err.message}`);
  }
});

el('save-economy-btn').addEventListener('click', async () => {
  if (!currentEconomy) return;
  try {
    const packs = [...document.querySelectorAll('#eco-packages-wrap tbody tr')].map((row, i) => ({
      id: currentEconomy.rechargePackages[i].id,
      label: row.querySelector('.pack-label').value.trim(),
      priceInr: Number(row.querySelector('.pack-price').value),
      coins: Number(row.querySelector('.pack-coins').value),
      tag: row.querySelector('.pack-tag').value.trim() || null,
      enabled: row.querySelector('.pack-enabled').checked,
    }));

    const levelBonusOverrides = {};
    document.querySelectorAll('.eco-ms-input').forEach((inp) => {
      levelBonusOverrides[inp.dataset.lv] = Number(inp.value);
    });

    await apiFetch('/api/admin/economy', {
      method: 'PUT',
      body: JSON.stringify({
        rechargePackages: packs,
        dailyBonusCoins: Number(el('eco-daily-bonus').value),
        welcomeBonusCoins: Number(el('eco-welcome-bonus').value),
        referralRewardCoins: Number(el('eco-referral-bonus').value),
        levelBonusOverrides,
      }),
    });
    showToast('Economy config saved!');
    await refreshAll();
  } catch (err) {
    showToast(`Economy save failed: ${err.message}`);
  }
});

el('send-broadcast-btn').addEventListener('click', async () => {
  try {
    const res = await apiFetch('/api/admin/broadcast', {
      method: 'POST',
      body: JSON.stringify({
        targetUid: el('broadcast-target-uid').value.trim(),
        title: el('broadcast-title').value.trim(),
        body: el('broadcast-body').value.trim(),
      }),
    });
    showToast(`Broadcast delivered to ${res.sentCount} user(s)!`);
    el('broadcast-title').value = '';
    el('broadcast-body').value = '';
  } catch (err) {
    showToast(`Broadcast failed: ${err.message}`);
  }
});

bootstrapAuth();
