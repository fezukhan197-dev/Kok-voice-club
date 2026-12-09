const crypto = require('node:crypto');
const path = require('node:path');
const express = require('express');
const admin = require('firebase-admin');
const { getFirestore, FieldValue } = require('firebase-admin/firestore');
const { RtcTokenBuilder, RtcRole } = require('agora-token');

const PORT = parseInt(process.env.PORT || '8080', 10);
const AGORA_APP_ID = (process.env.AGORA_APP_ID || '').trim();
const AGORA_APP_CERTIFICATE = (process.env.AGORA_APP_CERTIFICATE || '').trim();
const FIREBASE_PROJECT_ID = (process.env.FIREBASE_PROJECT_ID || 'gen-lang-client-0993157698').trim();
const FIRESTORE_DATABASE_ID = (
  process.env.FIRESTORE_DATABASE_ID || 'ai-studio-android-kokvoice-8444c86e-d95e-4c56-9492-6e53b9e565dd'
).trim();
const TOKEN_TTL_SECONDS = Math.min(Math.max(parseInt(process.env.TOKEN_TTL_SECONDS || '3600', 10), 300), 86400);

const FIREBASE_WEB_API_KEY = (process.env.FIREBASE_WEB_API_KEY || '').trim();
const RAZORPAY_KEY_ID = (process.env.RAZORPAY_KEY_ID || '').trim();
const RAZORPAY_KEY_SECRET = (process.env.RAZORPAY_KEY_SECRET || '').trim();
const RAZORPAY_WEBHOOK_SECRET = (process.env.RAZORPAY_WEBHOOK_SECRET || '').trim();
const MERCHANT_UPI_ID = (process.env.MERCHANT_UPI_ID || '').trim();
const MERCHANT_NAME = (process.env.MERCHANT_NAME || 'KOK VOICE CHAT').trim();
const MASTER_ADMIN_EMAIL = 'fezukhan197@gmail.com';
const SP_PER_LEVEL = 10_000_000;
const MAX_LEVEL = 100;

const DEFAULT_RECHARGE_PACKAGES = [
  { id: 'pack_130', priceInr: 130, coins: 3_000_000, label: 'Starter Pouch', tag: null, enabled: true },
  { id: 'pack_450', priceInr: 450, coins: 10_000_000, label: 'Party Crate', tag: 'POPULAR', enabled: true },
  { id: 'pack_1100', priceInr: 1100, coins: 25_000_000, label: 'Royal Chest', tag: null, enabled: true },
  { id: 'pack_2200', priceInr: 2200, coins: 50_000_000, label: 'Imperial Vault', tag: 'HOT', enabled: true },
  { id: 'pack_4300', priceInr: 4300, coins: 100_000_000, label: 'Sovereign Hoard', tag: 'BEST VALUE', enabled: true },
  { id: 'pack_6500', priceInr: 6500, coins: 150_000_000, label: 'Legend Treasury', tag: 'MEGA', enabled: true },
];

const DEFAULT_ECONOMY_CONFIG = {
  rechargePackages: DEFAULT_RECHARGE_PACKAGES,
  giftPriceOverrides: {},
  dailyBonusCoins: 100_000,
  welcomeBonusCoins: 5_000_000,
  referralRewardCoins: 500_000,
  levelBonusOverrides: {
    10: 5_000_000,
    20: 10_000_000,
    30: 20_000_000,
    40: 35_000_000,
    50: 50_000_000,
    60: 75_000_000,
    70: 100_000_000,
    80: 150_000_000,
    90: 200_000_000,
    100: 500_000_000,
  },
};

if (!admin.apps.length) {
  admin.initializeApp({
    projectId: FIREBASE_PROJECT_ID || undefined,
  });
}

const firestore = getFirestore(admin.app(), FIRESTORE_DATABASE_ID);
const app = express();

// Capture rawBody on webhook route so Razorpay HMAC verification uses exact bytes.
app.use(
  express.json({
    limit: '256kb',
    verify: (req, _res, buf) => {
      req.rawBody = buf.toString('utf8');
    },
  })
);

function generateTxId(prefix) {
  return `${prefix}_${crypto.randomBytes(5).toString('hex').toUpperCase()}`;
}

function calculateLevel(sp) {
  const safeSp = Math.max(0, Number(sp) || 0);
  return Math.min(Math.max(Math.floor(safeSp / SP_PER_LEVEL), 1), MAX_LEVEL);
}

function resolveSplitBalances(userData = {}) {
  const total = Math.max(0, Number(userData.coins) || 0);
  const hasAvail = typeof userData.availableCoins === 'number';
  const hasBonus = typeof userData.bonusCoins === 'number';
  if (hasAvail && hasBonus) {
    return {
      availableCoins: Math.max(0, userData.availableCoins),
      bonusCoins: Math.max(0, userData.bonusCoins),
    };
  }
  if (hasBonus) {
    const bonus = Math.min(Math.max(0, userData.bonusCoins), total);
    return { availableCoins: Math.max(0, total - bonus), bonusCoins: bonus };
  }
  if (hasAvail) {
    const avail = Math.min(Math.max(0, userData.availableCoins), total);
    return { availableCoins: avail, bonusCoins: Math.max(0, total - avail) };
  }
  const legacyBonus = total <= DEFAULT_ECONOMY_CONFIG.welcomeBonusCoins ? total : 0;
  return { availableCoins: Math.max(0, total - legacyBonus), bonusCoins: legacyBonus };
}

async function getEconomyConfig() {
  const snap = await firestore.collection('app_config').doc('economy').get();
  if (!snap.exists) return DEFAULT_ECONOMY_CONFIG;
  const data = snap.data() || {};
  return {
    rechargePackages:
      Array.isArray(data.rechargePackages) && data.rechargePackages.length > 0
        ? data.rechargePackages
        : DEFAULT_RECHARGE_PACKAGES,
    giftPriceOverrides:
      data.giftPriceOverrides && typeof data.giftPriceOverrides === 'object' ? data.giftPriceOverrides : {},
    dailyBonusCoins:
      typeof data.dailyBonusCoins === 'number' ? data.dailyBonusCoins : DEFAULT_ECONOMY_CONFIG.dailyBonusCoins,
    welcomeBonusCoins:
      typeof data.welcomeBonusCoins === 'number' ? data.welcomeBonusCoins : DEFAULT_ECONOMY_CONFIG.welcomeBonusCoins,
    referralRewardCoins:
      typeof data.referralRewardCoins === 'number'
        ? data.referralRewardCoins
        : DEFAULT_ECONOMY_CONFIG.referralRewardCoins,
    levelBonusOverrides:
      data.levelBonusOverrides && typeof data.levelBonusOverrides === 'object'
        ? { ...DEFAULT_ECONOMY_CONFIG.levelBonusOverrides, ...data.levelBonusOverrides }
        : DEFAULT_ECONOMY_CONFIG.levelBonusOverrides,
  };
}

async function verifyBearerUser(req, res) {
  const authHeader = req.headers.authorization || '';
  const match = authHeader.match(/^Bearer\s+(.+)$/i);
  if (!match) {
    res.status(401).json({ error: 'Missing Authorization Bearer Firebase ID token.' });
    return null;
  }
  try {
    return await admin.auth().verifyIdToken(match[1], true);
  } catch (err) {
    res.status(401).json({ error: 'Invalid or expired Firebase authentication.' });
    return null;
  }
}

async function requireMasterAdmin(req, res, next) {
  const decoded = await verifyBearerUser(req, res);
  if (!decoded) return;
  const email = (decoded.email || '').trim().toLowerCase();
  if (email !== MASTER_ADMIN_EMAIL || decoded.email_verified !== true) {
    return res.status(403).json({
      error: `Master Admin access denied. Only verified ${MASTER_ADMIN_EMAIL} is authorized.`,
    });
  }
  req.adminUser = decoded;
  return next();
}

async function logAdminAction(adminUser, action, targetUid, details) {
  await firestore.collection('admin_activity_logs').add({
    adminUid: adminUser.uid,
    adminEmail: adminUser.email || MASTER_ADMIN_EMAIL,
    action: String(action || 'ADMIN_ACTION').slice(0, 80),
    targetUid: String(targetUid || '').slice(0, 128),
    details: String(details || '').slice(0, 500),
    createdAt: FieldValue.serverTimestamp(),
  });
}

function safeTimingEqualHex(expectedHex, providedHex) {
  if (!expectedHex || !providedHex || expectedHex.length !== providedHex.length) return false;
  return crypto.timingSafeEqual(Buffer.from(expectedHex, 'utf8'), Buffer.from(providedHex, 'utf8'));
}

async function creditOrderAtomically({ orderId, gatewayOrderId, gatewayPaymentId, paymentRefNote, verifiedBy }) {
  return firestore.runTransaction(async (tx) => {
    const orderRef = firestore.collection('payment_orders').doc(orderId);
    const orderSnap = await tx.get(orderRef);
    if (!orderSnap.exists) {
      throw new Error('Payment order not found.');
    }
    const order = orderSnap.data();
    if (order.status === 'SUCCESS') {
      return { alreadyCredited: true, orderId, txId: order.txId, coinsCredited: 0 };
    }
    if (order.status === 'FAILED' || order.status === 'REFUNDED') {
      throw new Error(`Order ${orderId} is already marked ${order.status}.`);
    }

    const userRef = firestore.collection('users').doc(order.userId);
    const userSnap = await tx.get(userRef);
    if (!userSnap.exists) {
      throw new Error('Target user account not found.');
    }
    const user = userSnap.data();
    const { availableCoins, bonusCoins } = resolveSplitBalances(user);
    const coinsToCredit = Math.max(0, Number(order.coins) || 0);
    const nextAvail = availableCoins + coinsToCredit;
    const nextTotal = nextAvail + bonusCoins;
    const txId = order.txId || generateTxId('RCH');

    tx.update(orderRef, {
      status: 'SUCCESS',
      gatewayOrderId: gatewayOrderId || order.gatewayOrderId || '',
      gatewayPaymentId: gatewayPaymentId || order.gatewayPaymentId || '',
      failureReason: paymentRefNote || verifiedBy || '',
      verifiedAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });

    // Strict Rule: Recharge credits availableCoins ONLY (0 SP).
    tx.update(userRef, {
      availableCoins: nextAvail,
      bonusCoins,
      coins: nextTotal,
      updatedAt: FieldValue.serverTimestamp(),
    });

    tx.set(userRef.collection('wallet_transactions').doc(), {
      userId: order.userId,
      txId: `${txId}_OK`,
      txType: 'RECHARGE',
      status: 'SUCCESS',
      senderId: user.kokDisplayId || order.kokDisplayId || order.userId,
      receiverId: 'KOK_TREASURY',
      paymentMethod: order.paymentMethod || 'RAZORPAY',
      title: `Recharge ₹${order.amountInr} Verified (0 SP)`,
      amount: coinsToCredit,
      createdAt: FieldValue.serverTimestamp(),
    });

    tx.set(userRef.collection('notifications').doc(), {
      targetUserId: order.userId,
      senderId: order.userId,
      type: 'ACCOUNT_UPDATE',
      title: 'Recharge Successful!',
      body: `+${coinsToCredit.toLocaleString('en-US')} coins added to Available Coins for ₹${order.amountInr}.`,
      referenceId: orderId,
      isRead: false,
      createdAt: FieldValue.serverTimestamp(),
    });

    return {
      alreadyCredited: false,
      orderId,
      txId,
      userId: order.userId,
      coinsCredited: coinsToCredit,
    };
  });
}

// =========================================================================
// PUBLIC HEALTH & ADMIN WEB CONFIG
// =========================================================================

app.get('/health', (_req, res) => {
  res.json({
    ok: true,
    configured: Boolean(AGORA_APP_ID && AGORA_APP_CERTIFICATE),
    razorpayConfigured: Boolean(RAZORPAY_KEY_ID && RAZORPAY_KEY_SECRET),
    databaseId: FIRESTORE_DATABASE_ID,
  });
});

app.get('/api/config/public', (_req, res) => {
  res.json({
    projectId: FIREBASE_PROJECT_ID,
    authDomain: `${FIREBASE_PROJECT_ID}.firebaseapp.com`,
    databaseId: FIRESTORE_DATABASE_ID,
    firebaseApiKey: FIREBASE_WEB_API_KEY,
    masterAdminEmail: MASTER_ADMIN_EMAIL,
    razorpayConfigured: Boolean(RAZORPAY_KEY_ID && RAZORPAY_KEY_SECRET),
    razorpayKeyId: RAZORPAY_KEY_ID,
    merchantUpiId: MERCHANT_UPI_ID,
  });
});

// Serve standalone KOK Voice Chat Master Admin Portal
const adminAppDir = path.join(__dirname, '..', 'admin-app');
app.use('/admin-app', express.static(adminAppDir));
app.use('/admin', express.static(adminAppDir));

// =========================================================================
// VOICE TOKEN ENDPOINT (PRESERVED)
// =========================================================================

app.post('/api/voice/token', async (req, res) => {
  try {
    if (!AGORA_APP_ID || !AGORA_APP_CERTIFICATE) {
      return res.status(503).json({
        error: 'Voice server is missing AGORA_APP_ID or AGORA_APP_CERTIFICATE.',
      });
    }

    const decoded = await verifyBearerUser(req, res);
    if (!decoded) return;
    const uid = decoded.uid;

    const roomId = typeof req.body?.roomId === 'string' ? req.body.roomId.trim() : '';
    if (!/^[a-zA-Z0-9_-]{3,128}$/.test(roomId)) {
      return res.status(400).json({ error: 'Invalid roomId.' });
    }

    const roomRef = firestore.collection('rooms').doc(roomId);
    const [roomSnap, memberSnap] = await Promise.all([
      roomRef.get(),
      roomRef.collection('members').doc(uid).get(),
    ]);

    if (!roomSnap.exists || roomSnap.get('status') !== 'LIVE') {
      return res.status(404).json({ error: 'Voice room is closed or does not exist.' });
    }

    if (!memberSnap.exists && roomSnap.get('ownerId') !== uid) {
      return res.status(403).json({ error: 'Join the room in Firestore before requesting voice audio.' });
    }

    const nowSec = Math.floor(Date.now() / 1000);
    const privilegeExpiredTs = nowSec + TOKEN_TTL_SECONDS;

    const token = RtcTokenBuilder.buildTokenWithUserAccount(
      AGORA_APP_ID,
      AGORA_APP_CERTIFICATE,
      roomId,
      uid,
      RtcRole.PUBLISHER,
      TOKEN_TTL_SECONDS,
      privilegeExpiredTs
    );

    return res.json({
      token,
      appId: AGORA_APP_ID,
      roomId,
      userAccount: uid,
      expiresInSeconds: TOKEN_TTL_SECONDS,
    });
  } catch (err) {
    console.error('Token issuance error:', err?.message || err);
    return res.status(500).json({ error: 'Voice token generation failed.' });
  }
});

// =========================================================================
// WALLET RECHARGE & PAYMENT VERIFICATION ENDPOINTS
// =========================================================================

app.post('/api/wallet/create-order', async (req, res) => {
  try {
    const decoded = await verifyBearerUser(req, res);
    if (!decoded) return;
    const uid = decoded.uid;

    const packageId = typeof req.body?.packageId === 'string' ? req.body.packageId.trim() : '';
    const paymentMethod = typeof req.body?.paymentMethod === 'string' ? req.body.paymentMethod.trim().slice(0, 40) : 'UPI';
    const economy = await getEconomyConfig();
    const pack = economy.rechargePackages.find((p) => p.id === packageId && p.enabled !== false);
    if (!pack) {
      return res.status(400).json({ error: 'Selected recharge package is unavailable.' });
    }

    const userSnap = await firestore.collection('users').doc(uid).get();
    const kokDisplayId = userSnap.exists ? userSnap.get('kokDisplayId') || uid : uid;

    const orderId = generateTxId('ORD');
    const txId = generateTxId('RCH');
    const gatewayConfigured = Boolean(RAZORPAY_KEY_ID && RAZORPAY_KEY_SECRET);
    let gatewayOrderId = '';
    let gatewayProvider = 'UPI / MANUAL';

    if (gatewayConfigured) {
      const auth = Buffer.from(`${RAZORPAY_KEY_ID}:${RAZORPAY_KEY_SECRET}`).toString('base64');
      const rzpResp = await fetch('https://api.razorpay.com/v1/orders', {
        method: 'POST',
        headers: {
          Authorization: `Basic ${auth}`,
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({
          amount: Math.round(Number(pack.priceInr) * 100),
          currency: 'INR',
          receipt: orderId,
          notes: { userId: uid, kokDisplayId, packageId: pack.id, txId },
        }),
      });
      const rzpJson = await rzpResp.json();
      if (!rzpResp.ok || !rzpJson?.id) {
        return res.status(502).json({
          error: rzpJson?.error?.description || 'Failed to create Razorpay order.',
        });
      }
      gatewayOrderId = rzpJson.id;
      gatewayProvider = 'RAZORPAY';
    }

    const upiDeepLink = MERCHANT_UPI_ID
      ? `upi://pay?pa=${encodeURIComponent(MERCHANT_UPI_ID)}&pn=${encodeURIComponent(MERCHANT_NAME)}&tr=${encodeURIComponent(
          orderId
        )}&tn=${encodeURIComponent(`KOK Coins ${pack.label}`)}&am=${encodeURIComponent(String(pack.priceInr))}&cu=INR`
      : '';

    await firestore.collection('payment_orders').doc(orderId).set({
      orderId,
      userId: uid,
      kokDisplayId,
      packageId: pack.id,
      amountInr: Number(pack.priceInr),
      coins: Number(pack.coins),
      status: 'PENDING',
      paymentMethod,
      gatewayOrderId,
      gatewayPaymentId: '',
      txId,
      failureReason: gatewayConfigured ? 'Awaiting Razorpay signature verification' : 'Awaiting UPI/Admin verification',
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });

    await firestore.collection('users').doc(uid).collection('wallet_transactions').add({
      userId: uid,
      txId,
      txType: 'RECHARGE',
      status: 'PENDING',
      senderId: kokDisplayId,
      receiverId: 'KOK_TREASURY',
      paymentMethod,
      title: `Recharge ₹${pack.priceInr} (${pack.label})`,
      amount: Number(pack.coins),
      createdAt: FieldValue.serverTimestamp(),
    });

    return res.json({
      orderId,
      txId,
      packageId: pack.id,
      amountInr: Number(pack.priceInr),
      coins: Number(pack.coins),
      status: 'PENDING',
      gatewayConfigured,
      gatewayProvider,
      gatewayOrderId,
      gatewayKeyId: gatewayConfigured ? RAZORPAY_KEY_ID : '',
      upiDeepLink,
      message: gatewayConfigured
        ? `Order ${orderId} created on Razorpay. Complete payment to verify and credit coins.`
        : `Order ${orderId} created as PENDING. Enter UPI reference or ask Admin to verify.`,
    });
  } catch (err) {
    console.error('create-order error:', err?.message || err);
    return res.status(500).json({ error: 'Unable to create recharge order.' });
  }
});

app.post('/api/wallet/verify-payment', async (req, res) => {
  try {
    const decoded = await verifyBearerUser(req, res);
    if (!decoded) return;
    const uid = decoded.uid;

    const orderId = typeof req.body?.orderId === 'string' ? req.body.orderId.trim() : '';
    const gatewayOrderId = typeof req.body?.gatewayOrderId === 'string' ? req.body.gatewayOrderId.trim() : '';
    const gatewayPaymentId = typeof req.body?.gatewayPaymentId === 'string' ? req.body.gatewayPaymentId.trim() : '';
    const gatewaySignature = typeof req.body?.gatewaySignature === 'string' ? req.body.gatewaySignature.trim() : '';
    const upiReference = typeof req.body?.upiReference === 'string' ? req.body.upiReference.trim().slice(0, 80) : '';

    if (!orderId) {
      return res.status(400).json({ error: 'orderId is required.' });
    }

    const orderRef = firestore.collection('payment_orders').doc(orderId);
    const orderSnap = await orderRef.get();
    if (!orderSnap.exists) {
      return res.status(404).json({ error: 'Payment order not found.' });
    }
    const order = orderSnap.data();
    if (order.userId !== uid) {
      return res.status(403).json({ error: 'You cannot verify another user payment order.' });
    }

    if (order.status === 'SUCCESS') {
      return res.json({
        orderId,
        txId: order.txId,
        status: 'SUCCESS',
        coinsCredited: 0,
        message: 'Order already verified and credited.',
      });
    }

    // 1. Cryptographic Razorpay signature verification
    if (RAZORPAY_KEY_SECRET && gatewayPaymentId && gatewaySignature) {
      const expectedOrderId = order.gatewayOrderId || gatewayOrderId;
      const expectedSig = crypto
        .createHmac('sha256', RAZORPAY_KEY_SECRET)
        .update(`${expectedOrderId}|${gatewayPaymentId}`)
        .digest('hex');

      if (!safeTimingEqualHex(expectedSig, gatewaySignature.toLowerCase())) {
        await orderRef.update({
          status: 'FAILED',
          gatewayPaymentId,
          failureReason: 'Signature verification failed',
          updatedAt: FieldValue.serverTimestamp(),
        });
        return res.status(400).json({ error: 'Payment signature verification failed. No coins credited.' });
      }

      const creditResult = await creditOrderAtomically({
        orderId,
        gatewayOrderId: expectedOrderId,
        gatewayPaymentId,
        paymentRefNote: 'Verified Razorpay HMAC signature',
        verifiedBy: 'RAZORPAY_HMAC',
      });

      return res.json({
        orderId,
        txId: creditResult.txId,
        status: 'SUCCESS',
        coinsCredited: creditResult.coinsCredited,
        message: `Verified! +${creditResult.coinsCredited.toLocaleString('en-US')} coins added to Available Coins.`,
      });
    }

    // 2. Manual UPI / UTR submission remains PENDING for Admin Portal review (NO fake client credit)
    if (upiReference.length >= 6) {
      await orderRef.update({
        gatewayPaymentId: upiReference,
        failureReason: `UPI Ref ${upiReference} submitted — awaiting Admin approval`,
        updatedAt: FieldValue.serverTimestamp(),
      });
      return res.json({
        orderId,
        txId: order.txId || '',
        status: 'PENDING',
        coinsCredited: 0,
        message: `Reference ${upiReference} saved on order ${orderId}. Coins will credit once verified.`,
      });
    }

    return res.status(400).json({
      error: 'Payment remains unverified. Complete Razorpay checkout or submit a valid UPI reference (>= 6 chars).',
    });
  } catch (err) {
    console.error('verify-payment error:', err?.message || err);
    return res.status(500).json({ error: err?.message || 'Payment verification failed.' });
  }
});

app.post('/api/wallet/webhook', async (req, res) => {
  try {
    if (!RAZORPAY_WEBHOOK_SECRET) {
      return res.status(503).json({ error: 'Webhook secret not configured.' });
    }
    const providedSig = String(req.headers['x-razorpay-signature'] || '').trim().toLowerCase();
    const expectedSig = crypto
      .createHmac('sha256', RAZORPAY_WEBHOOK_SECRET)
      .update(req.rawBody || '')
      .digest('hex');

    if (!safeTimingEqualHex(expectedSig, providedSig)) {
      return res.status(400).json({ error: 'Invalid webhook signature.' });
    }

    const event = req.body?.event;
    if (event === 'payment.captured' || event === 'order.paid') {
      const payment = req.body?.payload?.payment?.entity;
      const orderEntity = req.body?.payload?.order?.entity;
      const gatewayOrderId = payment?.order_id || orderEntity?.id || '';
      const receiptOrderId = orderEntity?.receipt || payment?.notes?.receipt || '';

      let targetOrderId = receiptOrderId;
      if (!targetOrderId && gatewayOrderId) {
        const snap = await firestore
          .collection('payment_orders')
          .where('gatewayOrderId', '==', gatewayOrderId)
          .limit(1)
          .get();
        if (!snap.empty) targetOrderId = snap.docs[0].id;
      }

      if (targetOrderId) {
        await creditOrderAtomically({
          orderId: targetOrderId,
          gatewayOrderId,
          gatewayPaymentId: payment?.id || '',
          paymentRefNote: `Verified via webhook (${event})`,
          verifiedBy: 'RAZORPAY_WEBHOOK',
        });
      }
    }

    return res.json({ ok: true });
  } catch (err) {
    console.error('webhook error:', err?.message || err);
    return res.status(500).json({ error: 'Webhook processing failed.' });
  }
});

// =========================================================================
// MASTER ADMIN WEB PORTAL APIS (fezukhan197@gmail.com ONLY)
// =========================================================================

app.get('/api/admin/overview', requireMasterAdmin, async (_req, res) => {
  try {
    const [usersSnap, ordersSnap, giftsSnap, roomsSnap, logsSnap, economy] = await Promise.all([
      firestore.collection('users').limit(250).get(),
      firestore.collection('payment_orders').orderBy('createdAt', 'desc').limit(120).get(),
      firestore.collection('gift_history').orderBy('createdAt', 'desc').limit(120).get(),
      firestore.collection('rooms').where('status', '==', 'LIVE').limit(100).get(),
      firestore.collection('admin_activity_logs').orderBy('createdAt', 'desc').limit(80).get(),
      getEconomyConfig(),
    ]);

    const users = usersSnap.docs.map((d) => ({ id: d.id, ...d.data() }));
    const orders = ordersSnap.docs.map((d) => ({ id: d.id, ...d.data() }));
    const gifts = giftsSnap.docs.map((d) => ({ id: d.id, ...d.data() }));
    const rooms = roomsSnap.docs.map((d) => ({ id: d.id, ...d.data() }));
    const logs = logsSnap.docs.map((d) => ({ id: d.id, ...d.data() }));

    const pendingOrders = orders.filter((o) => o.status === 'PENDING');
    const successOrders = orders.filter((o) => o.status === 'SUCCESS');
    const totalRevenueInr = successOrders.reduce((acc, o) => acc + (Number(o.amountInr) || 0), 0);
    const totalCirculationCoins = users.reduce((acc, u) => acc + (Number(u.coins) || 0), 0);
    const totalSp = users.reduce((acc, u) => acc + (Number(u.sp) || 0), 0);

    // Suspicious Transaction Alerts detection
    const alerts = [];
    const failedCountsByUser = {};
    const seenGatewayRefs = {};

    orders.forEach((o) => {
      if (o.status === 'FAILED') {
        failedCountsByUser[o.userId] = (failedCountsByUser[o.userId] || 0) + 1;
      }
      const ref = (o.gatewayPaymentId || '').trim();
      if (ref.length >= 4) {
        if (seenGatewayRefs[ref] && seenGatewayRefs[ref] !== o.orderId) {
          alerts.push({
            severity: 'HIGH',
            code: 'DUPLICATE_PAYMENT_REF',
            title: `Duplicate Payment Reference: ${ref}`,
            detail: `Used on orders ${seenGatewayRefs[ref]} and ${o.orderId} (User ${o.kokDisplayId || o.userId}).`,
            userId: o.userId,
          });
        } else {
          seenGatewayRefs[ref] = o.orderId;
        }
      }
    });

    Object.entries(failedCountsByUser).forEach(([uid, count]) => {
      if (count >= 3) {
        alerts.push({
          severity: 'MEDIUM',
          code: 'REPEATED_FAILED_PAYMENTS',
          title: `${count} Failed Payments Detected`,
          detail: `User ${uid} recorded ${count} failed payment verification attempts.`,
          userId: uid,
        });
      }
    });

    gifts.forEach((g) => {
      if ((Number(g.totalCoins) || 0) >= 100_000_000) {
        alerts.push({
          severity: 'MEDIUM',
          code: 'HIGH_VALUE_GIFT',
          title: `High-Value Gift (${Number(g.totalCoins).toLocaleString('en-US')} coins)`,
          detail: `${g.senderName || g.senderId} sent ${g.quantity}x ${g.giftName} to ${g.receiverName || g.receiverId}.`,
          userId: g.senderId,
        });
      }
      if (g.senderId === g.receiverId && (Number(g.spAwarded) || 0) > 0) {
        alerts.push({
          severity: 'HIGH',
          code: 'SELF_GIFT_SP_ANOMALY',
          title: 'Self-Gift SP Anomaly',
          detail: `Gift ${g.id} credited SP on self-gift.`,
          userId: g.senderId,
        });
      }
    });

    return res.json({
      stats: {
        totalUsers: users.length,
        liveRooms: rooms.length,
        pendingOrders: pendingOrders.length,
        successOrders: successOrders.length,
        totalRevenueInr,
        totalCirculationCoins,
        totalSp,
        alertCount: alerts.length,
      },
      alerts: alerts.slice(0, 30),
      orders,
      gifts,
      rooms,
      logs,
      economy,
    });
  } catch (err) {
    console.error('admin overview error:', err?.message || err);
    return res.status(500).json({ error: 'Failed to load admin overview.' });
  }
});

app.get('/api/admin/users', requireMasterAdmin, async (req, res) => {
  try {
    const q = String(req.query.q || '').trim().toLowerCase();
    const snap = await firestore.collection('users').limit(250).get();
    let list = snap.docs.map((d) => {
      const data = d.data();
      const split = resolveSplitBalances(data);
      return {
        userId: data.userId || d.id,
        kokDisplayId: data.kokDisplayId || '',
        username: data.username || 'User',
        email: data.email || '',
        onlineStatus: data.onlineStatus || 'OFFLINE',
        coins: Number(data.coins) || 0,
        availableCoins: split.availableCoins,
        bonusCoins: split.bonusCoins,
        sp: Number(data.sp) || 0,
        userLevel: calculateLevel(data.sp || 0),
        vipTier: data.vipTier || 'NONE',
        unlockedMedals: data.unlockedMedals || '',
        unlockedFrames: data.unlockedFrames || '',
        claimedMilestoneLevels: data.claimedMilestoneLevels || '',
        sentGiftCoins: Number(data.sentGiftCoins) || 0,
        receivedGiftCoins: Number(data.receivedGiftCoins) || 0,
      };
    });
    if (q) {
      list = list.filter(
        (u) =>
          u.userId.toLowerCase().includes(q) ||
          u.kokDisplayId.toLowerCase().includes(q) ||
          u.username.toLowerCase().includes(q) ||
          u.email.toLowerCase().includes(q)
      );
    }
    return res.json({ users: list.slice(0, 100) });
  } catch (err) {
    return res.status(500).json({ error: 'Failed to load users.' });
  }
});

app.get('/api/admin/users/:uid', requireMasterAdmin, async (req, res) => {
  try {
    const uid = String(req.params.uid || '').trim();
    const userRef = firestore.collection('users').doc(uid);
    const [userSnap, txSnap, ordersSnap] = await Promise.all([
      userRef.get(),
      userRef.collection('wallet_transactions').orderBy('createdAt', 'desc').limit(100).get(),
      firestore.collection('payment_orders').where('userId', '==', uid).limit(50).get(),
    ]);
    if (!userSnap.exists) {
      return res.status(404).json({ error: 'User not found.' });
    }
    const data = userSnap.data();
    return res.json({
      user: { ...data, ...resolveSplitBalances(data), userId: uid },
      transactions: txSnap.docs.map((d) => ({ id: d.id, ...d.data() })),
      orders: ordersSnap.docs.map((d) => ({ id: d.id, ...d.data() })),
    });
  } catch (err) {
    return res.status(500).json({ error: 'Failed to load user details.' });
  }
});

app.post('/api/admin/users/:uid/adjust-coins', requireMasterAdmin, async (req, res) => {
  try {
    const uid = String(req.params.uid || '').trim();
    const bucket = req.body?.bucket === 'BONUS' ? 'BONUS' : 'AVAILABLE';
    const delta = Math.trunc(Number(req.body?.delta));
    const reason = String(req.body?.reason || 'Admin balance adjustment').trim().slice(0, 120);
    if (!Number.isFinite(delta) || delta === 0) {
      return res.status(400).json({ error: 'Non-zero integer delta is required.' });
    }

    const result = await firestore.runTransaction(async (tx) => {
      const userRef = firestore.collection('users').doc(uid);
      const snap = await tx.get(userRef);
      if (!snap.exists) throw new Error('User not found.');
      const user = snap.data();
      const split = resolveSplitBalances(user);
      const nextAvail = bucket === 'AVAILABLE' ? Math.max(0, split.availableCoins + delta) : split.availableCoins;
      const nextBonus = bucket === 'BONUS' ? Math.max(0, split.bonusCoins + delta) : split.bonusCoins;
      const nextTotal = nextAvail + nextBonus;

      tx.update(userRef, {
        availableCoins: nextAvail,
        bonusCoins: nextBonus,
        coins: nextTotal,
        updatedAt: FieldValue.serverTimestamp(),
      });

      const txId = generateTxId('ADM');
      tx.set(userRef.collection('wallet_transactions').doc(), {
        userId: uid,
        txId,
        txType: 'ADMIN',
        status: 'SUCCESS',
        senderId: delta >= 0 ? 'MASTER_ADMIN' : user.kokDisplayId || uid,
        receiverId: delta >= 0 ? user.kokDisplayId || uid : 'MASTER_ADMIN',
        paymentMethod: `ADMIN_${bucket}`,
        title: `${reason} (${bucket === 'BONUS' ? 'Bonus' : 'Available'} • 0 SP)`,
        amount: delta,
        createdAt: FieldValue.serverTimestamp(),
      });

      tx.set(userRef.collection('notifications').doc(), {
        targetUserId: uid,
        senderId: uid,
        type: 'ACCOUNT_UPDATE',
        title: delta >= 0 ? 'Admin Coin Credit' : 'Admin Coin Adjustment',
        body: `${delta >= 0 ? '+' : ''}${delta.toLocaleString('en-US')} ${bucket.toLowerCase()} coins (${reason}).`,
        referenceId: txId,
        isRead: false,
        createdAt: FieldValue.serverTimestamp(),
      });

      return { availableCoins: nextAvail, bonusCoins: nextBonus, coins: nextTotal, txId };
    });

    await logAdminAction(
      req.adminUser,
      'ADJUST_COINS',
      uid,
      `${delta >= 0 ? '+' : ''}${delta} ${bucket} coins (${reason})`
    );
    return res.json({ ok: true, ...result });
  } catch (err) {
    return res.status(400).json({ error: err?.message || 'Failed to adjust coins.' });
  }
});

app.post('/api/admin/users/:uid/sp-level', requireMasterAdmin, async (req, res) => {
  try {
    const uid = String(req.params.uid || '').trim();
    const targetSp = Math.max(0, Math.trunc(Number(req.body?.sp)));
    const reason = String(req.body?.reason || 'Admin SP calibration').trim().slice(0, 120);
    if (!Number.isFinite(targetSp)) {
      return res.status(400).json({ error: 'Valid non-negative SP integer is required.' });
    }
    const nextLevel = calculateLevel(targetSp);

    await firestore.runTransaction(async (tx) => {
      const userRef = firestore.collection('users').doc(uid);
      const publicRef = firestore.collection('public_users').doc(uid);
      const snap = await tx.get(userRef);
      if (!snap.exists) throw new Error('User not found.');
      tx.update(userRef, {
        sp: targetSp,
        userLevel: nextLevel,
        updatedAt: FieldValue.serverTimestamp(),
      });
      tx.set(
        publicRef,
        {
          sp: targetSp,
          userLevel: nextLevel,
          updatedAt: FieldValue.serverTimestamp(),
        },
        { merge: true }
      );
      tx.set(userRef.collection('notifications').doc(), {
        targetUserId: uid,
        senderId: uid,
        type: 'ACCOUNT_UPDATE',
        title: 'SP & Level Updated by Admin',
        body: `Your SP is now ${targetSp.toLocaleString('en-US')} (Level ${nextLevel}). ${reason}`,
        referenceId: `LV${nextLevel}`,
        isRead: false,
        createdAt: FieldValue.serverTimestamp(),
      });
    });

    await logAdminAction(req.adminUser, 'EDIT_SP_LEVEL', uid, `Set SP=${targetSp}, Level=${nextLevel} (${reason})`);
    return res.json({ ok: true, sp: targetSp, userLevel: nextLevel });
  } catch (err) {
    return res.status(400).json({ error: err?.message || 'Failed to update SP/level.' });
  }
});

app.post('/api/admin/users/:uid/cosmetics', requireMasterAdmin, async (req, res) => {
  try {
    const uid = String(req.params.uid || '').trim();
    const vipTier = ['NONE', 'VIP', 'SVIP'].includes(req.body?.vipTier) ? req.body.vipTier : undefined;
    const grantMedalId = typeof req.body?.grantMedalId === 'string' ? req.body.grantMedalId.trim() : '';
    const revokeMedalId = typeof req.body?.revokeMedalId === 'string' ? req.body.revokeMedalId.trim() : '';
    const grantFrameId = typeof req.body?.grantFrameId === 'string' ? req.body.grantFrameId.trim() : '';
    const revokeFrameId = typeof req.body?.revokeFrameId === 'string' ? req.body.revokeFrameId.trim() : '';

    const updated = await firestore.runTransaction(async (tx) => {
      const userRef = firestore.collection('users').doc(uid);
      const publicRef = firestore.collection('public_users').doc(uid);
      const snap = await tx.get(userRef);
      if (!snap.exists) throw new Error('User not found.');
      const user = snap.data();

      const parseCsv = (raw) =>
        String(raw || '')
          .split(',')
          .map((s) => s.trim())
          .filter(Boolean);

      const medals = new Set(parseCsv(user.unlockedMedals));
      const equippedMedals = new Set(parseCsv(user.equippedMedals));
      const frames = new Set(parseCsv(user.unlockedFrames));
      let equippedFrame = user.equippedFrame || null;

      if (grantMedalId) medals.add(grantMedalId);
      if (revokeMedalId) {
        medals.delete(revokeMedalId);
        equippedMedals.delete(revokeMedalId);
      }
      if (grantFrameId) frames.add(grantFrameId);
      if (revokeFrameId) {
        frames.delete(revokeFrameId);
        if (equippedFrame === revokeFrameId) equippedFrame = null;
      }

      const nextVip = vipTier || user.vipTier || 'NONE';
      if (nextVip === 'VIP') {
        medals.add('medal_vip_guardian');
        frames.add('frame_vip_violet');
      } else if (nextVip === 'SVIP') {
        medals.add('medal_svip_sovereign');
        frames.add('frame_svip_gold');
      }

      const nextUnlockedMedals = Array.from(medals).join(',');
      const nextEquippedMedals = Array.from(equippedMedals).join(',');
      const nextUnlockedFrames = Array.from(frames).join(',');

      const patch = {
        vipTier: nextVip,
        unlockedMedals: nextUnlockedMedals,
        equippedMedals: nextEquippedMedals,
        unlockedFrames: nextUnlockedFrames,
        updatedAt: FieldValue.serverTimestamp(),
      };
      if (equippedFrame) {
        patch.equippedFrame = equippedFrame;
      } else {
        patch.equippedFrame = FieldValue.delete();
      }

      tx.update(userRef, patch);
      const pubPatch = {
        vipTier: nextVip,
        equippedMedals: nextEquippedMedals,
        updatedAt: FieldValue.serverTimestamp(),
      };
      if (equippedFrame) pubPatch.equippedFrame = equippedFrame;
      else pubPatch.equippedFrame = FieldValue.delete();
      tx.set(publicRef, pubPatch, { merge: true });

      return { vipTier: nextVip, unlockedMedals: nextUnlockedMedals, unlockedFrames: nextUnlockedFrames };
    });

    await logAdminAction(
      req.adminUser,
      'UPDATE_COSMETICS_VIP',
      uid,
      JSON.stringify({ vipTier, grantMedalId, revokeMedalId, grantFrameId, revokeFrameId })
    );
    return res.json({ ok: true, ...updated });
  } catch (err) {
    return res.status(400).json({ error: err?.message || 'Failed to update cosmetics/VIP.' });
  }
});

app.post('/api/admin/orders/:orderId/resolve', requireMasterAdmin, async (req, res) => {
  try {
    const orderId = String(req.params.orderId || '').trim();
    const decision = String(req.body?.decision || '').toUpperCase();
    const note = String(req.body?.note || '').trim().slice(0, 180);

    if (decision === 'APPROVE') {
      const credit = await creditOrderAtomically({
        orderId,
        gatewayOrderId: '',
        gatewayPaymentId: note || 'ADMIN_APPROVED',
        paymentRefNote: note || `Approved by ${MASTER_ADMIN_EMAIL}`,
        verifiedBy: 'MASTER_ADMIN',
      });
      await logAdminAction(
        req.adminUser,
        'APPROVE_ORDER',
        credit.userId || orderId,
        `Approved order ${orderId} (+${credit.coinsCredited} coins)`
      );
      return res.json({ ok: true, ...credit });
    }

    if (decision === 'FAIL' || decision === 'REFUND') {
      const result = await firestore.runTransaction(async (tx) => {
        const orderRef = firestore.collection('payment_orders').doc(orderId);
        const orderSnap = await tx.get(orderRef);
        if (!orderSnap.exists) throw new Error('Order not found.');
        const order = orderSnap.data();

        const userRef = firestore.collection('users').doc(order.userId);
        const userSnap = await tx.get(userRef);

        if (decision === 'REFUND' && order.status === 'SUCCESS' && userSnap.exists) {
          const user = userSnap.data();
          const split = resolveSplitBalances(user);
          const coinsBack = Math.max(0, Number(order.coins) || 0);
          const nextAvail = Math.max(0, split.availableCoins - coinsBack);
          const nextTotal = nextAvail + split.bonusCoins;
          tx.update(userRef, {
            availableCoins: nextAvail,
            coins: nextTotal,
            updatedAt: FieldValue.serverTimestamp(),
          });
          tx.set(userRef.collection('wallet_transactions').doc(), {
            userId: order.userId,
            txId: `${order.txId || orderId}_RFD`,
            txType: 'RECHARGE',
            status: 'REFUNDED',
            senderId: user.kokDisplayId || order.userId,
            receiverId: 'KOK_TREASURY',
            paymentMethod: order.paymentMethod || 'ADMIN_REFUND',
            title: `Order ${orderId} Refunded (0 SP)`,
            amount: -coinsBack,
            createdAt: FieldValue.serverTimestamp(),
          });
        }

        tx.update(orderRef, {
          status: decision === 'REFUND' ? 'REFUNDED' : 'FAILED',
          failureReason: note || `Marked ${decision} by Master Admin`,
          updatedAt: FieldValue.serverTimestamp(),
        });
        return { orderId, userId: order.userId, status: decision === 'REFUND' ? 'REFUNDED' : 'FAILED' };
      });

      await logAdminAction(
        req.adminUser,
        `ORDER_${decision}`,
        result.userId,
        `Order ${orderId} -> ${result.status} (${note})`
      );
      return res.json({ ok: true, ...result });
    }

    return res.status(400).json({ error: 'Decision must be APPROVE, FAIL, or REFUND.' });
  } catch (err) {
    return res.status(400).json({ error: err?.message || 'Failed to resolve order.' });
  }
});

app.get('/api/admin/economy', requireMasterAdmin, async (_req, res) => {
  try {
    return res.json(await getEconomyConfig());
  } catch (err) {
    return res.status(500).json({ error: 'Failed to load economy config.' });
  }
});

app.put('/api/admin/economy', requireMasterAdmin, async (req, res) => {
  try {
    const body = req.body || {};
    const current = await getEconomyConfig();

    const nextPacks = Array.isArray(body.rechargePackages)
      ? body.rechargePackages
          .map((p) => ({
            id: String(p.id || '').trim().slice(0, 40),
            priceInr: Math.max(1, Math.trunc(Number(p.priceInr) || 0)),
            coins: Math.max(1, Math.trunc(Number(p.coins) || 0)),
            label: String(p.label || 'Recharge Pack').trim().slice(0, 40),
            tag: p.tag ? String(p.tag).trim().slice(0, 20) : null,
            enabled: p.enabled !== false,
          }))
          .filter((p) => p.id.length > 0)
      : current.rechargePackages;

    const cleanMap = (obj) => {
      if (!obj || typeof obj !== 'object') return {};
      const out = {};
      Object.entries(obj).forEach(([k, v]) => {
        const num = Math.trunc(Number(v));
        if (k && Number.isFinite(num) && num >= 0) out[String(k)] = num;
      });
      return out;
    };

    const nextConfig = {
      rechargePackages: nextPacks.length > 0 ? nextPacks : DEFAULT_RECHARGE_PACKAGES,
      giftPriceOverrides:
        body.giftPriceOverrides !== undefined ? cleanMap(body.giftPriceOverrides) : current.giftPriceOverrides,
      dailyBonusCoins:
        body.dailyBonusCoins !== undefined
          ? Math.max(0, Math.trunc(Number(body.dailyBonusCoins) || 0))
          : current.dailyBonusCoins,
      welcomeBonusCoins:
        body.welcomeBonusCoins !== undefined
          ? Math.max(0, Math.trunc(Number(body.welcomeBonusCoins) || 0))
          : current.welcomeBonusCoins,
      referralRewardCoins:
        body.referralRewardCoins !== undefined
          ? Math.max(0, Math.trunc(Number(body.referralRewardCoins) || 0))
          : current.referralRewardCoins,
      levelBonusOverrides:
        body.levelBonusOverrides !== undefined ? cleanMap(body.levelBonusOverrides) : current.levelBonusOverrides,
      updatedAt: FieldValue.serverTimestamp(),
    };

    await firestore.collection('app_config').doc('economy').set(nextConfig);
    await logAdminAction(req.adminUser, 'UPDATE_ECONOMY_CONFIG', 'app_config/economy', 'Updated prices & bonuses');
    return res.json({ ok: true, economy: nextConfig });
  } catch (err) {
    return res.status(400).json({ error: err?.message || 'Failed to update economy config.' });
  }
});

app.post('/api/admin/rooms/:roomId/action', requireMasterAdmin, async (req, res) => {
  try {
    const roomId = String(req.params.roomId || '').trim();
    const action = String(req.body?.action || '').toUpperCase();
    const roomRef = firestore.collection('rooms').doc(roomId);
    const snap = await roomRef.get();
    if (!snap.exists) return res.status(404).json({ error: 'Room not found.' });

    if (action === 'CLOSE_ROOM') {
      await roomRef.update({ status: 'CLOSED', updatedAt: FieldValue.serverTimestamp() });
    } else if (action === 'RESET_ROCKET') {
      await roomRef.update({ rocketCoins: 0, rocketLevel: 0, updatedAt: FieldValue.serverTimestamp() });
    } else if (action === 'BOOST_ROCKET') {
      const current = Number(snap.get('rocketCoins')) || 0;
      const nextCoins = current + 10_000_000;
      const milestones = [10_000_000, 25_000_000, 50_000_000, 100_000_000, 250_000_000];
      const nextLv = milestones.filter((m) => nextCoins >= m).length;
      await roomRef.update({
        rocketCoins: nextCoins,
        rocketLevel: nextLv,
        updatedAt: FieldValue.serverTimestamp(),
      });
    } else {
      return res.status(400).json({ error: 'Unsupported room action.' });
    }

    await logAdminAction(req.adminUser, `ROOM_${action}`, roomId, `Executed ${action} on room ${roomId}`);
    return res.json({ ok: true, roomId, action });
  } catch (err) {
    return res.status(400).json({ error: err?.message || 'Failed to update room.' });
  }
});

app.post('/api/admin/broadcast', requireMasterAdmin, async (req, res) => {
  try {
    const title = String(req.body?.title || '').trim().slice(0, 140);
    const body = String(req.body?.body || '').trim().slice(0, 500);
    const targetUid = String(req.body?.targetUid || '').trim();
    if (!title || !body) {
      return res.status(400).json({ error: 'Title and message body are required.' });
    }

    let targets = [];
    if (targetUid) {
      const snap = await firestore.collection('users').doc(targetUid).get();
      if (!snap.exists) return res.status(404).json({ error: 'Target user not found.' });
      targets = [targetUid];
    } else {
      const snap = await firestore.collection('users').limit(200).get();
      targets = snap.docs.map((d) => d.id);
    }

    const chunks = [];
    for (let i = 0; i < targets.length; i += 400) {
      chunks.push(targets.slice(i, i + 400));
    }

    for (const group of chunks) {
      const batch = firestore.batch();
      group.forEach((uid) => {
        const ref = firestore.collection('users').doc(uid).collection('notifications').doc();
        batch.set(ref, {
          targetUserId: uid,
          senderId: req.adminUser.uid,
          type: 'ACCOUNT_UPDATE',
          title,
          body,
          referenceId: 'SYSTEM_BROADCAST',
          isRead: false,
          createdAt: FieldValue.serverTimestamp(),
        });
      });
      await batch.commit();
    }

    await logAdminAction(
      req.adminUser,
      'BROADCAST_NOTIFICATION',
      targetUid || 'ALL_USERS',
      `Sent "${title}" to ${targets.length} user(s)`
    );
    return res.json({ ok: true, sentCount: targets.length });
  } catch (err) {
    return res.status(500).json({ error: 'Failed to broadcast announcement.' });
  }
});

app.listen(PORT, () => {
  console.log(`KOK Voice Server & Master Admin Portal listening on port ${PORT}`);
});
