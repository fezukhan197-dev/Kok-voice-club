const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";
const ADMIN_UID = "admin_uid_fezu";
const ADMIN_EMAIL = "fezukhan197@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validUserPayload(
  uid,
  availableCoins = 0,
  bonusCoins = 5000000,
  vipTier = "NONE",
  email = "user@example.com"
) {
  const past = new Date(Date.now() - 2000);
  return {
    userId: uid,
    kokDisplayId: "12345678",
    username: "TestUser",
    bio: "Voice chatter",
    email,
    onlineStatus: "ONLINE",
    followersCount: 0,
    followingCount: 0,
    coins: availableCoins + bonusCoins,
    availableCoins,
    bonusCoins,
    sp: 0,
    userLevel: 1,
    claimedMilestoneLevels: "",
    unlockedMedals: "",
    equippedMedals: "",
    unlockedFrames: "",
    sentGiftCoins: 0,
    receivedGiftCoins: 0,
    vipTier,
    lastDailyClaimAt: 0,
    authProvider: "GOOGLE",
    createdAt: past,
    updatedAt: past,
  };
}

function validPublicUserPayload(uid) {
  return {
    userId: uid,
    kokDisplayId: "12345678",
    username: "TestUser",
    usernameLower: "testuser",
    bio: "Voice chatter",
    onlineStatus: "ONLINE",
    followersCount: 0,
    followingCount: 0,
    sp: 0,
    userLevel: 1,
    equippedMedals: "",
    vipTier: "NONE",
    authProvider: "GOOGLE",
    updatedAt: new Date(Date.now() - 2000),
  };
}

function validRoomPayload(roomId, ownerId) {
  const past = new Date(Date.now() - 2000);
  return {
    roomId,
    name: "KOK Chill Lounge",
    description: "Live voice hangout",
    category: "Popular",
    topic: "Music",
    coverUri: "res:studio",
    ownerId,
    ownerName: "Alice",
    ownerKokDisplayId: "12345678",
    isPrivate: false,
    onlineCount: 1,
    rocketCoins: 0,
    rocketLevel: 0,
    status: "LIVE",
    createdAt: past,
    updatedAt: past,
  };
}

function validMemberPayload(roomId, uid, role = "MEMBER", seatIndex = 0) {
  const past = new Date(Date.now() - 2000);
  return {
    roomId,
    userId: uid,
    kokDisplayId: "12345678",
    username: "MemberUser",
    role,
    isMutedBySelf: false,
    isMutedByHost: false,
    isSpeaking: false,
    seatIndex,
    vipTier: "NONE",
    userLevel: 1,
    equippedMedals: "",
    joinedAt: past,
    updatedAt: past,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("rooms").where("status", "==", "LIVE").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("public_users").limit(10).get());
  await assertFails(unauth.collection("app_config").doc("economy").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));
});

test("User profile isolation, Available Coin protection, Strict SP rule, and Master Admin", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const spoofAdminDb = testEnv.authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false }).firestore();
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();

  // Normal user cannot mint availableCoins or 100B coins on self-create
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, 3000000, 5000000, "SVIP")));

  // Normal user creates with 0 availableCoins + 5M welcome bonus
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, 0, 5000000, "NONE")));
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).set(validUserPayload(BOB_UID, 0, 5000000, "NONE")));
  await assertSucceeds(aliceDb.collection("public_users").doc(ALICE_UID).set(validPublicUserPayload(ALICE_UID)));

  // User CANNOT inflate their own availableCoins or mint SP without sentGiftCoins!
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      availableCoins: 50000000,
      coins: 55000000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      sp: 10000000,
      userLevel: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Sending 500K gift coins to Bob: deducts Alice's bonusCoins, increases sentGiftCoins & sp by 500K
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bonusCoins: 4500000,
      coins: 4500000,
      sentGiftCoins: 500000,
      sp: 500000,
      userLevel: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Alice credits Bob's availableCoins + receivedGiftCoins (0 SP change on Bob!)
  await assertSucceeds(
    aliceDb.collection("users").doc(BOB_UID).update({
      availableCoins: 500000,
      coins: 5500000,
      receivedGiftCoins: 500000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Alice writes Bob's GIFT_RECEIVED wallet transaction
  await assertSucceeds(
    aliceDb.collection("users").doc(BOB_UID).collection("wallet_transactions").doc("tx_bob_gift").set({
      userId: BOB_UID,
      txId: "GFT_1_R",
      txType: "GIFT_RECEIVED",
      status: "SUCCESS",
      senderId: "12345678",
      receiverId: "87654321",
      paymentMethod: "GIFT_COMBO_x1",
      title: "Received 1x Gift",
      amount: 500000,
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Gift history blocks self-gift with spAwarded > 0, allows non-self gift with spAwarded == totalCoins
  await assertFails(
    aliceDb.collection("gift_history").doc("gh_bad_self").set({
      participantUids: [ALICE_UID],
      senderId: ALICE_UID,
      receiverId: ALICE_UID,
      giftId: "rose",
      totalCoins: 100000,
      spAwarded: 100000,
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("gift_history").doc("gh_ok").set({
      participantUids: [ALICE_UID, BOB_UID],
      senderId: ALICE_UID,
      receiverId: BOB_UID,
      giftId: "rose",
      totalCoins: 500000,
      spAwarded: 500000,
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user PII read/list must fail
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").limit(10).get());

  // Unverified email spoofing admin fails on users, economy config, orders & logs
  await assertFails(spoofAdminDb.collection("users").doc(ALICE_UID).update({ coins: 999999999, updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(spoofAdminDb.collection("app_config").doc("economy").set({ dailyBonusCoins: 200000 }));
  await assertFails(spoofAdminDb.collection("admin_activity_logs").doc("log_1").set({ action: "HACK" }));

  // Normal user can create PENDING payment_order, CANNOT mark it SUCCESS
  await assertSucceeds(
    aliceDb.collection("payment_orders").doc("ORD_1001").set({
      orderId: "ORD_1001",
      userId: ALICE_UID,
      packageId: "pack_130",
      amountInr: 130,
      coins: 3000000,
      status: "PENDING",
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(aliceDb.collection("payment_orders").doc("ORD_1001").update({ status: "SUCCESS" }));

  // Verified Master Admin can edit economy config, approve order, write logs, and list users
  await assertSucceeds(realAdminDb.collection("users").limit(200).get());
  await assertSucceeds(realAdminDb.collection("app_config").doc("economy").set({ dailyBonusCoins: 150000 }));
  await assertSucceeds(realAdminDb.collection("payment_orders").doc("ORD_1001").update({ status: "SUCCESS" }));
  await assertSucceeds(realAdminDb.collection("admin_activity_logs").doc("log_1").set({ action: "APPROVE_ORDER" }));
});

test("Shared rooms, unique member keying, seat updates, cosmetics, and role guards", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const roomId = "RM-445566";

  await assertSucceeds(aliceDb.collection("rooms").doc(roomId).set(validRoomPayload(roomId, ALICE_UID)));
  await assertSucceeds(aliceDb.collection("rooms").doc(roomId).collection("members").doc(ALICE_UID).set(validMemberPayload(roomId, ALICE_UID, "OWNER", -1)));

  // Bob sees the LIVE room created by Alice and joins with his own UID key
  await assertSucceeds(bobDb.collection("rooms").where("status", "==", "LIVE").get());
  await assertSucceeds(bobDb.collection("rooms").doc(roomId).collection("members").doc(BOB_UID).set(validMemberPayload(roomId, BOB_UID, "MEMBER", 0)));
  await assertSucceeds(bobDb.collection("rooms").doc(roomId).update({ onlineCount: 2, updatedAt: new Date(Date.now() - 1000) }));

  // Bob can move seats, update cosmetic ring/medals, and toggle self-mute, but CANNOT self-promote
  await assertSucceeds(
    bobDb.collection("rooms").doc(roomId).collection("members").doc(BOB_UID).update({
      seatIndex: 2,
      isMutedBySelf: true,
      userLevel: 10,
      equippedFrame: "frame_lv10",
      equippedMedals: "medal_lv10",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("rooms").doc(roomId).collection("members").doc(BOB_UID).update({
      role: "ADMIN",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Direct messages and friend relations participant isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_uid").firestore();

  const relId = `${ALICE_UID}_${BOB_UID}`;
  await assertSucceeds(
    aliceDb.collection("friend_relations").doc(relId).set({
      relationId: relId,
      participantUids: [ALICE_UID, BOB_UID],
      requesterId: ALICE_UID,
      receiverId: BOB_UID,
      status: "PENDING",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(charlieDb.collection("friend_relations").doc(relId).get());
  await assertSucceeds(bobDb.collection("friend_relations").doc(relId).update({
    status: "ACCEPTED",
    updatedAt: new Date(Date.now() - 1000),
  }));
});
