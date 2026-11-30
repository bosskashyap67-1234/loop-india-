const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_creator_1";
const BOB_UID = "bob_viewer_2";
const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: denied across users, videos, wallet, and reports", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("videos").where("visibility", "==", "public").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("wallet").doc("summary").get());
  await assertFails(unauth.collection("reports").where("reporterId", "==", ALICE_UID).get());
});

test("User profile & isolated PII: owner access, public listing, anti-privilege escalation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(5000);

  // Valid user profile create (mirrors Kotlin UserRepository)
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "aarav_loops",
      displayName: "Aarav Sharma",
      bio: "Creator from Mumbai",
      accountRole: "creator",
      profileVisibility: "public",
      premiumActive: false,
      monetizedCreator: false,
      followersCount: 0,
      followingCount: 0,
      totalViews: 0,
      totalLikes: 0,
      interests: ["Music", "Tech"],
      referralCode: "LOOP-AARAV1",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject self-granting monetizedCreator on create
  await assertFails(
    bob.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      username: "bob_hack",
      displayName: "Bob",
      accountRole: "creator",
      profileVisibility: "public",
      premiumActive: false,
      monetizedCreator: true,
      followersCount: 0,
      followingCount: 0,
      totalViews: 0,
      totalLikes: 0,
      referralCode: "LOOP-BOB001",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject updating monetizedCreator by owner
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      monetizedCreator: true,
      updatedAt: pastDate(1000),
    })
  );

  // Public profile query succeeds with matching visibility filter; unfiltered fails
  await assertSucceeds(
    bob.collection("users").where("profileVisibility", "==", "public").get()
  );
  await assertFails(bob.collection("users").get());

  // Isolated PII under users/{uid}/private/info
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("private").doc("info").set({
      userId: ALICE_UID,
      email: "aarav@example.com",
      mobileNumber: "9876543210",
      notifLikes: true,
      notifComments: true,
      notifFollowers: true,
      notifRewards: true,
      notifMonetization: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("private").doc("info").get()
  );
});

test("Short videos, likes, comments & query alignment", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    alice.collection("videos").doc("vid_001").set({
      creatorId: ALICE_UID,
      creatorUsername: "aarav_loops",
      creatorDisplayName: "Aarav Sharma",
      caption: "Street food tour in Indore #Indore #Food",
      hashtags: ["Indore", "Food"],
      category: "Food",
      soundName: "Desi Beats - Loop Mix",
      videoUrl: "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerFun.mp4",
      durationSec: 28,
      qualityLabel: "720p",
      likesCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      viewsCount: 0,
      savesCount: 0,
      visibility: "public",
      sponsored: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject video duration outside 10..60s
  await assertFails(
    alice.collection("videos").doc("vid_bad").set({
      creatorId: ALICE_UID,
      creatorUsername: "aarav_loops",
      creatorDisplayName: "Aarav Sharma",
      caption: "Too short",
      hashtags: ["Test"],
      category: "Tech",
      soundName: "Original Sound",
      videoUrl: "https://example.com/v.mp4",
      durationSec: 5,
      qualityLabel: "720p",
      likesCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      viewsCount: 0,
      savesCount: 0,
      visibility: "public",
      sponsored: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Query alignment: visibility == public succeeds, unfiltered fails
  await assertSucceeds(
    bob.collection("videos").where("visibility", "==", "public").get()
  );
  await assertFails(bob.collection("videos").get());

  // Bob likes vid_001 & increments likesCount
  await assertSucceeds(
    bob.collection("videos").doc("vid_001").collection("likes").doc(BOB_UID).set({
      userId: BOB_UID,
      videoId: "vid_001",
      createdAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    bob.collection("videos").doc("vid_001").update({
      likesCount: 1,
      updatedAt: pastDate(1000),
    })
  );
  // Bob cannot hijack video caption
  await assertFails(
    bob.collection("videos").doc("vid_001").update({
      caption: "Hacked",
      updatedAt: pastDate(500),
    })
  );

  // Bob comments on vid_001
  await assertSucceeds(
    bob.collection("videos").doc("vid_001").collection("comments").doc("c_1").set({
      videoId: "vid_001",
      userId: BOB_UID,
      username: "bob_viewer",
      text: "Amazing street food reel!",
      likesCount: 0,
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    bob.collection("videos").doc("vid_001").collection("comments").where("videoId", "==", "vid_001").get()
  );
});

test("Rewards wallet anti-fraud, recharge pending lock, monetization 10k & ₹500 fee, subscriptions & reports", async () => {
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(8000);

  // Wallet initialization starts at 0
  await assertSucceeds(
    bob.collection("users").doc(BOB_UID).collection("wallet").doc("summary").set({
      userId: BOB_UID,
      pointsBalance: 0,
      totalEarnedPoints: 0,
      totalRedeemedPoints: 0,
      checkInStreak: 0,
      lastCheckInDate: "",
      videosWatchedToday: 0,
      likesGivenToday: 0,
      sharesToday: 0,
      dailyActionDate: "2026-11-28",
      referralCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid daily check-in (+25 pts)
  await assertSucceeds(
    bob.collection("users").doc(BOB_UID).collection("wallet").doc("summary").update({
      pointsBalance: 25,
      totalEarnedPoints: 25,
      checkInStreak: 1,
      lastCheckInDate: "2026-11-28",
      updatedAt: pastDate(1000),
    })
  );

  // Fraudulent +5000 point injection fails
  await assertFails(
    bob.collection("users").doc(BOB_UID).collection("wallet").doc("summary").update({
      pointsBalance: 5025,
      totalEarnedPoints: 5025,
      updatedAt: pastDate(500),
    })
  );

  // Recharge request must be pending_verification; client cannot mark success
  await assertSucceeds(
    bob.collection("users").doc(BOB_UID).collection("rechargeRequests").doc("rch_1").set({
      userId: BOB_UID,
      mobileNumber: "9876543210",
      operator: "Jio",
      amountInr: 49,
      pointsDeducted: 490,
      status: "pending_verification",
      providerTxnId: "LOOPRCH1001",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    bob.collection("users").doc(BOB_UID).collection("rechargeRequests").doc("rch_2").set({
      userId: BOB_UID,
      mobileNumber: "9876543210",
      operator: "Jio",
      amountInr: 49,
      pointsDeducted: 490,
      status: "success",
      providerTxnId: "LOOPRCH1002",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Monetization requires >=10,000 followers and ₹500 disclosed fee
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("monetizationApplications").doc("app_low").set({
      userId: ALICE_UID,
      channelName: "Aarav Loops",
      followersAtSubmission: 9999,
      applicationFeeInr: 500,
      feeDisclosedAccepted: true,
      paymentReference: "PAY_500_001",
      status: "pending_review",
      platformSharePercent: 55,
      creatorSharePercent: 45,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("monetizationApplications").doc("app_valid").set({
      userId: ALICE_UID,
      channelName: "Aarav Loops",
      followersAtSubmission: 12500,
      applicationFeeInr: 500,
      feeDisclosedAccepted: true,
      paymentReference: "PAY_500_002",
      status: "pending_review",
      platformSharePercent: 55,
      creatorSharePercent: 45,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Subscription create & cancel
  await assertSucceeds(
    bob.collection("users").doc(BOB_UID).collection("subscriptions").doc("sub_1").set({
      userId: BOB_UID,
      planId: "monthly_49",
      planName: "Loop Gold Monthly",
      amountInr: 49,
      status: "active",
      autoRenew: true,
      paymentRef: "GPB_49_001",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    bob.collection("users").doc(BOB_UID).collection("subscriptions").doc("sub_1").update({
      status: "cancelled",
      autoRenew: false,
      updatedAt: pastDate(500),
    })
  );

  // Content report scoped to reporterId
  await assertSucceeds(
    bob.collection("reports").doc("rep_1").set({
      reporterId: BOB_UID,
      targetType: "video",
      targetId: "vid_001",
      reason: "Spam or misleading",
      details: "Test report",
      status: "submitted",
      createdAt: created,
    })
  );
  await assertFails(alice.collection("reports").where("reporterId", "==", BOB_UID).get());
});

test("Private 1-to-1 Chat isolation (even admins denied), Live sessions, Verification, Support & Admin RBAC", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext("charlie_intruder").firestore();
  const admin = testEnv.authenticatedContext("admin_1", { admin: true }).firestore();
  const created = pastDate(8000);

  // Alice and Bob create a private conversation
  const convId = `${ALICE_UID}__${BOB_UID}`;
  await assertSucceeds(
    alice.collection("conversations").doc(convId).set({
      participants: [ALICE_UID, BOB_UID],
      participantNames: { [ALICE_UID]: "aarav_loops", [BOB_UID]: "bob_viewer" },
      lastMessage: "",
      lastSenderId: ALICE_UID,
      unreadCounts: { [ALICE_UID]: 0, [BOB_UID]: 0 },
      typingUsers: { [ALICE_UID]: false, [BOB_UID]: false },
      status: "active",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    alice.collection("conversations").doc(convId).collection("messages").doc("m_1").set({
      conversationId: convId,
      senderId: ALICE_UID,
      senderUsername: "aarav_loops",
      text: "Namaste Bob!",
      mediaType: "text",
      readBy: [ALICE_UID],
      createdAt: pastDate(2000),
    })
  );

  // Non-participant Charlie AND Admin are both denied from reading private DMs
  await assertFails(charlie.collection("conversations").doc(convId).get());
  await assertFails(charlie.collection("conversations").doc(convId).collection("messages").doc("m_1").get());
  await assertFails(admin.collection("conversations").doc(convId).get());
  await assertFails(admin.collection("conversations").doc(convId).collection("messages").doc("m_1").get());

  // Bob (participant) reads message cleanly
  await assertSucceeds(
    bob.collection("conversations").doc(convId).collection("messages").where("conversationId", "==", convId).get()
  );

  // Live session room & live chat
  await assertSucceeds(
    alice.collection("liveSessions").doc("live_1").set({
      hostId: ALICE_UID,
      hostUsername: "aarav_loops",
      hostDisplayName: "Aarav Sharma",
      title: "Live Q&A Bharat",
      category: "Entertainment",
      status: "scheduled",
      providerName: "Agora / LiveKit / Mux Interface",
      streamChannelId: "loop_live_1",
      viewerCount: 0,
      reactionCount: 0,
      matureContentWarning: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    bob.collection("liveSessions").doc("live_1").collection("messages").doc("lm_1").set({
      sessionId: "live_1",
      senderId: BOB_UID,
      senderUsername: "bob_viewer",
      text: "Hello!",
      createdAt: pastDate(1000),
    })
  );

  // Creator verification cannot self-approve
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("creatorVerifications").doc("ver_bad").set({
      userId: ALICE_UID,
      legalName: "Aarav Sharma",
      handle: "aarav_loops",
      category: "Entertainment",
      idDocumentRef: "PAN_MASKED_1234",
      portfolioLink: "https://loopindia.example",
      status: "approved",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("creatorVerifications").doc("ver_ok").set({
      userId: ALICE_UID,
      legalName: "Aarav Sharma",
      handle: "aarav_loops",
      category: "Entertainment",
      idDocumentRef: "PAN_MASKED_1234",
      portfolioLink: "https://loopindia.example",
      status: "pending_review",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Support ticket open status & Admin-only collections
  await assertSucceeds(
    bob.collection("supportTickets").doc("t_1").set({
      userId: BOB_UID,
      username: "bob_viewer",
      category: "Rewards & Wallet",
      subject: "Check-in question",
      description: "How long do points take to credit?",
      status: "open",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(alice.collection("supportTickets").where("userId", "==", BOB_UID).get());
  await assertFails(bob.collection("adminActivityLogs").get());
  await assertSucceeds(admin.collection("adminActivityLogs").get());
  await assertSucceeds(
    admin.collection("platformSettings").doc("public").set({
      minMonetizationFollowers: 10000,
      monetizationFeeInr: 500,
      platformSharePercent: 55,
      creatorSharePercent: 45,
    })
  );
});

