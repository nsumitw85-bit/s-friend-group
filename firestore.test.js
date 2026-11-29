const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_mh_101";
const BOB_UID = "bob_mh_202";
const ADMIN_UID = "sumit_admin_001";
const ALICE_PHONE = "+919876543210";
const ALICE_PHONE_HASH = "ph_0123456789abcdef0123456789abcdef01234567";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validPublicProfile(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    internalUserId: "SFG-MH-A1B2C3D4",
    displayName: "Aarav Pune",
    age: 26,
    city: "Pune",
    village: "Kothrud",
    cityOrVillage: "Kothrud, Pune",
    district: "Pune",
    state: "Maharashtra",
    gender: "MALE",
    bio: "Looking to make new friends in Maharashtra.",
    friendshipPreference: "FRIENDSHIP",
    photoVisible: true,
    avatarColorIndex: 2,
    locationDiscoveryEnabled: true,
    onlineStatusVisible: true,
    premiumActive: false,
    accountActive: true,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validPrivateUserData(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    internalUserId: "SFG-MH-A1B2C3D4",
    fullName: "Aarav Deshmukh",
    mobileNumber: ALICE_PHONE,
    mobileHash: ALICE_PHONE_HASH,
    mobileVerified: false,
    dateOfBirth: "1999-05-14",
    occupation: "Software Engineer",
    state: "Maharashtra",
    district: "Pune",
    city: "Pune",
    village: "Kothrud",
    cityOrVillage: "Kothrud, Pune",
    termsAccepted: true,
    privacyAccepted: true,
    gpsConsentGranted: true,
    languageCode: "mr",
    themeMode: "SYSTEM",
    notificationsEnabled: true,
    accountStatus: "ACTIVE",
    createdAt: now,
    updatedAt: now,
    ...overrides,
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("profiles").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("private_user_data").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("phone_registry").doc(ALICE_PHONE_HASH).get());
  await assertFails(unauthDb.collection("admin_settings").doc("app_config").get());
  await assertFails(unauthDb.collection("profiles").doc(ALICE_UID).set(validPublicProfile(ALICE_UID)));
});

test("PublicProfile: 18+ Maharashtra create & partial update succeed; PII leak, internalUserId mutation, under-18, non-MH & self-premium fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { phone_number: ALICE_PHONE }).firestore();

  await assertSucceeds(
    aliceDb.collection("profiles").doc(ALICE_UID).set(validPublicProfile(ALICE_UID))
  );

  // Valid partial profile edit
  await assertSucceeds(
    aliceDb.collection("profiles").doc(ALICE_UID).update({
      displayName: "Aarav M.",
      city: "Nagpur",
      village: "Dharampeth",
      cityOrVillage: "Dharampeth, Nagpur",
      district: "Nagpur",
      bio: "Updated Marathi bio",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject mutating immutable internalUserId
  await assertFails(
    aliceDb.collection("profiles").doc(ALICE_UID).update({
      internalUserId: "SFG-MH-99999999",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject self-upgrading to premiumActive = true
  await assertFails(
    aliceDb.collection("profiles").doc(ALICE_UID).update({
      premiumActive: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("profiles").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Reject under-18 registration
  await assertFails(
    bobDb.collection("profiles").doc(BOB_UID).set(validPublicProfile(BOB_UID, { age: 17 }))
  );

  // Reject non-Maharashtra state
  await assertFails(
    bobDb.collection("profiles").doc(BOB_UID).set(validPublicProfile(BOB_UID, { state: "Gujarat" }))
  );

  // Reject leaking mobileNumber or occupation into public profile
  await assertFails(
    bobDb.collection("profiles").doc(BOB_UID).set(validPublicProfile(BOB_UID, { mobileNumber: "+919876543210" }))
  );
  await assertFails(
    bobDb.collection("profiles").doc(BOB_UID).set(validPublicProfile(BOB_UID, { id: BOB_UID }))
  );
});

test("Phone OTP verification & PhoneRegistry duplicate prevention work securely", async () => {
  const alicePhoneDb = testEnv.authenticatedContext(ALICE_UID, {
    phone_number: ALICE_PHONE,
  }).firestore();
  const bobOtherDb = testEnv.authenticatedContext(BOB_UID, {
    phone_number: "+919123456789",
  }).firestore();

  // Phone-authenticated Alice can create PrivateUserData with mobileVerified: true matching token
  await assertSucceeds(
    alicePhoneDb.collection("private_user_data").doc(ALICE_UID).set(
      validPrivateUserData(ALICE_UID, { mobileVerified: true })
    )
  );

  // Alice claims her phone hash in phone_registry
  await assertSucceeds(
    alicePhoneDb.collection("phone_registry").doc(ALICE_PHONE_HASH).set({
      userId: ALICE_UID,
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Bob CANNOT spoof mobileVerified: true with Alice's phone number
  await assertFails(
    bobOtherDb.collection("private_user_data").doc(BOB_UID).set(
      validPrivateUserData(BOB_UID, { mobileNumber: ALICE_PHONE, mobileVerified: true })
    )
  );

  // Bob CANNOT overwrite or duplicate Alice's phone hash in phone_registry
  await assertFails(
    bobOtherDb.collection("phone_registry").doc(ALICE_PHONE_HASH).set({
      userId: BOB_UID,
      createdAt: new Date(Date.now() - 500),
    })
  );

  // Bob CANNOT read or delete Alice's phone_registry entry
  await assertFails(bobOtherDb.collection("phone_registry").doc(ALICE_PHONE_HASH).get());
  await assertFails(bobOtherDb.collection("phone_registry").doc(ALICE_PHONE_HASH).delete());

  // Alice CAN delete her own phone_registry entry during account deletion
  await assertSucceeds(alicePhoneDb.collection("phone_registry").doc(ALICE_PHONE_HASH).delete());
});

test("PrivateUserData (PII Isolation): owner can CRUD; cross-user strictly denied; verified admin can read", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "Nsumitw85@gmail.com",
    email_verified: true,
  }).firestore();
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: "Nsumitw85@gmail.com",
    email_verified: false,
  }).firestore();

  await assertSucceeds(
    aliceDb.collection("private_user_data").doc(ALICE_UID).set(validPrivateUserData(ALICE_UID))
  );

  await assertSucceeds(aliceDb.collection("private_user_data").doc(ALICE_UID).get());
  await assertSucceeds(
    aliceDb.collection("private_user_data").doc(ALICE_UID).update({
      languageCode: "hi",
      themeMode: "DARK",
      occupation: "Doctor",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid non-Indian mobile number format
  await assertFails(
    aliceDb.collection("private_user_data").doc(ALICE_UID).update({
      mobileNumber: "12345",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user PII read/write strictly denied
  await assertFails(bobDb.collection("private_user_data").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("private_user_data").get());
  await assertFails(spoofedAdminDb.collection("private_user_data").doc(ALICE_UID).get());

  // Verified Admin (Sumit Wankhade) can read PII for safety/administration
  await assertSucceeds(adminDb.collection("private_user_data").doc(ALICE_UID).get());

  // Owner can delete own account records
  await assertSucceeds(aliceDb.collection("private_user_data").doc(ALICE_UID).delete());
});

test("User-scoped notifications: owner can create/list/mark-read; cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("n1").set({
      userId: ALICE_UID,
      title: "Welcome",
      body: "Profile created in Maharashtra.",
      category: "SYSTEM",
      read: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").orderBy("createdAt", "desc").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("n1").update({
      read: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("notifications").get());
});

test("Admin settings & immutable audit logs remain protected and functional", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "nsumitw85@gmail.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 1000);

  const settingsPayload = {
    appName: "S Friend Group",
    premiumPriceInr: 99,
    premiumDurationDays: 30,
    paymentRequestsEnabled: true,
    maharashtraOnlyEnforced: true,
    phonePeDisplayLabel: "S Friend Group — Sumit Wankhade",
    phonePeQrNote: "Pay ₹99 via PhonePe QR and submit UTR.",
    updatedByUid: ADMIN_UID,
    updatedAt: now,
  };

  await assertFails(
    aliceDb.collection("admin_settings").doc("app_config").set({ ...settingsPayload, updatedByUid: ALICE_UID })
  );
  await assertSucceeds(adminDb.collection("admin_settings").doc("app_config").set(settingsPayload));
  await assertSucceeds(
    adminDb.collection("admin_audit_logs").doc("log1").set({
      adminUid: ADMIN_UID,
      action: "UPDATE_APP_CONFIG",
      targetUserId: "",
      summary: "Set ₹99 / 30 days",
      createdAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("admin_settings").doc("app_config").get());
  await assertFails(aliceDb.collection("admin_audit_logs").get());
  await assertFails(adminDb.collection("admin_audit_logs").doc("log1").update({ summary: "Altered" }));
  await assertFails(adminDb.collection("admin_audit_logs").doc("log1").delete());
});

test("Phase 3: Maharashtra 36-district & coarse bounding-box enforcement + discovery visibility", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Reject non-Maharashtra district even if state says Maharashtra
  await assertFails(
    aliceDb.collection("profiles").doc(ALICE_UID).set(
      validPublicProfile(ALICE_UID, { district: "Jaipur" })
    )
  );

  // Reject GPS coordinates outside Maharashtra bounds (e.g., Delhi)
  await assertFails(
    aliceDb.collection("profiles").doc(ALICE_UID).set(
      validPublicProfile(ALICE_UID, {
        approxLat: 28.61,
        approxLng: 77.20,
        locationSource: "GPS_APPROX",
      })
    )
  );

  // Accept valid Maharashtra district (Amravati) & coarse quantized Maharashtra coords
  await assertSucceeds(
    aliceDb.collection("profiles").doc(ALICE_UID).set(
      validPublicProfile(ALICE_UID, {
        district: "Amravati",
        city: "Amravati",
        cityOrVillage: "Amravati",
        approxLat: 20.94,
        approxLng: 77.76,
        locationSource: "GPS_APPROX",
        locationDiscoveryEnabled: true,
      })
    )
  );

  // Bob disables location discovery
  await assertSucceeds(
    bobDb.collection("profiles").doc(BOB_UID).set(
      validPublicProfile(BOB_UID, {
        district: "Nagpur",
        city: "Nagpur",
        cityOrVillage: "Nagpur",
        locationDiscoveryEnabled: false,
        locationSource: "NONE",
      })
    )
  );

  // Discovery query succeeds when filtered strictly by Maharashtra + active + locationDiscoveryEnabled
  const discoverSnap = await assertSucceeds(
    bobDb
      .collection("profiles")
      .where("state", "==", "Maharashtra")
      .where("accountActive", "==", true)
      .where("locationDiscoveryEnabled", "==", true)
      .get()
  );
  // Only Alice is visible; Bob's paused profile is excluded
  const visibleIds = discoverSnap.docs.map((d) => d.id);
  if (!visibleIds.includes(ALICE_UID) || visibleIds.includes(BOB_UID)) {
    throw new Error(`Unexpected discoverable IDs: ${visibleIds.join(",")}`);
  }

  // Unfiltered list query across all profiles is denied for regular users
  await assertFails(bobDb.collection("profiles").get());
});

test("Phase 3: Friend requests prevent duplicates, enforce block checks, and allow receiver acceptance", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);
  const reqId = `${ALICE_UID}__${BOB_UID}`;

  const reqPayload = {
    senderUid: ALICE_UID,
    receiverUid: BOB_UID,
    senderDisplayName: "Aarav Pune",
    receiverDisplayName: "Priya Nagpur",
    status: "PENDING",
    createdAt: now,
    updatedAt: now,
  };

  // Reject non-deterministic ID (prevents duplicate requests under random IDs)
  await assertFails(aliceDb.collection("friend_requests").doc("random_id_123").set(reqPayload));

  // Accept deterministic request creation
  await assertSucceeds(aliceDb.collection("friend_requests").doc(reqId).set(reqPayload));

  // Sender cannot self-accept their own request
  await assertFails(
    aliceDb.collection("friend_requests").doc(reqId).update({
      status: "ACCEPTED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Receiver (Bob) accepts request
  await assertSucceeds(
    bobDb.collection("friend_requests").doc(reqId).update({
      status: "ACCEPTED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Now Bob blocks Alice -> Alice cannot send a new friend request after deletion
  await assertSucceeds(aliceDb.collection("friend_requests").doc(reqId).delete());
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("blocks").doc(ALICE_UID).set({
      blockerUid: BOB_UID,
      blockedUid: ALICE_UID,
      blockedDisplayName: "Aarav Pune",
      createdAt: now,
    })
  );
  await assertFails(aliceDb.collection("friend_requests").doc(reqId).set(reqPayload));
});

test("Phase 3: Profile likes, user blocks privacy, and safety reports work securely", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "nsumitw85@gmail.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 1000);

  // Profile Like: deterministic ID & owner-only delete
  const likeId = `${ALICE_UID}__${BOB_UID}`;
  await assertSucceeds(
    aliceDb.collection("profile_likes").doc(likeId).set({
      likerUid: ALICE_UID,
      targetUid: BOB_UID,
      createdAt: now,
    })
  );
  await assertFails(bobDb.collection("profile_likes").doc(likeId).delete());
  await assertSucceeds(aliceDb.collection("profile_likes").doc(likeId).delete());

  // User Blocks: private to blocker & admin
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("blocks").doc(BOB_UID).set({
      blockerUid: ALICE_UID,
      blockedUid: BOB_UID,
      blockedDisplayName: "Priya Nagpur",
      createdAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("blocks").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("blocks").get());

  // Safety Reports: user creates OPEN report; regular user cannot list/update; Admin can review; delete denied
  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_001").set({
      reporterUid: ALICE_UID,
      reportedUid: BOB_UID,
      reportedDisplayName: "Priya Nagpur",
      reason: "FAKE_PROFILE",
      details: "Suspicious profile information.",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(aliceDb.collection("reports").get());
  await assertFails(bobDb.collection("reports").doc("rep_001").get());
  await assertSucceeds(adminDb.collection("reports").get());
  await assertSucceeds(
    adminDb.collection("reports").doc("rep_001").update({
      status: "REVIEWED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(adminDb.collection("reports").doc("rep_001").delete());
});

test("Phase 4: /users/{userId} enforces 18+ Maharashtra-only, zero PII, owner-only writes, and verified discovery", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  const validUserDoc = {
    userId: ALICE_UID,
    internalUserId: "SFG-MH-A1B2C3D4",
    fullName: "Aarav Deshmukh",
    displayName: "Aarav",
    age: 26,
    gender: "MALE",
    district: "Amravati",
    cityOrVillage: "Amravati",
    state: "Maharashtra",
    bio: "Software engineer from Amravati looking to connect with Maharashtra friends.",
    photoVisible: true,
    avatarColorIndex: 2,
    verified18Plus: true,
    accountActive: true,
    createdAt: now,
    updatedAt: now,
  };

  // Unauthenticated access denied
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validUserDoc));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());

  // Under-18 rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({ ...validUserDoc, age: 17 })
  );

  // Non-Maharashtra district / state rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({ ...validUserDoc, district: "Indore" })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({ ...validUserDoc, state: "Gujarat" })
  );

  // PII leakage (e.g., mobileNumber) rejected by strict hasOnly allowlist
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...validUserDoc,
      mobileNumber: "+919876543210",
    })
  );

  // Valid owner creation succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserDoc));

  // Verified member discovery query by Bob succeeds when filters match rules
  await assertSucceeds(
    bobDb
      .collection("users")
      .where("state", "==", "Maharashtra")
      .where("accountActive", "==", true)
      .where("verified18Plus", "==", true)
      .get()
  );

  // Unfiltered list query by Bob is rejected (Rules are not Filters)
  await assertFails(bobDb.collection("users").get());

  // Cross-user update & delete denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      bio: "Hacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).delete());

  // Owner can update allowed fields
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      district: "Nagpur",
      cityOrVillage: "Nagpur",
      bio: "Updated bio from Nagpur",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Owner can delete own doc
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).delete());
});

// =========================================================================
// PHASE 4 CHAT SYSTEM — TWO-USER ZERO-TRUST SECURITY RULES TESTS
// =========================================================================

function canonicalPair(a, b) {
  return a < b ? `${a}__${b}` : `${b}__${a}`;
}

function validConversationPayload(uidA, uidB, initiatorUid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  const cid = canonicalPair(uidA, uidB);
  const participants = uidA < uidB ? [uidA, uidB] : [uidB, uidA];
  return {
    conversationId: cid,
    participants,
    participantNames: { [uidA]: "Aarav Pune", [uidB]: "Priya Nagpur" },
    participantAges: { [uidA]: 26, [uidB]: 24 },
    participantCities: { [uidA]: "Pune", [uidB]: "Nagpur" },
    participantPhotoUris: { [uidA]: "", [uidB]: "" },
    participantDisplayIds: { [uidA]: "SFG10482", [uidB]: "SFG20914" },
    status: "ACTIVE",
    initiatedBy: initiatorUid,
    lastMessagePreview: "Namaskar!",
    lastMessageType: "TEXT",
    lastMessageSenderId: initiatorUid,
    lastMessageAt: now,
    unreadCounts: { [uidA]: 0, [uidB]: 1 },
    typingUsers: { [uidA]: false, [uidB]: false },
    reportedForReview: false,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validChatMessagePayload(cid, mid, senderId, receiverId, overrides = {}) {
  const now = new Date(Date.now() - 1500);
  return {
    messageId: mid,
    conversationId: cid,
    senderId,
    receiverId,
    type: "TEXT",
    text: "Namaskar from Pune!",
    status: "SENT",
    deletedBySender: false,
    clientMessageId: `cli_${mid}`,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Phase 4 Chat: Friend acceptance unlocks ACTIVE chat; text, emoji, image, delivered/read receipts, soft-delete & privacy-safe notifications work", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_mh_303").firestore();
  const now = new Date(Date.now() - 2000);
  const cid = canonicalPair(ALICE_UID, BOB_UID);

  // 1. Without friendship or dating match, Alice CANNOT directly create an ACTIVE conversation
  await assertFails(
    aliceDb.collection("conversations").doc(cid).set(
      validConversationPayload(ALICE_UID, BOB_UID, ALICE_UID, { status: "ACTIVE" })
    )
  );

  // 2. Alice sends friend request & Bob accepts
  const reqId = `${ALICE_UID}__${BOB_UID}`;
  await assertSucceeds(
    aliceDb.collection("friend_requests").doc(reqId).set({
      senderUid: ALICE_UID,
      receiverUid: BOB_UID,
      senderDisplayName: "Aarav Pune",
      receiverDisplayName: "Priya Nagpur",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("friend_requests").doc(reqId).update({
      status: "ACCEPTED",
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  // 3. Phone number leak in lastMessagePreview is rejected server-side
  await assertFails(
    aliceDb.collection("conversations").doc(cid).set(
      validConversationPayload(ALICE_UID, BOB_UID, ALICE_UID, {
        lastMessagePreview: "Call me at +919876543210",
      })
    )
  );

  // 4. Valid ACTIVE conversation succeeds
  await assertSucceeds(
    aliceDb.collection("conversations").doc(cid).set(
      validConversationPayload(ALICE_UID, BOB_UID, ALICE_UID)
    )
  );

  // 5. Alice sends TEXT, EMOJI, and IMAGE messages
  await assertSucceeds(
    aliceDb.collection("conversations").doc(cid).collection("messages").doc("m1").set(
      validChatMessagePayload(cid, "m1", ALICE_UID, BOB_UID, { type: "TEXT", text: "Hello Priya!" })
    )
  );
  await assertSucceeds(
    aliceDb.collection("conversations").doc(cid).collection("messages").doc("m2").set(
      validChatMessagePayload(cid, "m2", ALICE_UID, BOB_UID, { type: "EMOJI", text: "😊🙏" })
    )
  );
  await assertSucceeds(
    aliceDb.collection("conversations").doc(cid).collection("messages").doc("m3").set(
      validChatMessagePayload(cid, "m3", ALICE_UID, BOB_UID, {
        type: "IMAGE",
        text: "Pune sunset",
        mediaUrl: "https://firebasestorage.googleapis.com/v0/b/demo/o/chat_media%2Fm3.jpg",
        mediaMimeType: "image/jpeg",
        mediaSizeBytes: 245000,
      })
    )
  );

  // 6. Oversized image (>5 MB) is rejected
  await assertFails(
    aliceDb.collection("conversations").doc(cid).collection("messages").doc("m_big").set(
      validChatMessagePayload(cid, "m_big", ALICE_UID, BOB_UID, {
        type: "IMAGE",
        text: "",
        mediaUrl: "https://example.com/huge.jpg",
        mediaMimeType: "image/jpeg",
        mediaSizeBytes: 6000000,
      })
    )
  );

  // 7. Bob updates delivery & read status (Alice cannot mark her own message as READ)
  await assertFails(
    aliceDb.collection("conversations").doc(cid).collection("messages").doc("m1").update({
      status: "READ",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    bobDb.collection("conversations").doc(cid).collection("messages").doc("m1").update({
      status: "DELIVERED",
      deliveredAt: new Date(Date.now() - 800),
      updatedAt: new Date(Date.now() - 800),
    })
  );
  await assertSucceeds(
    bobDb.collection("conversations").doc(cid).collection("messages").doc("m1").update({
      status: "READ",
      readAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // 8. Sender soft-delete succeeds; receiver cannot delete sender's message; hard delete forbidden
  await assertFails(
    bobDb.collection("conversations").doc(cid).collection("messages").doc("m2").update({
      deletedBySender: true,
      text: "",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(
    aliceDb.collection("conversations").doc(cid).collection("messages").doc("m2").update({
      deletedBySender: true,
      text: "",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(
    aliceDb.collection("conversations").doc(cid).collection("messages").doc("m2").delete()
  );

  // 9. Unauthorized third user (Charlie) strictly denied conversation & messages
  await assertFails(charlieDb.collection("conversations").doc(cid).get());
  await assertFails(charlieDb.collection("conversations").doc(cid).collection("messages").get());
  await assertFails(
    charlieDb.collection("conversations").doc(cid).collection("messages").doc("m_hack").set(
      validChatMessagePayload(cid, "m_hack", "charlie_mh_303", BOB_UID)
    )
  );

  // 10. Privacy-safe cross-user chat notification succeeds; notification containing phone number rejected
  await assertSucceeds(
    aliceDb.collection("users").doc(BOB_UID).collection("notifications").doc("chat_n1").set({
      userId: BOB_UID,
      senderUid: ALICE_UID,
      conversationId: cid,
      title: "New message from Aarav Pune",
      body: "You have a new private message.",
      category: "CHAT",
      read: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("notifications").doc("chat_n_leak").set({
      userId: BOB_UID,
      senderUid: ALICE_UID,
      conversationId: cid,
      title: "New message from +919876543210",
      body: "Call 9876543210",
      category: "CHAT",
      read: false,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Phase 4 Chat: Pending conversation request requires recipient approval; blocking halts messaging", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);
  const cid = canonicalPair(ALICE_UID, BOB_UID);

  // Non-friend Alice creates a PENDING_REQUEST conversation
  await assertSucceeds(
    aliceDb.collection("conversations").doc(cid).set(
      validConversationPayload(ALICE_UID, BOB_UID, ALICE_UID, {
        status: "PENDING_REQUEST",
        lastMessagePreview: "Chat request",
        lastMessageType: "NONE",
      })
    )
  );

  // Messages cannot be sent while conversation is PENDING_REQUEST
  await assertFails(
    aliceDb.collection("conversations").doc(cid).collection("messages").doc("m1").set(
      validChatMessagePayload(cid, "m1", ALICE_UID, BOB_UID)
    )
  );

  // Initiator (Alice) CANNOT self-accept her own request
  await assertFails(
    aliceDb.collection("conversations").doc(cid).update({
      status: "ACTIVE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Recipient (Bob) accepts request -> conversation becomes ACTIVE -> messaging works
  await assertSucceeds(
    bobDb.collection("conversations").doc(cid).update({
      status: "ACTIVE",
      updatedAt: new Date(Date.now() - 900),
    })
  );
  await assertSucceeds(
    aliceDb.collection("conversations").doc(cid).collection("messages").doc("m1").set(
      validChatMessagePayload(cid, "m1", ALICE_UID, BOB_UID)
    )
  );

  // Bob blocks Alice -> Alice is immediately prevented from sending messages or updating conversation
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("blocks").doc(ALICE_UID).set({
      blockerUid: BOB_UID,
      blockedUid: ALICE_UID,
      blockedDisplayName: "Aarav Pune",
      createdAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("conversations").doc(cid).collection("messages").doc("m2").set(
      validChatMessagePayload(cid, "m2", ALICE_UID, BOB_UID)
    )
  );
});

test("Phase 4 Chat: Admin privacy boundary — blocked on ordinary chats, allowed ONLY on reported conversations", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "nsumitw85@gmail.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 2000);
  const cid = canonicalPair(ALICE_UID, BOB_UID);

  // Seed mutual likes + dating match so ACTIVE conversation is allowed
  await assertSucceeds(
    aliceDb.collection("profile_likes").doc(`${ALICE_UID}__${BOB_UID}`).set({
      likerUid: ALICE_UID,
      targetUid: BOB_UID,
      source: "DATING",
      createdAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("profile_likes").doc(`${BOB_UID}__${ALICE_UID}`).set({
      likerUid: BOB_UID,
      targetUid: ALICE_UID,
      source: "DATING",
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("matches").doc(cid).set({
      matchId: cid,
      participants: [ALICE_UID, BOB_UID],
      status: "MATCHED",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("conversations").doc(cid).set(
      validConversationPayload(ALICE_UID, BOB_UID, ALICE_UID)
    )
  );
  await assertSucceeds(
    aliceDb.collection("conversations").doc(cid).collection("messages").doc("m1").set(
      validChatMessagePayload(cid, "m1", ALICE_UID, BOB_UID)
    )
  );

  // CRITICAL: Admin MUST NOT read ordinary unreported conversations or messages!
  await assertFails(adminDb.collection("conversations").doc(cid).get());
  await assertFails(adminDb.collection("conversations").doc(cid).collection("messages").get());
  await assertFails(adminDb.collection("conversations").get());

  // Bob reports the conversation (sets reportedForReview = true + creates chat report)
  await assertSucceeds(
    bobDb.collection("conversations").doc(cid).update({
      reportedForReview: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    bobDb.collection("reports").doc("rep_chat_01").set({
      reporterUid: BOB_UID,
      reportedUid: ALICE_UID,
      reportedDisplayName: "Aarav Pune",
      reason: "ABUSIVE_MESSAGES",
      details: "Abusive language in private chat.",
      status: "OPEN",
      conversationId: cid,
      reportedMessageId: "m1",
      reportedMessageSnippet: "Namaskar from Pune!",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Now Admin CAN review the reported conversation & messages and update report with adminNotes
  await assertSucceeds(adminDb.collection("conversations").doc(cid).get());
  await assertSucceeds(adminDb.collection("conversations").doc(cid).collection("messages").get());
  await assertSucceeds(
    adminDb.collection("conversations").where("reportedForReview", "==", true).get()
  );
  await assertSucceeds(
    adminDb.collection("reports").doc("rep_chat_01").update({
      status: "RESOLVED",
      adminNotes: "Reviewed reported message and issued warning.",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Phase 4 Chat: Presence privacy, per-user chat settings, and mutual-consent Premium contact sharing", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "nsumitw85@gmail.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 2000);
  const cid = canonicalPair(ALICE_UID, BOB_UID);

  // Create Alice & Bob profiles (Alice starts Free)
  await assertSucceeds(aliceDb.collection("profiles").doc(ALICE_UID).set(validPublicProfile(ALICE_UID)));
  await assertSucceeds(bobDb.collection("profiles").doc(BOB_UID).set(validPublicProfile(BOB_UID)));

  // Presence privacy: hidden presence cannot be read by Bob; visible presence can
  await assertSucceeds(
    aliceDb.collection("presence").doc(ALICE_UID).set({
      userId: ALICE_UID,
      online: false,
      onlineStatusVisible: false,
      lastSeenAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("presence").doc(ALICE_UID).get());
  await assertSucceeds(
    aliceDb.collection("presence").doc(ALICE_UID).update({
      online: true,
      onlineStatusVisible: true,
      lastSeenAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(bobDb.collection("presence").doc(ALICE_UID).get());

  // Per-user chat settings (mute / clear history / hide) are strictly owner-only
  const aliceSettingsId = `${ALICE_UID}__${cid}`;
  await assertSucceeds(
    aliceDb.collection("user_chat_settings").doc(aliceSettingsId).set({
      userId: ALICE_UID,
      conversationId: cid,
      muted: true,
      hiddenFromInbox: false,
      clearedBefore: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("user_chat_settings").doc(aliceSettingsId).get());

  // Create reciprocal likes + matched conversation for contact sharing tests
  await assertSucceeds(
    aliceDb.collection("profile_likes").doc(`${ALICE_UID}__${BOB_UID}`).set({
      likerUid: ALICE_UID,
      targetUid: BOB_UID,
      source: "DATING",
      createdAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("profile_likes").doc(`${BOB_UID}__${ALICE_UID}`).set({
      likerUid: BOB_UID,
      targetUid: ALICE_UID,
      source: "DATING",
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("matches").doc(cid).set({
      matchId: cid,
      participants: [ALICE_UID, BOB_UID],
      status: "MATCHED",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("conversations").doc(cid).set(
      validConversationPayload(ALICE_UID, BOB_UID, ALICE_UID)
    )
  );

  const shareReqPayload = {
    requestId: "cs_01",
    conversationId: cid,
    requesterUid: ALICE_UID,
    recipientUid: BOB_UID,
    participants: [ALICE_UID, BOB_UID],
    requestedField: "MOBILE_NUMBER",
    status: "PENDING",
    requesterApproved: true,
    recipientApproved: false,
    requesterSharedContact: "+919876543210",
    recipientSharedContact: "",
    createdAt: now,
    updatedAt: now,
  };

  // Free user (Alice) CANNOT create a contact sharing request
  await assertFails(aliceDb.collection("contact_sharing_requests").doc("cs_01").set(shareReqPayload));

  // Admin upgrades Alice to Premium (authoritative premium_entitlements + public profile flag)
  const futureExpiry = new Date(Date.now() + 30 * 24 * 60 * 60 * 1000);
  await assertSucceeds(
    adminDb.collection("premium_entitlements").doc(ALICE_UID).set({
      userId: ALICE_UID,
      isPremium: true,
      approved: true,
      active: true,
      suspended: false,
      planName: "S Friend Group Premium",
      amountInr: 199,
      durationDays: 30,
      startTimestamp: now,
      expiryTimestamp: futureExpiry,
      subscriptionId: "sub_alice_p4",
      lastPaymentRequestId: "pay_alice_p4",
      reminder3dSent: false,
      reminder1dSent: false,
      expiredNotified: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    adminDb.collection("profiles").doc(ALICE_UID).update({
      premiumActive: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Even as Premium, Alice CANNOT self-approve (auto-unlock) Bob's contact
  await assertFails(
    aliceDb.collection("contact_sharing_requests").doc("cs_01").set({
      ...shareReqPayload,
      status: "APPROVED",
      recipientApproved: true,
    })
  );

  // Premium Alice creates PENDING mutual-consent request
  await assertSucceeds(aliceDb.collection("contact_sharing_requests").doc("cs_01").set(shareReqPayload));

  // Bob explicitly approves with his consented contact
  await assertSucceeds(
    bobDb.collection("contact_sharing_requests").doc("cs_01").update({
      status: "APPROVED",
      recipientApproved: true,
      recipientSharedContact: "+919123456789",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Either user (Bob) can instantly REVOKE consent, clearing both shared contacts
  await assertSucceeds(
    bobDb.collection("contact_sharing_requests").doc("cs_01").update({
      status: "REVOKED",
      requesterSharedContact: "",
      recipientSharedContact: "",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

// --- PHASE 5: COMPLETE DATING, MATCHING & DATE INVITATION SYSTEM TESTS ---

function validDatingProfile(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    displayUserId: "SFG20481",
    displayName: "Aarav Pune",
    age: 26,
    gender: "MALE",
    city: "Pune",
    district: "Pune",
    state: "Maharashtra",
    bio: "Coffee, Sahyadri treks, and good conversations.",
    occupation: "Software Engineer",
    interests: ["Trekking", "Coffee", "Music"],
    relationshipPreference: "SERIOUS_RELATIONSHIP",
    preferredGender: "FEMALE",
    minimumAge: 21,
    maximumAge: 32,
    maximumDistance: 25,
    profilePhotoUrl: "",
    photoVisible: true,
    avatarColorIndex: 2,
    approxLat: 18.52,
    approxLng: 73.86,
    locationSource: "DISTRICT_MANUAL",
    datingActive: true,
    discoveryEnabled: true,
    allowDatingRequests: true,
    showIncomingLikesConsent: true,
    verified: false,
    accountSuspended: false,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Phase 5 Dating: Dating profile CRUD, 18+ & Maharashtra checks, phone-leak block, and admin-only verified badge", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "nsumitw85@gmail.com",
    email_verified: true,
  }).firestore();

  // Reject underage (<18) dating profile
  await assertFails(
    aliceDb.collection("dating_profiles").doc(ALICE_UID).set(validDatingProfile(ALICE_UID, { age: 17 }))
  );

  // Reject non-Maharashtra district
  await assertFails(
    aliceDb.collection("dating_profiles").doc(ALICE_UID).set(validDatingProfile(ALICE_UID, { district: "Bengaluru" }))
  );

  // Reject mobile number in dating bio
  await assertFails(
    aliceDb.collection("dating_profiles").doc(ALICE_UID).set(
      validDatingProfile(ALICE_UID, { bio: "Call me on +91 9876543210" })
    )
  );

  // Reject self-verification on create (verified MUST be false)
  await assertFails(
    aliceDb.collection("dating_profiles").doc(ALICE_UID).set(validDatingProfile(ALICE_UID, { verified: true }))
  );

  // Valid dating profile creation succeeds
  await assertSucceeds(
    aliceDb.collection("dating_profiles").doc(ALICE_UID).set(validDatingProfile(ALICE_UID))
  );

  // Bob can discover active Maharashtra dating profiles
  await assertSucceeds(
    bobDb.collection("dating_profiles")
      .where("state", "==", "Maharashtra")
      .where("datingActive", "==", true)
      .where("discoveryEnabled", "==", true)
      .where("accountSuspended", "==", false)
      .get()
  );

  // Alice CANNOT escalate her own verified badge or accountSuspended flag
  await assertFails(
    aliceDb.collection("dating_profiles").doc(ALICE_UID).update({
      verified: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice edits preferences & deactivates her dating profile
  await assertSucceeds(
    aliceDb.collection("dating_profiles").doc(ALICE_UID).update({
      datingActive: false,
      maximumDistance: 50,
      updatedAt: new Date(Date.now() - 800),
    })
  );

  // Once deactivated, Bob CANNOT read Alice's dating profile
  await assertFails(bobDb.collection("dating_profiles").doc(ALICE_UID).get());

  // Admin can verify dating profile; owner can delete own profile (Bob cannot)
  await assertSucceeds(
    adminDb.collection("dating_profiles").doc(ALICE_UID).update({
      verified: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection("dating_profiles").doc(ALICE_UID).delete());
  await assertSucceeds(aliceDb.collection("dating_profiles").doc(ALICE_UID).delete());
});

test("Phase 5 Dating: Likes, duplicate/self-like prevention, server-verified mutual match, and unmatch", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);
  const matchId = canonicalPair(ALICE_UID, BOB_UID);

  // Self-like MUST fail
  await assertFails(
    aliceDb.collection("profile_likes").doc(`${ALICE_UID}__${ALICE_UID}`).set({
      likerUid: ALICE_UID,
      targetUid: ALICE_UID,
      source: "DATING",
      createdAt: now,
    })
  );

  // Alice likes Bob
  await assertSucceeds(
    aliceDb.collection("profile_likes").doc(`${ALICE_UID}__${BOB_UID}`).set({
      likerUid: ALICE_UID,
      targetUid: BOB_UID,
      source: "DATING",
      createdAt: now,
    })
  );

  // Alice CANNOT forge a mutual match before Bob likes her back!
  await assertFails(
    aliceDb.collection("matches").doc(matchId).set({
      matchId,
      participants: [ALICE_UID, BOB_UID],
      status: "MATCHED",
      conversationId: matchId,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob likes Alice back AND creates the mutual match atomically in a batch
  const batch = bobDb.batch();
  batch.set(bobDb.collection("profile_likes").doc(`${BOB_UID}__${ALICE_UID}`), {
    likerUid: BOB_UID,
    targetUid: ALICE_UID,
    source: "DATING",
    createdAt: now,
  });
  batch.set(bobDb.collection("matches").doc(matchId), {
    matchId,
    participants: [ALICE_UID, BOB_UID],
    status: "MATCHED",
    conversationId: matchId,
    participantNames: { [ALICE_UID]: "Aarav", [BOB_UID]: "Priya" },
    participantCities: { [ALICE_UID]: "Pune", [BOB_UID]: "Nagpur" },
    participantAges: { [ALICE_UID]: 26, [BOB_UID]: 24 },
    participantPhotos: { [ALICE_UID]: "", [BOB_UID]: "" },
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(batch.commit());

  // Matched users can start existing Phase 4 ACTIVE conversation using same canonical ID
  await assertSucceeds(
    bobDb.collection("conversations").doc(matchId).set(
      validConversationPayload(ALICE_UID, BOB_UID, BOB_UID)
    )
  );

  // Either user (Alice) can unmatch at any time
  await assertSucceeds(
    aliceDb.collection("matches").doc(matchId).update({
      status: "UNMATCHED",
      unmatchedByUid: ALICE_UID,
      updatedAt: new Date(Date.now() - 400),
    })
  );
});

test("Phase 5 Dating: Dating requests opt-out enforcement, block guard, and accept-to-match flow", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);
  const reqId = `${ALICE_UID}__${BOB_UID}`;
  const matchId = canonicalPair(ALICE_UID, BOB_UID);

  // Bob disables incoming dating requests
  await assertSucceeds(
    bobDb.collection("dating_profiles").doc(BOB_UID).set(
      validDatingProfile(BOB_UID, { displayName: "Priya Nagpur", gender: "FEMALE", allowDatingRequests: false })
    )
  );

  // Alice's dating request is DENIED because Bob disabled allowDatingRequests
  await assertFails(
    aliceDb.collection("dating_requests").doc(reqId).set({
      requestId: reqId,
      senderUid: ALICE_UID,
      receiverUid: BOB_UID,
      senderDisplayName: "Aarav Pune",
      receiverDisplayName: "Priya Nagpur",
      introMessage: "Would love to connect!",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob enables dating requests
  await assertSucceeds(
    bobDb.collection("dating_profiles").doc(BOB_UID).update({
      allowDatingRequests: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Phone number inside introMessage is BLOCKED
  await assertFails(
    aliceDb.collection("dating_requests").doc(reqId).set({
      requestId: reqId,
      senderUid: ALICE_UID,
      receiverUid: BOB_UID,
      senderDisplayName: "Aarav Pune",
      receiverDisplayName: "Priya Nagpur",
      introMessage: "Ping me 9876543210",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid dating request succeeds
  await assertSucceeds(
    aliceDb.collection("dating_requests").doc(reqId).set({
      requestId: reqId,
      senderUid: ALICE_UID,
      receiverUid: BOB_UID,
      senderDisplayName: "Aarav Pune",
      receiverDisplayName: "Priya Nagpur",
      introMessage: "Hi Priya, fellow trekking fan from Pune!",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob accepts the dating request AND creates the mutual match atomically
  const acceptBatch = bobDb.batch();
  acceptBatch.update(bobDb.collection("dating_requests").doc(reqId), {
    status: "ACCEPTED",
    updatedAt: new Date(Date.now() - 400),
  });
  acceptBatch.set(bobDb.collection("matches").doc(matchId), {
    matchId,
    participants: [ALICE_UID, BOB_UID],
    status: "MATCHED",
    conversationId: matchId,
    createdAt: new Date(Date.now() - 400),
    updatedAt: new Date(Date.now() - 400),
  });
  await assertSucceeds(acceptBatch.commit());
});

test("Phase 5 Dating: Consent-based public-venue Date Invitations, counter-proposal, and unauthorized denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("user_charlie_mh").firestore();
  const now = new Date(Date.now() - 2000);
  const matchId = canonicalPair(ALICE_UID, BOB_UID);
  const invId = "inv_pune_cafe_01";

  const validInvite = {
    invitationId: invId,
    matchId,
    senderUid: ALICE_UID,
    receiverUid: BOB_UID,
    participants: [ALICE_UID, BOB_UID],
    senderDisplayName: "Aarav Pune",
    receiverDisplayName: "Priya Nagpur",
    proposedDate: "2026-12-05",
    proposedTime: "05:30 PM",
    venueCategory: "CAFE",
    meetingPlace: "Vaishali Cafe, FC Road",
    city: "Pune",
    district: "Pune",
    message: "Would love to meet for filter coffee at a public cafe.",
    status: "PENDING",
    safetyReminderAcknowledged: true,
    createdAt: now,
    updatedAt: now,
  };

  // Unmatched user CANNOT send a date invitation
  await assertFails(aliceDb.collection("dating_invitations").doc(invId).set(validInvite));

  // Establish mutual match via reciprocal likes
  await assertSucceeds(
    aliceDb.collection("profile_likes").doc(`${ALICE_UID}__${BOB_UID}`).set({
      likerUid: ALICE_UID,
      targetUid: BOB_UID,
      source: "DATING",
      createdAt: now,
    })
  );
  const matchBatch = bobDb.batch();
  matchBatch.set(bobDb.collection("profile_likes").doc(`${BOB_UID}__${ALICE_UID}`), {
    likerUid: BOB_UID,
    targetUid: ALICE_UID,
    source: "DATING",
    createdAt: now,
  });
  matchBatch.set(bobDb.collection("matches").doc(matchId), {
    matchId,
    participants: [ALICE_UID, BOB_UID],
    status: "MATCHED",
    conversationId: matchId,
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(matchBatch.commit());

  // Safety reminder acknowledgement is MANDATORY
  await assertFails(
    aliceDb.collection("dating_invitations").doc(invId).set({
      ...validInvite,
      safetyReminderAcknowledged: false,
    })
  );

  // Mobile number in venue/message is BLOCKED
  await assertFails(
    aliceDb.collection("dating_invitations").doc(invId).set({
      ...validInvite,
      message: "Call 9822012345 when you arrive",
    })
  );

  // Matched Alice creates valid PENDING public-venue invitation
  await assertSucceeds(aliceDb.collection("dating_invitations").doc(invId).set(validInvite));

  // Outsider Charlie CANNOT read or modify invitation
  await assertFails(charlieDb.collection("dating_invitations").doc(invId).get());

  // Sender Alice CANNOT self-accept her own invitation (no auto-confirmation!)
  await assertFails(
    aliceDb.collection("dating_invitations").doc(invId).update({
      status: "ACCEPTED",
      safetyReminderAcknowledged: true,
      updatedAt: new Date(Date.now() - 900),
    })
  );

  // Receiver Bob suggests an alternative date/time/public venue (COUNTER_PROPOSED)
  await assertSucceeds(
    bobDb.collection("dating_invitations").doc(invId).update({
      status: "COUNTER_PROPOSED",
      counterProposedByUid: BOB_UID,
      counterDate: "2026-12-06",
      counterTime: "04:00 PM",
      counterPlace: "Pavilion Mall Food Court",
      counterNote: "Sunday afternoon works better for me!",
      updatedAt: new Date(Date.now() - 700),
    })
  );

  // Alice explicitly accepts Bob's alternative proposal with safety acknowledgement
  await assertSucceeds(
    aliceDb.collection("dating_invitations").doc(invId).update({
      status: "ACCEPTED",
      proposedDate: "2026-12-06",
      proposedTime: "04:00 PM",
      meetingPlace: "Pavilion Mall Food Court",
      safetyReminderAcknowledged: true,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Either participant can mark completed
  await assertSucceeds(
    bobDb.collection("dating_invitations").doc(invId).update({
      status: "COMPLETED",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Phase 5 Dating: Selfie profile verification privacy, admin-only approval, and dating reports", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "nsumitw85@gmail.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 2000);
  const verReqId = `ver_${ALICE_UID}_01`;

  await assertSucceeds(
    aliceDb.collection("dating_profiles").doc(ALICE_UID).set(validDatingProfile(ALICE_UID))
  );

  // Alice submits selfie verification request (retention notice required)
  await assertSucceeds(
    aliceDb.collection("profile_verification_requests").doc(verReqId).set({
      requestId: verReqId,
      userId: ALICE_UID,
      displayName: "Aarav Pune",
      city: "Pune",
      district: "Pune",
      selfiePhotoUrl: "https://storage.googleapis.com/example/verification_selfies/alice.jpg",
      retentionNoticeAccepted: true,
      status: "PENDING",
      selfieDeletedAfterReview: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob CANNOT read Alice's private verification selfie request!
  await assertFails(bobDb.collection("profile_verification_requests").doc(verReqId).get());

  // Alice CANNOT approve her own verification request!
  await assertFails(
    aliceDb.collection("profile_verification_requests").doc(verReqId).update({
      status: "APPROVED",
      reviewedByAdminUid: ALICE_UID,
      selfieDeletedAfterReview: true,
      selfiePhotoUrl: "",
      updatedAt: new Date(Date.now() - 600),
    })
  );

  // Authorized Admin approves verification, clears selfie URL per retention policy, and marks dating profile verified
  await assertSucceeds(
    adminDb.collection("profile_verification_requests").doc(verReqId).update({
      status: "APPROVED",
      reviewedByAdminUid: ADMIN_UID,
      adminReviewNotes: "Selfie matched profile photo; selfie purged per retention policy.",
      selfieDeletedAfterReview: true,
      selfiePhotoUrl: "",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(
    adminDb.collection("dating_profiles").doc(ALICE_UID).update({
      verified: true,
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Bob files a dating invitation report with Phase 5 report categories
  await assertSucceeds(
    bobDb.collection("reports").doc("rep_dating_01").set({
      reporterUid: BOB_UID,
      reportedUid: ALICE_UID,
      reportedDisplayName: "Aarav Pune",
      reason: "IMPERSONATION",
      details: "Suspicious dating invitation details.",
      status: "OPEN",
      datingInvitationId: "inv_pune_cafe_01",
      reportSource: "DATING_INVITATION",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(adminDb.collection("reports").doc("rep_dating_01").get());
});

// --- PHASE 6: PREMIUM MEMBERSHIP, FEATURE LOCKING, PAYMENT WORKFLOW & SETTINGS TESTS ---

test("Phase 6 Premium: Strict server-time entitlement locking, Free denial, Admin PhonePe approval, and expiry lockout", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "nsumitw85@gmail.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 2000);
  const futureExpiry = new Date(Date.now() + 30 * 24 * 60 * 60 * 1000);
  const pastExpiry = new Date(Date.now() - 5000);

  await assertSucceeds(aliceDb.collection("profiles").doc(ALICE_UID).set(validPublicProfile(ALICE_UID)));
  await assertSucceeds(bobDb.collection("profiles").doc(BOB_UID).set(validPublicProfile(BOB_UID, { displayName: "Bob Nagpur" })));

  // Bob likes Alice so an incoming like exists
  await assertSucceeds(
    bobDb.collection("profile_likes").doc(`${BOB_UID}__${ALICE_UID}`).set({
      likerUid: BOB_UID,
      targetUid: ALICE_UID,
      source: "DATING",
      createdAt: now,
    })
  );

  // Bob visits Alice's profile
  await assertSucceeds(
    bobDb.collection("profile_visitors").doc(`${ALICE_UID}__${BOB_UID}`).set({
      visitId: `${ALICE_UID}__${BOB_UID}`,
      targetUid: ALICE_UID,
      visitorUid: BOB_UID,
      visitorDisplayName: "Bob Nagpur",
      visitorAge: 24,
      visitorCity: "Nagpur",
      visitorDistrict: "Nagpur",
      visitedAt: now,
    })
  );

  // Free Alice CANNOT list who liked her or who visited her profile
  await assertFails(
    aliceDb.collection("profile_likes").where("targetUid", "==", ALICE_UID).get()
  );
  await assertFails(
    aliceDb.collection("profile_visitors").where("targetUid", "==", ALICE_UID).get()
  );

  // Free Alice CANNOT create a Premium priority support ticket or customize Premium profile themes
  await assertFails(
    aliceDb.collection("premium_support_requests").doc("psup_01").set({
      ticketId: "psup_01",
      userId: ALICE_UID,
      displayName: "Aarav Pune",
      category: "MEMBERSHIP",
      subject: "Priority question",
      message: "Checking priority support access",
      priority: "HIGH",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("profiles").doc(ALICE_UID).update({
      profileThemeId: "MIDNIGHT_GOLD",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Free Alice CANNOT write or elevate her own premium_entitlements doc!
  await assertFails(
    aliceDb.collection("premium_entitlements").doc(ALICE_UID).set({
      userId: ALICE_UID,
      isPremium: true,
      approved: true,
      active: true,
      suspended: false,
      planName: "S Friend Group Premium",
      amountInr: 199,
      durationDays: 30,
      startTimestamp: now,
      expiryTimestamp: futureExpiry,
      subscriptionId: "fake_sub",
      lastPaymentRequestId: "fake_req",
      reminder3dSent: false,
      reminder1dSent: false,
      expiredNotified: false,
      updatedAt: now,
    })
  );

  // Alice submits legitimate PhonePe QR payment request (₹199 / 30 Days) + UTR duplicate guard
  const utrHash = "utr_hash_4192837465123456";
  await assertSucceeds(
    aliceDb.collection("utr_registry").doc(utrHash).set({
      userId: ALICE_UID,
      utrHash,
      createdAt: now,
    })
  );
  // Duplicate UTR cannot be overwritten by Bob
  await assertFails(
    bobDb.collection("utr_registry").doc(utrHash).set({
      userId: BOB_UID,
      utrHash,
      createdAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("premium_payment_requests").doc("pay_req_01").set({
      requestId: "pay_req_01",
      userId: ALICE_UID,
      displayUserId: "SFG10482",
      displayName: "Aarav Pune",
      planName: "S Friend Group Premium",
      amountInr: 199,
      durationDays: 30,
      utrNumber: "UTR419283746512",
      utrHash,
      payerName: "Aarav Deshmukh",
      receiptImageUrl: "",
      paymentMethod: "PHONEPE_QR",
      status: "PENDING",
      userNotes: "Paid 199 via PhonePe QR",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice CANNOT approve her own payment request
  await assertFails(
    aliceDb.collection("premium_payment_requests").doc("pay_req_01").update({
      status: "APPROVED",
      reviewedByAdminUid: ALICE_UID,
      updatedAt: new Date(Date.now() - 800),
    })
  );

  // Admin approves request & activates 30-day Premium entitlement
  await assertSucceeds(
    adminDb.collection("premium_payment_requests").doc("pay_req_01").update({
      status: "APPROVED",
      reviewedByAdminUid: ADMIN_UID,
      adminNotes: "UTR verified on PhonePe merchant dashboard",
      subscriptionId: "sub_alice_199",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    adminDb.collection("premium_entitlements").doc(ALICE_UID).set({
      userId: ALICE_UID,
      isPremium: true,
      approved: true,
      active: true,
      suspended: false,
      planName: "S Friend Group Premium",
      amountInr: 199,
      durationDays: 30,
      startTimestamp: now,
      expiryTimestamp: futureExpiry,
      subscriptionId: "sub_alice_199",
      lastPaymentRequestId: "pay_req_01",
      reminder3dSent: false,
      reminder1dSent: false,
      expiredNotified: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Active Premium Alice CAN list Who Liked Me, Profile Visitors, customize Theme, & send Priority Support
  await assertSucceeds(
    aliceDb.collection("profile_likes").where("targetUid", "==", ALICE_UID).get()
  );
  await assertSucceeds(
    aliceDb.collection("profile_visitors").where("targetUid", "==", ALICE_UID).get()
  );
  await assertSucceeds(
    aliceDb.collection("profiles").doc(ALICE_UID).update({
      profileThemeId: "MIDNIGHT_GOLD",
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertSucceeds(
    aliceDb.collection("premium_support_requests").doc("psup_01").set({
      ticketId: "psup_01",
      userId: ALICE_UID,
      displayName: "Aarav Pune",
      category: "MEMBERSHIP",
      subject: "Priority question",
      message: "Checking priority support access",
      priority: "HIGH",
      status: "OPEN",
      createdAt: new Date(Date.now() - 300),
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Once expiryTimestamp is in the past, Firestore rules IMMEDIATELY lock Alice out even if isPremium flag wasn't swept yet!
  await assertSucceeds(
    adminDb.collection("premium_entitlements").doc(ALICE_UID).update({
      expiryTimestamp: pastExpiry,
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    aliceDb.collection("profile_visitors").where("targetUid", "==", ALICE_UID).get()
  );
  await assertFails(
    aliceDb.collection("profile_likes").where("targetUid", "==", ALICE_UID).get()
  );
});

test("Phase 6 Settings: Owner-only Language (English default), Theme, Privacy, Notifications, and Support Tickets", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "nsumitw85@gmail.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("language_preferences").doc(ALICE_UID).set({
      userId: ALICE_UID,
      languageCode: "en",
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("theme_preferences").doc(ALICE_UID).set({
      userId: ALICE_UID,
      themeMode: "DARK",
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("privacy_preferences").doc(ALICE_UID).set({
      userId: ALICE_UID,
      profileVisibility: "LIMITED",
      onlineStatusVisible: false,
      profileVisitorsVisible: false,
      allowIncomingLikesVisibility: true,
      locationDiscoveryEnabled: true,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("notification_preferences").doc(ALICE_UID).set({
      userId: ALICE_UID,
      notificationsEnabled: true,
      hideNotificationPreviews: true,
      datingNotificationsEnabled: true,
      updatedAt: now,
    })
  );

  // Cross-user read/write on settings collections is DENIED
  await assertFails(bobDb.collection("language_preferences").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("privacy_preferences").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("theme_preferences").doc(ALICE_UID).set({
      userId: ALICE_UID,
      themeMode: "LIGHT",
      updatedAt: now,
    })
  );

  // Standard support ticket creation + admin reply
  await assertSucceeds(
    aliceDb.collection("support_tickets").doc("sup_01").set({
      ticketId: "sup_01",
      userId: ALICE_UID,
      displayName: "Aarav Pune",
      ticketType: "GENERAL_HELP",
      subject: "Need help with city filter",
      message: "How do I switch between Pune and Nashik?",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("support_tickets").doc("sup_01").get());
  await assertSucceeds(
    adminDb.collection("support_tickets").doc("sup_01").update({
      status: "RESOLVED",
      adminReply: "Open Location Settings inside Settings.",
      respondedByAdminUid: ADMIN_UID,
      updatedAt: new Date(Date.now() - 400),
    })
  );
});





