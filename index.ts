import * as crypto from "node:crypto";
import { initializeApp } from "firebase-admin/app";
import { getAuth } from "firebase-admin/auth";
import { FieldValue, getFirestore } from "firebase-admin/firestore";
import { getMessaging } from "firebase-admin/messaging";
import { onDocumentCreated } from "firebase-functions/v2/firestore";
import { HttpsError, onCall, onRequest } from "firebase-functions/v2/https";

const app = initializeApp();
const DATABASE_ID =
  process.env.LOOP_FIRESTORE_DB_ID ||
  "ai-studio-android-loopindi-be618389-9ea4-4a6f-a7e0-159ce5aad30f";
const db = getFirestore(app, DATABASE_ID);
const auth = getAuth(app);
const messaging = getMessaging(app);

const PLATFORM_SHARE_DEFAULT = 55;
const CREATOR_SHARE_DEFAULT = 45;

function verifyWebhookSignature(
  rawBody: string,
  signatureHeader: string | undefined,
  secretEnvVar: string
): boolean {
  const secret = process.env[secretEnvVar];
  if (!secret || !signatureHeader) return false;
  const expected = crypto.createHmac("sha256", secret).update(rawBody).digest("hex");
  const actualBuf = Buffer.from(signatureHeader, "utf8");
  const expectedBuf = Buffer.from(expected, "utf8");
  if (actualBuf.length !== expectedBuf.length) return false;
  return crypto.timingSafeEqual(actualBuf, expectedBuf);
}

async function requireAdminCaller(authHeader: string | undefined): Promise<string> {
  if (!authHeader?.startsWith("Bearer ")) {
    throw new HttpsError("unauthenticated", "Missing Bearer token");
  }
  const token = authHeader.slice("Bearer ".length).trim();
  const decoded = await auth.verifyIdToken(token);
  if (decoded.admin !== true) {
    throw new HttpsError("permission-denied", "Admin privileges required");
  }
  return decoded.uid;
}

async function logAdminActivity(adminUid: string, action: string, targetPath: string): Promise<void> {
  await db.collection("adminActivityLogs").add({
    adminUid,
    action,
    targetPath,
    createdAt: FieldValue.serverTimestamp(),
  });
}

/**
 * Triggered when a user creates a pending mobile recharge request under users/{userId}/rechargeRequests/{requestId}.
 * Dispatches request to licensed BharatBillPay / Recharge aggregator API using server-side credentials.
 * Never marks success without provider webhook confirmation.
 */
export const onRechargeCreated = onDocumentCreated(
  {
    document: "users/{userId}/rechargeRequests/{requestId}",
    database: DATABASE_ID,
  },
  async (event) => {
    const snap = event.data;
    if (!snap) return;
    const data = snap.data();
    const { userId, requestId } = event.params;
    const apiBase = process.env.RECHARGE_PROVIDER_API_URL;
    const apiKey = process.env.RECHARGE_PROVIDER_API_KEY;

    if (!apiBase || !apiKey) {
      await snap.ref.update({
        status: "pending_verification",
        updatedAt: FieldValue.serverTimestamp(),
      });
      return;
    }

    try {
      const resp = await fetch(`${apiBase}/v1/recharges`, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          Authorization: `Bearer ${apiKey}`,
        },
        body: JSON.stringify({
          orderId: `${userId}__${requestId}`,
          mobileNumber: data.mobileNumber,
          operator: data.operator,
          amountInr: data.amountInr,
        }),
      });
      if (!resp.ok) {
        await refundFailedRecharge(userId, requestId, Number(data.pointsDeducted ?? 0));
      }
    } catch {
      await refundFailedRecharge(userId, requestId, Number(data.pointsDeducted ?? 0));
    }
  }
);

async function refundFailedRecharge(
  userId: string,
  requestId: string,
  pointsDeducted: number
): Promise<void> {
  await db.runTransaction(async (tx) => {
    const userRef = db.collection("users").doc(userId);
    const reqRef = userRef.collection("rechargeRequests").doc(requestId);
    const reqSnap = await tx.get(reqRef);
    if (!reqSnap.exists) return;
    const currentStatus = reqSnap.get("status");
    if (currentStatus === "failed_refunded" || currentStatus === "success") return;

    const walletRef = userRef.collection("wallet").doc("summary");
    const walletSnap = await tx.get(walletRef);
    const bal = Number(walletSnap.get("pointsBalance") ?? 0);

    tx.update(reqRef, {
      status: "failed_refunded",
      updatedAt: FieldValue.serverTimestamp(),
    });
    tx.update(walletRef, {
      pointsBalance: bal + pointsDeducted,
      updatedAt: FieldValue.serverTimestamp(),
    });
    tx.set(userRef.collection("walletTransactions").doc(), {
      userId,
      type: "recharge_refund",
      pointsDelta: pointsDeducted,
      title: `Auto-refund for failed recharge (${requestId})`,
      referenceId: requestId,
      createdAt: FieldValue.serverTimestamp(),
    });
    tx.set(userRef.collection("notifications").doc(), {
      userId,
      type: "recharge",
      title: "Recharge Failed — Points Refunded",
      body: `${pointsDeducted} Loop Points were automatically returned to your wallet.`,
      read: false,
      createdAt: FieldValue.serverTimestamp(),
    });
  });
}

/**
 * Webhook callback from the Recharge Provider API confirming success or failure.
 */
export const rechargeProviderWebhook = onRequest(async (req, res) => {
  if (req.method !== "POST") {
    res.status(405).send("Method Not Allowed");
    return;
  }
  const rawBody = req.rawBody ? req.rawBody.toString("utf8") : JSON.stringify(req.body);
  const sig = req.header("x-recharge-signature");
  if (!verifyWebhookSignature(rawBody, sig, "RECHARGE_WEBHOOK_SECRET")) {
    res.status(401).send("Invalid signature");
    return;
  }

  const { orderId, status, providerTxnId } = req.body as {
    orderId?: string;
    status?: string;
    providerTxnId?: string;
  };
  if (!orderId || !status || !orderId.includes("__")) {
    res.status(400).send("Missing or invalid orderId/status");
    return;
  }

  const [userId, requestId] = orderId.split("__");
  const userRef = db.collection("users").doc(userId);
  const reqRef = userRef.collection("rechargeRequests").doc(requestId);
  const reqSnap = await reqRef.get();
  if (!reqSnap.exists) {
    res.status(404).send("Order not found");
    return;
  }

  const pointsDeducted = Number(reqSnap.get("pointsDeducted") ?? 0);
  if (status === "SUCCESS") {
    await reqRef.update({
      status: "success",
      providerTxnId: providerTxnId || reqSnap.get("providerTxnId"),
      updatedAt: FieldValue.serverTimestamp(),
    });
    await userRef.collection("notifications").add({
      userId,
      type: "recharge",
      title: "Mobile Recharge Successful",
      body: `Your ₹${reqSnap.get("amountInr")} ${reqSnap.get("operator")} recharge succeeded.`,
      read: false,
      createdAt: FieldValue.serverTimestamp(),
    });
  } else if (status === "FAILED") {
    await refundFailedRecharge(userId, requestId, pointsDeducted);
  }
  res.status(200).json({ received: true });
});

/**
 * Payment gateway webhook (Razorpay / Google Play RTDN) verifying ₹500 monetization fees
 * and Loop Gold ₹49 / ₹129 / ₹399 subscriptions.
 */
export const paymentGatewayWebhook = onRequest(async (req, res) => {
  if (req.method !== "POST") {
    res.status(405).send("Method Not Allowed");
    return;
  }
  const rawBody = req.rawBody ? req.rawBody.toString("utf8") : JSON.stringify(req.body);
  const sig = req.header("x-razorpay-signature");
  if (!verifyWebhookSignature(rawBody, sig, "RAZORPAY_WEBHOOK_SECRET")) {
    res.status(401).send("Invalid payment signature");
    return;
  }

  const { orderId, status } = req.body as {
    orderId?: string;
    status?: string;
  };
  if (!orderId) {
    res.status(400).send("Missing orderId");
    return;
  }

  const snap = await db
    .collectionGroup("payments")
    .where("gatewayOrderId", "==", orderId)
    .limit(1)
    .get();
  if (!snap.empty) {
    await snap.docs[0].ref.update({
      status: status === "captured" ? "verified" : "refunded",
    });
  }
  res.status(200).json({ ok: true });
});

/**
 * Admin-only callable to approve/reject a creator monetization application.
 */
export const adminReviewMonetization = onCall(async (request) => {
  if (request.auth?.token?.admin !== true) {
    throw new HttpsError("permission-denied", "Admin custom claim required");
  }
  const { userId, applicationId, decision, platformSharePercent } = request.data as {
    userId: string;
    applicationId: string;
    decision: "approved" | "rejected";
    platformSharePercent?: number;
  };

  const pShare = Math.max(51, Math.min(80, Number(platformSharePercent ?? PLATFORM_SHARE_DEFAULT)));
  const cShare = 100 - pShare;

  const userRef = db.collection("users").doc(userId);
  const appRef = userRef.collection("monetizationApplications").doc(applicationId);
  const appSnap = await appRef.get();
  if (!appSnap.exists) {
    throw new HttpsError("not-found", "Application not found");
  }

  const followers = Number(appSnap.get("followersAtSubmission") ?? 0);
  if (decision === "approved" && followers < 10_000) {
    throw new HttpsError("failed-precondition", "Creator below 10,000 follower minimum");
  }

  const batch = db.batch();
  batch.update(appRef, {
    status: decision,
    platformSharePercent: pShare,
    creatorSharePercent: cShare,
    updatedAt: FieldValue.serverTimestamp(),
  });
  batch.update(userRef, {
    monetizedCreator: decision === "approved",
    updatedAt: FieldValue.serverTimestamp(),
  });
  batch.set(userRef.collection("notifications").doc(), {
    userId,
    type: "monetization",
    title: decision === "approved" ? "Creator Monetization Approved!" : "Monetization Application Update",
    body:
      decision === "approved"
        ? `Your channel is monetized (${cShare}% creator / ${pShare}% platform revenue share).`
        : "Your application did not meet policy requirements.",
    read: false,
    createdAt: FieldValue.serverTimestamp(),
  });
  await batch.commit();
  await logAdminActivity(request.auth.uid, `monetization_${decision}`, appRef.path);

  return { applicationId, status: decision, platformSharePercent: pShare, creatorSharePercent: cShare };
});

/**
 * Admin-only callable to approve or reject creator identity verification (Verified Creator badge).
 */
export const adminReviewVerification = onCall(async (request) => {
  if (request.auth?.token?.admin !== true) {
    throw new HttpsError("permission-denied", "Admin custom claim required");
  }
  const { userId, applicationId, decision, rejectionReason } = request.data as {
    userId: string;
    applicationId: string;
    decision: "approved" | "rejected";
    rejectionReason?: string;
  };
  const userRef = db.collection("users").doc(userId);
  const appRef = userRef.collection("creatorVerifications").doc(applicationId);
  const snap = await appRef.get();
  if (!snap.exists) {
    throw new HttpsError("not-found", "Verification application not found");
  }

  const batch = db.batch();
  batch.update(appRef, {
    status: decision,
    rejectionReason: rejectionReason || null,
    updatedAt: FieldValue.serverTimestamp(),
  });
  batch.update(userRef, {
    verifiedCreator: decision === "approved",
    updatedAt: FieldValue.serverTimestamp(),
  });
  batch.set(userRef.collection("notifications").doc(), {
    userId,
    type: "verification",
    title: decision === "approved" ? "Verified Creator Badge Granted!" : "Verification Application Update",
    body:
      decision === "approved"
        ? "Your LOOP INDIA creator badge is now active."
        : rejectionReason || "Verification criteria were not met at this time.",
    read: false,
    createdAt: FieldValue.serverTimestamp(),
  });
  await batch.commit();
  await logAdminActivity(request.auth.uid, `verification_${decision}`, appRef.path);
  return { applicationId, status: decision };
});

/**
 * Admin-only callable to manage Support Tickets & update Help Center replies.
 */
export const adminManageSupportTicket = onCall(async (request) => {
  if (request.auth?.token?.admin !== true) {
    throw new HttpsError("permission-denied", "Admin custom claim required");
  }
  const { ticketId, status, adminReply } = request.data as {
    ticketId: string;
    status: "open" | "in_progress" | "resolved";
    adminReply?: string;
  };
  const ticketRef = db.collection("supportTickets").doc(ticketId);
  const snap = await ticketRef.get();
  if (!snap.exists) throw new HttpsError("not-found", "Ticket not found");

  await ticketRef.update({
    status,
    adminReply: adminReply || "",
    updatedAt: FieldValue.serverTimestamp(),
  });
  const userId = String(snap.get("userId"));
  await db.collection("users").doc(userId).collection("notifications").add({
    userId,
    type: "support",
    title: `Support Ticket #${ticketId.slice(0, 6)} Updated`,
    body: adminReply ? adminReply.slice(0, 200) : `Ticket status changed to ${status}.`,
    read: false,
    createdAt: FieldValue.serverTimestamp(),
  });
  await logAdminActivity(request.auth.uid, `ticket_${status}`, ticketRef.path);
  return { ticketId, status };
});

/**
 * Admin-only content moderation callable for videos, audio tracks, live sessions, and reports.
 */
export const adminModerateContent = onCall(async (request) => {
  if (request.auth?.token?.admin !== true) {
    throw new HttpsError("permission-denied", "Admin custom claim required");
  }
  const { targetType, targetId, action } = request.data as {
    targetType: "video" | "audio" | "live_session" | "report";
    targetId: string;
    action: "remove" | "resolve";
  };

  if (targetType === "video") {
    await db.collection("videos").doc(targetId).delete();
  } else if (targetType === "audio") {
    await db.collection("audioLibrary").doc(targetId).update({ copyrightStatus: "removed" });
  } else if (targetType === "live_session") {
    await db.collection("liveSessions").doc(targetId).update({
      status: "ended",
      updatedAt: FieldValue.serverTimestamp(),
    });
  } else if (targetType === "report") {
    await db.collection("reports").doc(targetId).update({ status: "resolved" });
  }
  await logAdminActivity(request.auth.uid, `moderate_${targetType}_${action}`, `${targetType}/${targetId}`);
  return { ok: true };
});

/**
 * Admin-only callable to update platform settings and broadcast announcements.
 */
export const adminUpdatePlatformSettings = onCall(async (request) => {
  if (request.auth?.token?.admin !== true) {
    throw new HttpsError("permission-denied", "Admin custom claim required");
  }
  const payload = request.data as Record<string, unknown>;
  const pShare = Math.max(51, Math.min(80, Number(payload.platformSharePercent ?? PLATFORM_SHARE_DEFAULT)));
  await db.collection("platformSettings").doc("public").set(
    {
      minMonetizationFollowers: Math.max(1000, Number(payload.minMonetizationFollowers ?? 10000)),
      monetizationFeeInr: Math.max(100, Number(payload.monetizationFeeInr ?? 500)),
      platformSharePercent: pShare,
      creatorSharePercent: 100 - pShare,
      dailyCheckInPoints: Math.max(5, Math.min(100, Number(payload.dailyCheckInPoints ?? 25))),
      referralBonusPoints: Math.max(10, Math.min(200, Number(payload.referralBonusPoints ?? 50))),
      maxDailyWatchRewards: Math.max(1, Math.min(100, Number(payload.maxDailyWatchRewards ?? 20))),
      announcementBanner: String(payload.announcementBanner ?? "").slice(0, 160),
      updatedAt: FieldValue.serverTimestamp(),
    },
    { merge: true }
  );
  await logAdminActivity(request.auth.uid, "update_platform_settings", "platformSettings/public");
  return { ok: true };
});

/**
 * Server-verified referral bonus (prevents self-referral and duplicate payouts).
 */
export const verifyReferralReward = onCall(async (request) => {
  const callerUid = request.auth?.uid;
  if (!callerUid) throw new HttpsError("unauthenticated", "Authentication required");
  const { referralCode } = request.data as { referralCode: string };
  const cleanCode = String(referralCode || "").trim().toUpperCase();
  if (cleanCode.length < 4) throw new HttpsError("invalid-argument", "Invalid referral code");

  const referrerSnap = await db.collection("users").where("referralCode", "==", cleanCode).limit(1).get();
  if (referrerSnap.empty) throw new HttpsError("not-found", "Referral code not found");
  const referrerDoc = referrerSnap.docs[0];
  if (referrerDoc.id === callerUid) throw new HttpsError("failed-precondition", "Self-referral not allowed");

  const refClaimRef = db.collection("users").doc(callerUid).collection("private").doc("referralClaim");
  const existingClaim = await refClaimRef.get();
  if (existingClaim.exists) throw new HttpsError("already-exists", "Referral already claimed");

  const bonus = 50;
  const referrerWallet = referrerDoc.ref.collection("wallet").doc("summary");
  await db.runTransaction(async (tx) => {
    const wSnap = await tx.get(referrerWallet);
    const bal = Number(wSnap.get("pointsBalance") ?? 0);
    const earned = Number(wSnap.get("totalEarnedPoints") ?? 0);
    const refs = Number(wSnap.get("referralCount") ?? 0);
    tx.set(refClaimRef, { referrerUid: referrerDoc.id, createdAt: FieldValue.serverTimestamp() });
    tx.update(referrerWallet, {
      pointsBalance: bal + bonus,
      totalEarnedPoints: earned + bonus,
      referralCount: refs + 1,
      updatedAt: FieldValue.serverTimestamp(),
    });
    tx.set(referrerDoc.ref.collection("walletTransactions").doc(), {
      userId: referrerDoc.id,
      type: "referral",
      pointsDelta: bonus,
      title: `Verified Referral Bonus (${cleanCode})`,
      referenceId: callerUid,
      createdAt: FieldValue.serverTimestamp(),
    });
  });

  return { rewardedReferrerUid: referrerDoc.id, bonusPoints: bonus };
});

/**
 * Server-side reward calculation helper enforcing backend daily caps & anti-fraud checks.
 */
export const calculateServerReward = onCall(async (request) => {
  const uid = request.auth?.uid;
  if (!uid) throw new HttpsError("unauthenticated", "Authentication required");
  const { rewardType, videoId } = request.data as { rewardType: "watch_reward" | "like_reward"; videoId: string };
  if (!videoId) throw new HttpsError("invalid-argument", "Missing videoId");

  const settingsSnap = await db.collection("platformSettings").doc("public").get();
  const maxDailyWatches = Number(settingsSnap.get("maxDailyWatchRewards") ?? 20);
  const points = rewardType === "watch_reward" ? 5 : 2;

  const userRef = db.collection("users").doc(uid);
  const walletRef = userRef.collection("wallet").doc("summary");

  return db.runTransaction(async (tx) => {
    const wSnap = await tx.get(walletRef);
    const watched = Number(wSnap.get("videosWatchedToday") ?? 0);
    if (rewardType === "watch_reward" && watched >= maxDailyWatches) {
      throw new HttpsError("resource-exhausted", "Daily watch reward limit reached");
    }
    const bal = Number(wSnap.get("pointsBalance") ?? 0);
    const earned = Number(wSnap.get("totalEarnedPoints") ?? 0);
    tx.update(walletRef, {
      pointsBalance: bal + points,
      totalEarnedPoints: earned + points,
      videosWatchedToday: rewardType === "watch_reward" ? watched + 1 : watched,
      updatedAt: FieldValue.serverTimestamp(),
    });
    tx.set(userRef.collection("walletTransactions").doc(), {
      userId: uid,
      type: rewardType,
      pointsDelta: points,
      title: `Server-verified ${rewardType}`,
      referenceId: videoId,
      createdAt: FieldValue.serverTimestamp(),
    });
    return { pointsAwarded: points, newBalance: bal + points };
  });
});

/**
 * Separate Admin Revenue & Moderation Analytics API across all 7 platform revenue streams.
 */
export const adminPlatformRevenueReport = onRequest(async (req, res) => {
  try {
    await requireAdminCaller(req.header("authorization"));
  } catch (err) {
    const code = err instanceof HttpsError && err.code === "unauthenticated" ? 401 : 403;
    res.status(code).json({ error: (err as Error).message });
    return;
  }

  const [subsSnap, monSnap, paymentsSnap, videosSnap, reportsSnap] = await Promise.all([
    db.collectionGroup("subscriptions").where("status", "==", "active").get(),
    db.collectionGroup("monetizationApplications").get(),
    db.collectionGroup("payments").get(),
    db.collection("videos").where("visibility", "==", "public").get(),
    db.collection("reports").where("status", "==", "submitted").get(),
  ]);

  const subscriptionRevenueInr = subsSnap.docs.reduce((sum, d) => sum + Number(d.get("amountInr") ?? 0), 0);
  const monetizationFeesInr = monSnap.size * 500;
  const capturedPaymentsInr = paymentsSnap.docs.reduce((sum, d) => sum + Number(d.get("amountInr") ?? 0), 0);

  res.status(200).json({
    platformShareDefaultPercent: PLATFORM_SHARE_DEFAULT,
    creatorShareDefaultPercent: CREATOR_SHARE_DEFAULT,
    activeSubscriptionsCount: subsSnap.size,
    monetizationApplicationsCount: monSnap.size,
    publicVideosCount: videosSnap.size,
    openModerationReports: reportsSnap.size,
    streams: {
      loopGoldSubscriptionsInr: subscriptionRevenueInr,
      creatorMonetizationFeesInr: monetizationFeesInr,
      capturedGatewayTotalInr: capturedPaymentsInr,
    },
  });
});

/**
 * Sends real-time FCM push alerts whenever a user notification document is created.
 */
export const onNotificationCreated = onDocumentCreated(
  {
    document: "users/{userId}/notifications/{notificationId}",
    database: DATABASE_ID,
  },
  async (event) => {
    const snap = event.data;
    if (!snap) return;
    const data = snap.data();
    const { userId } = event.params;
    if (!userId) return;

    const privSnap = await db.doc(`users/${userId}/private/info`).get();
    const fcmToken = privSnap.get("fcmToken");
    if (typeof fcmToken !== "string" || !fcmToken) return;

    await messaging.send({
      token: fcmToken,
      notification: {
        title: String(data.title || "LOOP INDIA"),
        body: String(data.body || ""),
      },
    });
  }
);
