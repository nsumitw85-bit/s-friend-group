const { onDocumentCreated, onDocumentUpdated } = require("firebase-functions/v2/firestore");
const { onSchedule } = require("firebase-functions/v2/scheduler");
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const admin = require("firebase-admin");

admin.initializeApp();

const DATABASE_ID = "ai-studio-android-sfriendg-5dab2bb4-9dfd-494e-ad1c-01b8a2e8422f";
const db = admin.firestore();
db.settings({ databaseId: DATABASE_ID });

const PLAN_DURATION_DAYS = 30;
const DAY_MS = 24 * 60 * 60 * 1000;
const ADMIN_EMAIL = "nsumitw85@gmail.com";
const EXPECTED_PREMIUM_PURPOSE = "PREMIUM_SUBSCRIPTION";
const PREMIUM_PLAN_NAME = "S Friend Group Premium";

function isCallerAdmin(auth) {
  if (!auth || !auth.token) return false;
  const email = (auth.token.email || "").toLowerCase();
  return auth.token.email_verified === true && email === ADMIN_EMAIL;
}

/**
 * Sends a privacy-safe FCM push notification if the user has an FCM token
 * and has notifications + premiumAlerts enabled.
 */
async function sendPremiumPushIfEnabled(uid, title, body, dataPayload = {}) {
  try {
    const [privateSnap, notifPrefsSnap] = await Promise.all([
      db.collection("private_user_data").doc(uid).get(),
      db.collection("notification_preferences").doc(uid).get(),
    ]);
    const privateData = privateSnap.exists ? privateSnap.data() : {};
    const notifPrefs = notifPrefsSnap.exists ? notifPrefsSnap.data() : {};

    const notificationsEnabled = privateData?.notificationsEnabled !== false;
    const premiumAlertsEnabled = notifPrefs?.premiumAlerts !== false;
    const hidePreviews = privateData?.hideNotificationPreviews === true;
    const fcmToken = privateData?.fcmToken;

    if (!notificationsEnabled || !premiumAlertsEnabled || !fcmToken) {
      return;
    }

    const safeBody = hidePreviews
      ? "You have a Premium membership notification in S Friend Group."
      : body;

    await admin.messaging().send({
      token: fcmToken,
      data: {
        title: String(title),
        body: String(safeBody),
        category: "PREMIUM",
        hidePreview: hidePreviews ? "true" : "false",
        ...Object.fromEntries(
          Object.entries(dataPayload).map(([k, v]) => [k, String(v)])
        ),
      },
      android: {
        priority: "high",
      },
    });
  } catch (err) {
    console.warn(`FCM push skipped for ${uid}:`, err?.message || err);
  }
}

/**
 * Triggered when a user submits a new Premium PhonePe payment request.
 * Logs creation to payment_audit_logs and sends FCM push if enabled.
 */
exports.onPremiumPaymentRequestCreated = onDocumentCreated(
  {
    document: "premium_payment_requests/{requestId}",
    database: DATABASE_ID,
    region: "asia-south1",
  },
  async (event) => {
    const req = event.data?.data();
    if (!req) return;

    const uid = req.userId;
    const reqId = req.requestId || event.params.requestId;
    const now = admin.firestore.Timestamp.now();

    await db.collection("payment_audit_logs").doc(`cf_sub_${reqId}`).set({
      logId: `cf_sub_${reqId}`,
      requestId: reqId,
      userId: uid,
      actorUid: uid,
      actorRole: "SYSTEM_CF",
      eventType: "PAYMENT_SUBMITTED_CONFIRMED",
      paymentPurpose: req.paymentPurpose || EXPECTED_PREMIUM_PURPOSE,
      utrNumber: req.utrNumber || "",
      amountInr: Number(req.amountInr) || 199,
      previousStatus: "NOT_SUBMITTED",
      newStatus: req.status || "SUBMITTED",
      summary: `Payment request ${reqId} recorded (UTR ${req.utrNumber || ""})`,
      createdAt: now,
    });

    await sendPremiumPushIfEnabled(
      uid,
      "Payment Submitted",
      `UTR ${req.utrNumber || ""} (₹${Number(req.amountInr) || 199}) submitted for Admin verification.`,
      { requestId: reqId, status: req.status || "SUBMITTED" }
    );
  }
);

/**
 * Triggered when an Admin or User updates a PhonePe QR payment request.
 * Authoritatively synchronizes entitlements, subscriptions, audit logs, history, and FCM pushes.
 */
exports.onPremiumPaymentRequestUpdated = onDocumentUpdated(
  {
    document: "premium_payment_requests/{requestId}",
    database: DATABASE_ID,
    region: "asia-south1",
  },
  async (event) => {
    const before = event.data?.before?.data();
    const after = event.data?.after?.data();
    if (!before || !after || before.status === after.status) return;

    const uid = after.userId;
    const reqId = after.requestId || event.params.requestId;
    const now = admin.firestore.Timestamp.now();
    const purpose = after.paymentPurpose || EXPECTED_PREMIUM_PURPOSE;

    if (purpose !== EXPECTED_PREMIUM_PURPOSE) {
      console.error(`Rejected cross-purpose payment update on ${reqId}: ${purpose}`);
      return;
    }

    if (after.status === "APPROVED") {
      // Prevent duplicate activation for the same request
      const existingSubQuery = await db
        .collection("premium_subscriptions")
        .where("paymentRequestId", "==", reqId)
        .limit(1)
        .get();
      if (!existingSubQuery.empty) {
        console.log(`Subscription already active/created for request ${reqId}; skipping duplicate activation.`);
        return;
      }

      const durationDays = Number(after.durationDays) || PLAN_DURATION_DAYS;
      const expiryMs = now.toMillis() + durationDays * DAY_MS;
      const expiryTs = admin.firestore.Timestamp.fromMillis(expiryMs);
      const subId = after.subscriptionId || `sub_${uid}_${now.toMillis()}`;

      const batch = db.batch();
      batch.set(db.collection("premium_entitlements").doc(uid), {
        userId: uid,
        isPremium: true,
        approved: true,
        active: true,
        suspended: false,
        planName: after.planName || PREMIUM_PLAN_NAME,
        amountInr: Number(after.amountInr) || 199,
        durationDays,
        startTimestamp: now,
        expiryTimestamp: expiryTs,
        subscriptionId: subId,
        lastPaymentRequestId: reqId,
        reminder3dSent: false,
        reminder1dSent: false,
        expiredNotified: false,
        updatedAt: now,
      });

      batch.set(db.collection("premium_subscriptions").doc(subId), {
        subscriptionId: subId,
        userId: uid,
        planName: after.planName || PREMIUM_PLAN_NAME,
        amountInr: Number(after.amountInr) || 199,
        durationDays,
        paymentRequestId: reqId,
        utrNumber: after.utrNumber || "",
        status: "ACTIVE",
        startTimestamp: now,
        expiryTimestamp: expiryTs,
        approvedByAdminUid: after.reviewedByAdminUid || "cloud_function",
        createdAt: now,
        updatedAt: now,
      });

      batch.update(db.collection("profiles").doc(uid), {
        premiumActive: true,
        premiumExpiryAt: expiryTs,
        updatedAt: now,
      });

      batch.set(
        db.collection("premium_payment_history").doc(reqId),
        {
          historyId: reqId,
          userId: uid,
          planName: after.planName || PREMIUM_PLAN_NAME,
          amountInr: Number(after.amountInr) || 199,
          utrNumber: after.utrNumber || "",
          status: "APPROVED",
          adminNotes: after.adminNotes || "Approved after payment verification",
          verifiedAt: after.verifiedAt || now,
          updatedAt: now,
        },
        { merge: true }
      );

      batch.set(db.collection("payment_audit_logs").doc(`cf_app_${reqId}_${now.toMillis()}`), {
        logId: `cf_app_${reqId}_${now.toMillis()}`,
        requestId: reqId,
        userId: uid,
        actorUid: after.reviewedByAdminUid || "cloud_function",
        actorRole: "ADMIN",
        eventType: "PAYMENT_APPROVED_PREMIUM_ACTIVATED",
        paymentPurpose: purpose,
        utrNumber: after.utrNumber || "",
        amountInr: Number(after.amountInr) || 199,
        previousStatus: before.status || "",
        newStatus: "APPROVED",
        summary: `Approved ${reqId} (${after.utrNumber || ""}); activated 30-day Premium subscription ${subId}`,
        createdAt: now,
      });

      batch.set(db.collection("admin_payment_actions").doc(`cf_act_${reqId}_${now.toMillis()}`), {
        actionId: `cf_act_${reqId}_${now.toMillis()}`,
        adminUid: after.reviewedByAdminUid || "cloud_function",
        requestId: reqId,
        targetUserId: uid,
        decision: "APPROVED",
        rejectionReason: "",
        notes: after.adminNotes || "Verified PhonePe transaction",
        createdAt: now,
      });

      await batch.commit();

      await sendPremiumPushIfEnabled(
        uid,
        "S Friend Group Premium Activated!",
        `Your ₹${Number(after.amountInr) || 199} / ${durationDays} Days Premium plan is now active.`,
        { requestId: reqId, status: "APPROVED", subscriptionId: subId }
      );
    } else if (after.status === "UNDER_REVIEW") {
      const batch = db.batch();
      batch.set(
        db.collection("premium_payment_history").doc(reqId),
        {
          historyId: reqId,
          userId: uid,
          status: "UNDER_REVIEW",
          adminNotes: after.adminNotes || "Payment under review by Admin",
          updatedAt: now,
        },
        { merge: true }
      );
      batch.set(db.collection("payment_audit_logs").doc(`cf_rev_${reqId}_${now.toMillis()}`), {
        logId: `cf_rev_${reqId}_${now.toMillis()}`,
        requestId: reqId,
        userId: uid,
        actorUid: after.reviewedByAdminUid || "cloud_function",
        actorRole: "ADMIN",
        eventType: "PAYMENT_UNDER_REVIEW",
        paymentPurpose: purpose,
        utrNumber: after.utrNumber || "",
        amountInr: Number(after.amountInr) || 199,
        previousStatus: before.status || "",
        newStatus: "UNDER_REVIEW",
        summary: `Marked ${reqId} Under Review`,
        createdAt: now,
      });
      await batch.commit();

      await sendPremiumPushIfEnabled(
        uid,
        "Payment Under Review",
        `Your PhonePe payment (UTR ${after.utrNumber || ""}) is currently under Admin review.`,
        { requestId: reqId, status: "UNDER_REVIEW" }
      );
    } else if (after.status === "REJECTED") {
      const reason = after.rejectionReason || after.adminNotes || "Payment could not be verified.";
      const batch = db.batch();
      batch.set(
        db.collection("premium_payment_history").doc(reqId),
        {
          historyId: reqId,
          userId: uid,
          status: "REJECTED",
          adminNotes: reason,
          verifiedAt: after.verifiedAt || now,
          updatedAt: now,
        },
        { merge: true }
      );
      batch.set(db.collection("payment_audit_logs").doc(`cf_rej_${reqId}_${now.toMillis()}`), {
        logId: `cf_rej_${reqId}_${now.toMillis()}`,
        requestId: reqId,
        userId: uid,
        actorUid: after.reviewedByAdminUid || "cloud_function",
        actorRole: "ADMIN",
        eventType: "PAYMENT_REJECTED",
        paymentPurpose: purpose,
        utrNumber: after.utrNumber || "",
        amountInr: Number(after.amountInr) || 199,
        previousStatus: before.status || "",
        newStatus: "REJECTED",
        summary: `Rejected ${reqId}: ${reason}`.slice(0, 280),
        createdAt: now,
      });
      await batch.commit();

      await sendPremiumPushIfEnabled(
        uid,
        "Payment Request Rejected",
        reason,
        { requestId: reqId, status: "REJECTED" }
      );
    } else if (after.status === "CANCELLED") {
      await db.collection("payment_audit_logs").doc(`cf_can_${reqId}_${now.toMillis()}`).set({
        logId: `cf_can_${reqId}_${now.toMillis()}`,
        requestId: reqId,
        userId: uid,
        actorUid: after.cancelledByUid || uid,
        actorRole: "USER",
        eventType: "PAYMENT_CANCELLED",
        paymentPurpose: purpose,
        utrNumber: after.utrNumber || "",
        amountInr: Number(after.amountInr) || 199,
        previousStatus: before.status || "",
        newStatus: "CANCELLED",
        summary: `Payment request ${reqId} cancelled`,
        createdAt: now,
      });
    }
  }
);

/**
 * Trusted server-side Admin Callable for transactional payment verification.
 * Validates Admin RBAC, single-approval guarantee, rejection reason, and purpose isolation.
 */
exports.adminVerifyPremiumPayment = onCall(
  { region: "asia-south1" },
  async (request) => {
    if (!isCallerAdmin(request.auth)) {
      throw new HttpsError("permission-denied", "Authorized Admin verification required.");
    }
    const { requestId, decision, rejectionReason = "", notes = "" } = request.data || {};
    if (!requestId || !["UNDER_REVIEW", "APPROVED", "REJECTED"].includes(decision)) {
      throw new HttpsError("invalid-argument", "Invalid requestId or decision.");
    }
    const cleanReason = String(rejectionReason).trim().slice(0, 300);
    const cleanNotes = String(notes).trim().slice(0, 300);
    if (decision === "REJECTED" && !cleanReason && !cleanNotes) {
      throw new HttpsError("invalid-argument", "A rejection reason is required.");
    }

    const reqRef = db.collection("premium_payment_requests").doc(String(requestId));
    const now = admin.firestore.Timestamp.now();

    const outcome = await db.runTransaction(async (tx) => {
      const snap = await tx.get(reqRef);
      if (!snap.exists) {
        throw new HttpsError("not-found", "Payment request not found.");
      }
      const data = snap.data();
      if ((data.paymentPurpose || EXPECTED_PREMIUM_PURPOSE) !== EXPECTED_PREMIUM_PURPOSE) {
        throw new HttpsError("failed-precondition", "Payment purpose mismatch.");
      }
      if (data.status === "APPROVED") {
        throw new HttpsError("already-exists", "This payment has already been approved.");
      }
      if (data.status === "CANCELLED") {
        throw new HttpsError("failed-precondition", "Cannot verify a cancelled request.");
      }

      const updatePayload = {
        status: decision,
        adminNotes: decision === "REJECTED" ? (cleanReason || cleanNotes) : cleanNotes,
        reviewedByAdminUid: request.auth.uid,
        updatedAt: now,
      };
      if (decision === "REJECTED") {
        updatePayload.rejectionReason = cleanReason || cleanNotes;
        updatePayload.verifiedAt = now;
      } else if (decision === "APPROVED") {
        updatePayload.verifiedAt = now;
        updatePayload.subscriptionId = `sub_${data.userId.slice(0, 12)}_${now.toMillis()}`;
      }
      tx.update(reqRef, updatePayload);
      return { requestId, status: decision, userId: data.userId };
    });

    return { ok: true, ...outcome };
  }
);

/**
 * Scheduled job to dispatch 3-day / 1-day renewal reminders
 * and automatically downgrade expired Premium memberships while preserving user profile & chats.
 */
exports.checkPremiumExpiries = onSchedule(
  {
    schedule: "every 6 hours",
    region: "asia-south1",
  },
  async () => {
    const now = admin.firestore.Timestamp.now();
    const nowMs = now.toMillis();

    const snap = await db
      .collection("premium_entitlements")
      .where("isPremium", "==", true)
      .get();

    for (const docSnap of snap.docs) {
      const data = docSnap.data();
      const uid = data.userId || docSnap.id;
      const expiryTs = data.expiryTimestamp;
      if (!expiryTs || typeof expiryTs.toMillis !== "function") continue;

      const remainingMs = expiryTs.toMillis() - nowMs;
      const batch = db.batch();
      let pushPayload = null;

      if (remainingMs <= 0 && !data.expiredNotified) {
        batch.update(docSnap.ref, {
          isPremium: false,
          active: false,
          expiredNotified: true,
          updatedAt: now,
        });
        batch.update(db.collection("profiles").doc(uid), {
          premiumActive: false,
          profileThemeId: "CLASSIC",
          updatedAt: now,
        });
        if (data.subscriptionId) {
          batch.set(
            db.collection("premium_subscriptions").doc(data.subscriptionId),
            { status: "EXPIRED", updatedAt: now },
            { merge: true }
          );
        }
        const title = "Premium Membership Expired";
        const body =
          "Your 30-day S Friend Group Premium plan has expired. Your account, chats, friends, and history are safe. Renew anytime for ₹199 / 30 Days.";
        batch.set(db.collection("users").doc(uid).collection("notifications").doc(), {
          userId: uid,
          title,
          body,
          category: "PREMIUM",
          read: false,
          createdAt: now,
          updatedAt: now,
        });
        batch.set(db.collection("payment_audit_logs").doc(`cf_exp_${uid}_${nowMs}`), {
          logId: `cf_exp_${uid}_${nowMs}`,
          requestId: data.lastPaymentRequestId || "",
          userId: uid,
          actorUid: "SYSTEM_SCHEDULER",
          actorRole: "SYSTEM",
          eventType: "PREMIUM_EXPIRED_DOWNGRADE",
          paymentPurpose: EXPECTED_PREMIUM_PURPOSE,
          utrNumber: "",
          amountInr: Number(data.amountInr) || 199,
          previousStatus: "ACTIVE",
          newStatus: "EXPIRED",
          summary: `Auto-downgraded expired Premium subscription ${data.subscriptionId || ""}`,
          createdAt: now,
        });
        pushPayload = { title, body, data: { status: "EXPIRED" } };
      } else if (remainingMs > 0 && remainingMs <= DAY_MS && !data.reminder1dSent) {
        batch.update(docSnap.ref, { reminder1dSent: true, updatedAt: now });
        const title = "Premium Expires in 1 Day";
        const body =
          "Only 1 day left on your S Friend Group Premium plan. Renew for ₹199 / 30 Days via PhonePe QR.";
        batch.set(db.collection("users").doc(uid).collection("notifications").doc(), {
          userId: uid,
          title,
          body,
          category: "PREMIUM",
          read: false,
          createdAt: now,
          updatedAt: now,
        });
        pushPayload = { title, body, data: { status: "EXPIRING_1D" } };
      } else if (remainingMs > DAY_MS && remainingMs <= 3 * DAY_MS && !data.reminder3dSent) {
        batch.update(docSnap.ref, { reminder3dSent: true, updatedAt: now });
        const title = "Premium Expiring in 3 Days";
        const body =
          "Your S Friend Group Premium membership expires within 3 days. Renew anytime for ₹199 / 30 Days.";
        batch.set(db.collection("users").doc(uid).collection("notifications").doc(), {
          userId: uid,
          title,
          body,
          category: "PREMIUM",
          read: false,
          createdAt: now,
          updatedAt: now,
        });
        pushPayload = { title, body, data: { status: "EXPIRING_3D" } };
      }

      if (pushPayload) {
        await batch.commit();
        await sendPremiumPushIfEnabled(uid, pushPayload.title, pushPayload.body, pushPayload.data);
      }
    }
  }
);

// =========================================================================
// PHASE 8 — ISOLATED MASSAGE SERVICES CLOUD FUNCTIONS
// =========================================================================

const EXPECTED_MASSAGE_PURPOSE = "MASSAGE_BOOKING";

async function sendMassagePushAndInbox(uid, title, body, dataPayload = {}, dedupeKey = "") {
  if (!uid) return;
  try {
    const now = admin.firestore.Timestamp.now();
    const [privateSnap, notifPrefsSnap] = await Promise.all([
      db.collection("private_user_data").doc(uid).get(),
      db.collection("notification_preferences").doc(uid).get(),
    ]);
    const privateData = privateSnap.exists ? privateSnap.data() : {};
    const notifPrefs = notifPrefsSnap.exists ? notifPrefsSnap.data() : {};

    const notificationsEnabled = privateData?.notificationsEnabled !== false;
    const massageAlertsEnabled = notifPrefs?.massageAlerts !== false;
    const hidePreviews = privateData?.hideNotificationPreviews === true;

    if (!notificationsEnabled || !massageAlertsEnabled) {
      return;
    }

    const notifCollection = db.collection("users").doc(uid).collection("notifications");
    const docRef = dedupeKey
      ? notifCollection.doc(`msg_${dedupeKey}`.slice(0, 120))
      : notifCollection.doc();

    if (dedupeKey) {
      const existing = await docRef.get();
      if (existing.exists) return;
    }

    const safeBody = hidePreviews
      ? "You have a Massage Services update in S Friend Group."
      : body;

    await docRef.set({
      userId: uid,
      title: String(title),
      body: String(safeBody),
      category: "MASSAGE",
      read: false,
      createdAt: now,
      updatedAt: now,
    });

    const fcmToken = privateData?.fcmToken;
    if (fcmToken) {
      await admin.messaging().send({
        token: fcmToken,
        data: {
          title: String(title),
          body: String(safeBody),
          category: "MASSAGE",
          hidePreview: hidePreviews ? "true" : "false",
          ...Object.fromEntries(
            Object.entries(dataPayload).map(([k, v]) => [k, String(v)])
          ),
        },
        android: { priority: "high" },
      });
    }
  } catch (err) {
    console.warn(`Massage notification skipped for ${uid}:`, err?.message || err);
  }
}

exports.onMassageBookingCreated = onDocumentCreated(
  {
    document: "massage_bookings/{bookingId}",
    database: DATABASE_ID,
    region: "asia-south1",
  },
  async (event) => {
    const booking = event.data?.data();
    if (!booking) return;
    const bookingId = booking.bookingId || event.params.bookingId;

    await sendMassagePushAndInbox(
      booking.customerUid,
      "Booking Request Submitted",
      `Your ${booking.serviceName || "wellness"} booking request (${booking.bookingDate} • ${booking.bookingTime}) was submitted.`,
      { bookingId, status: booking.bookingStatus || "REQUESTED" },
      `bk_created_cust_${bookingId}`
    );

    await sendMassagePushAndInbox(
      booking.providerUid,
      "New Massage Booking Request",
      `New request for ${booking.serviceName || "wellness session"} on ${booking.bookingDate} at ${booking.bookingTime}.`,
      { bookingId, status: booking.bookingStatus || "REQUESTED" },
      `bk_created_prov_${bookingId}`
    );
  }
);

exports.onMassageBookingUpdated = onDocumentUpdated(
  {
    document: "massage_bookings/{bookingId}",
    database: DATABASE_ID,
    region: "asia-south1",
  },
  async (event) => {
    const before = event.data?.before?.data();
    const after = event.data?.after?.data();
    if (!before || !after) return;

    const bookingId = after.bookingId || event.params.bookingId;
    const statusChanged = before.bookingStatus !== after.bookingStatus;
    const rescheduleSuggested =
      after.suggestedTime &&
      (before.suggestedTime !== after.suggestedTime || before.suggestedDate !== after.suggestedDate);

    if (statusChanged && ["CANCELLED", "REJECTED", "REFUNDED"].includes(after.bookingStatus)) {
      if (after.slotLockId) {
        await db.collection("massage_slot_locks").doc(after.slotLockId).delete().catch(() => {});
      }
    }

    if (rescheduleSuggested) {
      await sendMassagePushAndInbox(
        after.customerUid,
        "Alternative Time Suggested",
        `Provider suggested ${after.suggestedDate || after.bookingDate} at ${after.suggestedTime} for booking ${bookingId}.`,
        { bookingId, status: after.bookingStatus },
        `bk_resched_${bookingId}_${after.suggestedDate || ""}_${after.suggestedTime}`
      );
    }

    if (!statusChanged) return;

    const status = after.bookingStatus;
    if (status === "CONFIRMED") {
      await sendMassagePushAndInbox(
        after.customerUid,
        "Booking Confirmed",
        `Your booking for ${after.serviceName} (${after.bookingDate} ${after.bookingTime}) is confirmed. Proceed with payment.`,
        { bookingId, status },
        `bk_conf_${bookingId}`
      );
      await sendMassagePushAndInbox(
        after.providerUid,
        "Booking Accepted",
        `You confirmed booking ${bookingId} for ${after.bookingDate} at ${after.bookingTime}.`,
        { bookingId, status },
        `bk_acc_prov_${bookingId}`
      );
    } else if (status === "REJECTED") {
      await sendMassagePushAndInbox(
        after.customerUid,
        "Booking Rejected",
        `Your booking ${bookingId} was declined by the provider.`,
        { bookingId, status },
        `bk_rej_${bookingId}`
      );
    } else if (status === "CANCELLED") {
      await sendMassagePushAndInbox(
        after.customerUid,
        "Booking Cancelled",
        `Booking ${bookingId} has been cancelled.`,
        { bookingId, status },
        `bk_can_cust_${bookingId}`
      );
      await sendMassagePushAndInbox(
        after.providerUid,
        "Booking Cancelled",
        `Booking ${bookingId} (${after.bookingDate} ${after.bookingTime}) was cancelled.`,
        { bookingId, status },
        `bk_can_prov_${bookingId}`
      );
    } else if (status === "COMPLETED") {
      await sendMassagePushAndInbox(
        after.customerUid,
        "Session Completed — Leave a Review",
        `Your ${after.serviceName} session is complete. You can now rate your experience.`,
        { bookingId, status },
        `bk_comp_rev_${bookingId}`
      );
    }
  }
);

exports.onMassagePaymentRequestCreated = onDocumentCreated(
  {
    document: "massage_payment_requests/{requestId}",
    database: DATABASE_ID,
    region: "asia-south1",
  },
  async (event) => {
    const req = event.data?.data();
    if (!req) return;
    if ((req.paymentPurpose || "") !== EXPECTED_MASSAGE_PURPOSE) return;

    const requestId = req.requestId || event.params.requestId;
    await sendMassagePushAndInbox(
      req.customerUid,
      "Massage Payment Pending Verification",
      `UTR ${req.utrNumber || ""} (₹${Number(req.amountInr) || 0}) submitted for booking ${req.bookingId || ""}.`,
      { requestId, bookingId: req.bookingId || "", status: req.status || "SUBMITTED" },
      `mpay_created_${requestId}`
    );
  }
);

exports.onMassagePaymentRequestUpdated = onDocumentUpdated(
  {
    document: "massage_payment_requests/{requestId}",
    database: DATABASE_ID,
    region: "asia-south1",
  },
  async (event) => {
    const before = event.data?.before?.data();
    const after = event.data?.after?.data();
    if (!before || !after || before.status === after.status) return;

    if ((after.paymentPurpose || "") !== EXPECTED_MASSAGE_PURPOSE) {
      console.error(`Cross-purpose blocked on massage_payment_requests/${event.params.requestId}: ${after.paymentPurpose}`);
      return;
    }

    const requestId = after.requestId || event.params.requestId;
    const bookingId = after.bookingId || "";
    const now = admin.firestore.Timestamp.now();
    const batch = db.batch();

    if (after.status === "APPROVED") {
      if (bookingId) {
        batch.set(
          db.collection("massage_bookings").doc(bookingId),
          {
            paymentStatus: "PAID",
            bookingStatus: "PAID",
            updatedAt: now,
          },
          { merge: true }
        );
      }
      batch.set(
        db.collection("massage_payment_history").doc(requestId),
        {
          historyId: requestId,
          requestId,
          bookingId,
          customerUid: after.customerUid,
          providerUid: after.providerUid || "",
          providerId: after.providerId || "",
          serviceName: after.serviceName || "",
          amountInr: Number(after.amountInr) || 0,
          utrNumber: after.utrNumber || "",
          paymentMethod: "PHONEPE_QR",
          paymentPurpose: EXPECTED_MASSAGE_PURPOSE,
          status: "APPROVED",
          adminNotes: after.adminNotes || "Verified by Admin",
          verifiedAt: now,
          updatedAt: now,
        },
        { merge: true }
      );
      batch.set(db.collection("massage_admin_audit_logs").doc(`mal_pay_${requestId}_${now.toMillis()}`), {
        logId: `mal_pay_${requestId}_${now.toMillis()}`,
        adminUid: after.reviewedByAdminUid || "cloud_function",
        actionType: "MASSAGE_PAYMENT_APPROVED",
        targetType: "MASSAGE_PAYMENT",
        targetId: requestId,
        summary: `Approved Massage payment ${requestId} (UTR ${after.utrNumber || ""}) for booking ${bookingId}`,
        createdAt: now,
      });
      await batch.commit();

      await sendMassagePushAndInbox(
        after.customerUid,
        "Massage Payment Approved",
        `Payment ₹${Number(after.amountInr) || 0} for booking ${bookingId} is verified.`,
        { requestId, bookingId, status: "APPROVED" },
        `mpay_app_cust_${requestId}`
      );
      await sendMassagePushAndInbox(
        after.providerUid,
        "Booking Payment Verified",
        `Customer payment for booking ${bookingId} has been verified by Admin.`,
        { requestId, bookingId, status: "PAID" },
        `mpay_app_prov_${requestId}`
      );
    } else if (after.status === "REJECTED") {
      const reason = after.rejectionReason || after.adminNotes || "Payment verification failed.";
      if (bookingId) {
        batch.set(
          db.collection("massage_bookings").doc(bookingId),
          {
            paymentStatus: "REJECTED",
            updatedAt: now,
          },
          { merge: true }
        );
      }
      batch.set(
        db.collection("massage_payment_history").doc(requestId),
        {
          historyId: requestId,
          status: "REJECTED",
          adminNotes: reason,
          verifiedAt: now,
          updatedAt: now,
        },
        { merge: true }
      );
      await batch.commit();

      await sendMassagePushAndInbox(
        after.customerUid,
        "Massage Payment Rejected",
        reason,
        { requestId, bookingId, status: "REJECTED" },
        `mpay_rej_cust_${requestId}`
      );
    }
  }
);

exports.onMassageRefundRequestUpdated = onDocumentUpdated(
  {
    document: "massage_refund_requests/{refundId}",
    database: DATABASE_ID,
    region: "asia-south1",
  },
  async (event) => {
    const before = event.data?.before?.data();
    const after = event.data?.after?.data();
    if (!before || !after || before.status === after.status) return;

    const now = admin.firestore.Timestamp.now();
    if (after.bookingId && ["REFUNDED", "APPROVED"].includes(after.status)) {
      const bookingPatch = {
        updatedAt: now,
      };
      if (after.status === "REFUNDED") {
        bookingPatch.paymentStatus = "REFUNDED";
        bookingPatch.bookingStatus = "REFUNDED";
      }
      await db.collection("massage_bookings").doc(after.bookingId).set(bookingPatch, { merge: true });
    }

    await sendMassagePushAndInbox(
      after.customerUid,
      "Refund Status Updated",
      `Refund request for booking ${after.bookingId || ""} is now ${after.status}.`,
      { refundId: event.params.refundId, status: after.status },
      `mref_${event.params.refundId}_${after.status}`
    );
  }
);

exports.adminReviewMassageProvider = onCall(
  { region: "asia-south1" },
  async (request) => {
    if (!isCallerAdmin(request.auth)) {
      throw new HttpsError("permission-denied", "Authorized Admin verification required.");
    }
    const { providerId, applicationId = "", decision, reason = "" } = request.data || {};
    if (!providerId || !["APPROVED", "REJECTED", "SUSPENDED", "UNDER_REVIEW"].includes(decision)) {
      throw new HttpsError("invalid-argument", "Invalid providerId or decision.");
    }
    const cleanReason = String(reason).trim().slice(0, 300);
    if (["REJECTED", "SUSPENDED"].includes(decision) && !cleanReason) {
      throw new HttpsError("invalid-argument", "Reason is required for rejection or suspension.");
    }

    const now = admin.firestore.Timestamp.now();
    const mappedProviderStatus = decision === "APPROVED" ? "VERIFIED" : decision;
    const providerSnap = await db.collection("massage_providers").doc(String(providerId)).get();
    if (!providerSnap.exists) {
      throw new HttpsError("not-found", "Provider profile not found.");
    }
    const providerData = providerSnap.data();

    const batch = db.batch();
    batch.update(providerSnap.ref, {
      verificationStatus: mappedProviderStatus,
      accountActive: decision !== "SUSPENDED",
      rejectionReason: ["REJECTED", "SUSPENDED"].includes(decision) ? cleanReason : "",
      updatedAt: now,
    });
    if (applicationId) {
      batch.set(
        db.collection("massage_provider_applications").doc(String(applicationId)),
        {
          status: decision,
          rejectionReason: ["REJECTED", "SUSPENDED"].includes(decision) ? cleanReason : "",
          reviewedByAdminUid: request.auth.uid,
          updatedAt: now,
        },
        { merge: true }
      );
    }
    batch.set(db.collection("massage_admin_audit_logs").doc(`mal_prov_${providerId}_${now.toMillis()}`), {
      logId: `mal_prov_${providerId}_${now.toMillis()}`,
      adminUid: request.auth.uid,
      actionType: `PROVIDER_${decision}`,
      targetType: "MASSAGE_PROVIDER",
      targetId: String(providerId),
      summary: `Provider ${providerId} marked ${decision}${cleanReason ? `: ${cleanReason}` : ""}`,
      createdAt: now,
    });
    await batch.commit();

    await sendMassagePushAndInbox(
      providerData.userId,
      "Provider Verification Update",
      `Your Massage Services provider status is now ${decision}.`,
      { providerId: String(providerId), status: decision },
      `mprov_${providerId}_${decision}_${now.toMillis()}`
    );

    return { ok: true, providerId, status: mappedProviderStatus };
  }
);

exports.adminVerifyMassagePayment = onCall(
  { region: "asia-south1" },
  async (request) => {
    if (!isCallerAdmin(request.auth)) {
      throw new HttpsError("permission-denied", "Authorized Admin verification required.");
    }
    const { requestId, decision, rejectionReason = "", notes = "" } = request.data || {};
    if (!requestId || !["UNDER_REVIEW", "APPROVED", "REJECTED"].includes(decision)) {
      throw new HttpsError("invalid-argument", "Invalid requestId or decision.");
    }
    const cleanReason = String(rejectionReason).trim().slice(0, 300);
    const cleanNotes = String(notes).trim().slice(0, 300);
    if (decision === "REJECTED" && !cleanReason && !cleanNotes) {
      throw new HttpsError("invalid-argument", "Rejection reason required.");
    }

    const reqRef = db.collection("massage_payment_requests").doc(String(requestId));
    const now = admin.firestore.Timestamp.now();

    const outcome = await db.runTransaction(async (tx) => {
      const snap = await tx.get(reqRef);
      if (!snap.exists) throw new HttpsError("not-found", "Massage payment request not found.");
      const data = snap.data();
      if (data.paymentPurpose !== EXPECTED_MASSAGE_PURPOSE) {
        throw new HttpsError("failed-precondition", "Payment purpose must be MASSAGE_BOOKING.");
      }
      if (data.status === "APPROVED") {
        throw new HttpsError("already-exists", "Payment already approved.");
      }
      if (data.status === "CANCELLED") {
        throw new HttpsError("failed-precondition", "Cannot verify cancelled request.");
      }

      tx.update(reqRef, {
        status: decision,
        adminNotes: decision === "REJECTED" ? (cleanReason || cleanNotes) : cleanNotes,
        rejectionReason: decision === "REJECTED" ? (cleanReason || cleanNotes) : "",
        reviewedByAdminUid: request.auth.uid,
        verifiedAt: decision === "UNDER_REVIEW" ? null : now,
        updatedAt: now,
      });
      return { requestId, status: decision, bookingId: data.bookingId || "" };
    });

    return { ok: true, ...outcome };
  }
);

