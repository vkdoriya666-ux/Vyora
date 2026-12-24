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
const ADMIN_UID = "admin_uid_001";
const MOD_UID = "mod_uid_002";
const FINANCE_UID = "finance_uid_003";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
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

async function seedAdminRole(uid, role, email = `${uid}@vyora.test`) {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admin_users").doc(uid).set({
      userId: uid,
      email,
      displayName: `Role ${role}`,
      role,
      status: "ACTIVE",
      grantedBy: "bootstrap",
      createdAt: pastDate(60000),
      updatedAt: pastDate(60000),
    });
  });
}

test("Unauthenticated requests are denied across all collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("virtual_worlds").where("visibility", "==", "PUBLIC").get());
  await assertFails(db.collection("admin_users").doc(ADMIN_UID).get());
  await assertFails(db.collection("transactions").where("userId", "==", ALICE_UID).get());
  await assertFails(db.collection("app_settings").get());
});

test("User account creation, PII isolation, and privilege escalation prevention", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const now = pastDate();

  // Valid initial account (must be FREE, 0 credits, ACTIVE)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice Nova",
      profileCompleted: false,
      membershipTier: "FREE",
      creditsBalance: 0,
      status: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject self-assigned FOUNDER tier or forged credits on create
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob Hack",
      profileCompleted: false,
      membershipTier: "FOUNDER",
      creditsBalance: 99999,
      status: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject cross-user PII read
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());

  // Reject unfiltered list by normal user
  await assertFails(aliceDb.collection("users").get());

  // Owner can complete profile
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      profileCompleted: true,
      displayName: "Alice Star",
      updatedAt: pastDate(1000),
    })
  );

  // Owner CANNOT escalate creditsBalance, membershipTier, or status
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      creditsBalance: 5000,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      membershipTier: "COSMIC",
      updatedAt: pastDate(500),
    })
  );

  // Shadow field injection rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isVerified: true,
      updatedAt: pastDate(500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Future Alice",
      updatedAt: new Date(Date.now() + 120000),
    })
  );
});

test("Public user_profiles block PII and enforce ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate();

  await assertSucceeds(
    aliceDb.collection("user_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      handle: "alicenova",
      displayName: "Alice Nova",
      bio: "Exploring VYORA",
      archetype: "Architect",
      xp: 0,
      level: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob can read public profile, cannot modify it
  await assertSucceeds(bobDb.collection("user_profiles").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("user_profiles").doc(ALICE_UID).update({
    displayName: "Hijacked",
    updatedAt: pastDate(1000),
  }));

  // Reject adding email/PII or @DocumentId `id`
  await assertFails(
    bobDb.collection("user_profiles").doc(BOB_UID).set({
      id: BOB_UID,
      userId: BOB_UID,
      handle: "bob_id",
      displayName: "Bob",
      xp: 0,
      level: 1,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Virtual worlds & AI creations enforce visibility, ownership, and query filters", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate();

  await assertSucceeds(
    aliceDb.collection("virtual_worlds").doc("world_pub_1").set({
      ownerId: ALICE_UID,
      title: "Nebula Citadel",
      theme: "Cyber Celestial",
      description: "Floating glass orbital city suspended over a violet nebula.",
      atmosphere: "Electric violet mist",
      visibility: "PUBLIC",
      status: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("virtual_worlds").doc("world_priv_1").set({
      ownerId: ALICE_UID,
      title: "Vault Zero",
      theme: "Stealth Orbit",
      description: "Private encrypted archive room.",
      visibility: "PRIVATE",
      status: "DRAFT",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob can list PUBLIC worlds and cannot list PRIVATE or unfiltered
  await assertSucceeds(bobDb.collection("virtual_worlds").where("visibility", "==", "PUBLIC").get());
  await assertFails(bobDb.collection("virtual_worlds").get());
  await assertFails(bobDb.collection("virtual_worlds").doc("world_priv_1").get());

  // AI creations are strictly owner-scoped
  await assertSucceeds(
    aliceDb.collection("ai_creations").doc("ai_1").set({
      userId: ALICE_UID,
      creationType: "WORLD",
      prompt: "Build a luminous sky hub",
      title: "Aether Spire",
      summary: "An orbital sanctuary built from prism glass.",
      modelName: "gemini-4-hydrogen",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("ai_creations").where("userId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("ai_creations").doc("ai_1").get());
  await assertFails(bobDb.collection("ai_creations").where("userId", "==", ALICE_UID).get());
});

test("RBAC Admin Portal: normal users blocked, email verification enforced, roles enforced", async () => {
  await seedAdminRole(ADMIN_UID, "SUPER_ADMIN", "super@vyora.test");
  await seedAdminRole(MOD_UID, "MODERATOR", "mod@vyora.test");
  await seedAdminRole(FINANCE_UID, "FINANCE_ADMIN", "finance@vyora.test");

  const normalDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const spoofDb = testEnv.authenticatedContext("spoof_uid", { email: "vkdoriya666@gmail.com", email_verified: false }).firestore();
  const bootstrapDb = testEnv.authenticatedContext("boot_uid", { email: "vkdoriya666@gmail.com", email_verified: true }).firestore();
  const modDb = testEnv.authenticatedContext(MOD_UID).firestore();
  const financeDb = testEnv.authenticatedContext(FINANCE_UID).firestore();
  const now = pastDate();

  // Normal user cannot grant themselves an admin role or read admin list
  await assertFails(
    normalDb.collection("admin_users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      displayName: "Self Admin",
      role: "SUPER_ADMIN",
      status: "ACTIVE",
      grantedBy: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(normalDb.collection("admin_users").get());
  await assertFails(normalDb.collection("admin_audit_logs").get());

  // Unverified spoofed bootstrap email MUST be rejected
  await assertFails(spoofDb.collection("admin_users").get());
  await assertFails(
    spoofDb.collection("feature_flags").doc("ai_worlds").set({
      label: "AI Worlds",
      description: "Enable Gemini creation",
      enabled: true,
      updatedBy: "spoof_uid",
      updatedAt: now,
    })
  );

  // Verified bootstrap Super Admin can manage flags, settings, and admin roles
  await assertSucceeds(
    bootstrapDb.collection("feature_flags").doc("ai_worlds").set({
      label: "AI Worlds",
      description: "Enable Gemini world creator",
      enabled: true,
      updatedBy: "boot_uid",
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bootstrapDb.collection("admin_users").doc("new_support_uid").set({
      userId: "new_support_uid",
      email: "support@vyora.test",
      displayName: "Support Ops",
      role: "SUPPORT_ADMIN",
      status: "ACTIVE",
      grantedBy: "boot_uid",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Moderator cannot write transactions or feature flags
  await assertFails(
    modDb.collection("transactions").doc("tx_mod").set({
      userId: ALICE_UID,
      kind: "CREDITS",
      amountCents: 999,
      currency: "USD",
      provider: "GOOGLE_PLAY",
      status: "VERIFIED",
      referenceId: "ref_001",
      createdAt: now,
    })
  );
  await assertFails(
    modDb.collection("feature_flags").doc("flag_x").set({
      label: "X",
      description: "Mod blocked",
      enabled: false,
      updatedBy: MOD_UID,
      updatedAt: now,
    })
  );

  // Finance Admin can create verified transactions, NEVER update or delete them (immutable ledger)
  await assertSucceeds(
    financeDb.collection("transactions").doc("tx_1").set({
      userId: ALICE_UID,
      kind: "MEMBERSHIP",
      amountCents: 1499,
      currency: "USD",
      provider: "GOOGLE_PLAY",
      status: "VERIFIED",
      referenceId: "gp_order_001",
      createdAt: now,
    })
  );
  await assertFails(financeDb.collection("transactions").doc("tx_1").update({ amountCents: 1 }));
  await assertFails(financeDb.collection("transactions").doc("tx_1").delete());

  // Audit logs are append-only
  await assertSucceeds(
    modDb.collection("admin_audit_logs").doc("log_1").set({
      actorId: MOD_UID,
      actorRole: "MODERATOR",
      action: "REVIEW_REPORT",
      targetType: "report",
      targetId: "rep_1",
      summary: "Escalated spam report",
      createdAt: now,
    })
  );
  await assertFails(modDb.collection("admin_audit_logs").doc("log_1").update({ summary: "Tampered" }));
  await assertFails(bootstrapDb.collection("admin_audit_logs").doc("log_1").delete());
});

test("Normal user cannot forge transactions, memberships, or notifications", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = pastDate();

  await assertFails(
    aliceDb.collection("transactions").doc("tx_fake").set({
      userId: ALICE_UID,
      kind: "CREDITS",
      amountCents: 100000,
      currency: "USD",
      provider: "FAKE",
      status: "VERIFIED",
      referenceId: "fake_001",
      createdAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("memberships").doc("mem_fake").set({
      userId: ALICE_UID,
      tier: "FOUNDER",
      status: "ACTIVE",
      provider: "FAKE",
      verified: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("notifications").doc("notif_fake").set({
      userId: ALICE_UID,
      title: "Free Credits",
      body: "Spoofed notification",
      category: "SYSTEM",
      read: false,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Reports, missions, live_events, and conversations enforce proper RBAC and scoping", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate();

  // Alice creates a report (must be OPEN)
  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_1").set({
      reporterId: ALICE_UID,
      targetType: "world",
      targetId: "world_99",
      reason: "Spam content",
      details: "Repeated promotional text.",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("reports").doc("rep_1").get());

  // Conversation with memberUids scoping
  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_1").set({
      title: "Orbit Squad",
      memberUids: [ALICE_UID, BOB_UID],
      lastMessage: "Ready for mission?",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_1").collection("messages").doc("msg_1").set({
      conversationId: "conv_1",
      senderId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      body: "Meet at Nexus gate",
      createdAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("conversations").doc("conv_1").collection("messages")
      .where("memberUids", "array-contains", BOB_UID).get()
  );

  // Mission query aligned with status == 'ACTIVE'
  await assertSucceeds(
    aliceDb.collection("missions").doc("mis_1").set({
      ownerId: ALICE_UID,
      title: "Signal Relay",
      description: "Reconnect the three prism beacons in Sector 7.",
      category: "Co-op",
      difficulty: "VANGUARD",
      rewardXp: 300,
      rewardCredits: 120,
      status: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(bobDb.collection("missions").where("status", "==", "ACTIVE").get());
  await assertFails(bobDb.collection("missions").get());
});

test("Username reservation enforces uniqueness, blocks reserved handles, and prevents hijacking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate();

  // Valid claim by Alice
  await assertSucceeds(
    aliceDb.collection("usernames").doc("alice_nova").set({
      userId: ALICE_UID,
      username: "alice_nova",
      createdAt: now,
    })
  );

  // Reserved username rejected
  await assertFails(
    aliceDb.collection("usernames").doc("admin").set({
      userId: ALICE_UID,
      username: "admin",
      createdAt: now,
    })
  );
  await assertFails(
    bobDb.collection("usernames").doc("vyora").set({
      userId: BOB_UID,
      username: "vyora",
      createdAt: now,
    })
  );

  // Duplicate / hijack by Bob rejected
  await assertFails(
    bobDb.collection("usernames").doc("alice_nova").set({
      userId: BOB_UID,
      username: "alice_nova",
      createdAt: now,
    })
  );

  // Updates forbidden & list scraping forbidden
  await assertFails(aliceDb.collection("usernames").doc("alice_nova").update({ userId: BOB_UID }));
  await assertFails(bobDb.collection("usernames").get());

  // Bob cannot delete Alice's reservation, Alice can delete her own
  await assertFails(bobDb.collection("usernames").doc("alice_nova").delete());
  await assertSucceeds(aliceDb.collection("usernames").doc("alice_nova").delete());
});

test("User profile visibility enforces PRIVATE isolation and owner account deletion", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice Private",
      profileCompleted: true,
      onboardingCompleted: true,
      ageVerified: true,
      ageGroup: "18_PLUS",
      emailVerified: true,
      phoneVerified: false,
      termsAccepted: true,
      membershipTier: "FREE",
      creditsBalance: 0,
      status: "ACTIVE",
      lastLoginAt: now,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("user_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      handle: "alice_priv",
      displayName: "Alice Private",
      avatarId: "celestial_01",
      profileTheme: "MIDNIGHT_VIOLET",
      interests: ["Mystery", "AI Creation"],
      profileVisibility: "PRIVATE",
      friendRequestPreference: "NOBODY",
      discoveryEnabled: false,
      xp: 0,
      level: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot read or list Alice's PRIVATE profile
  await assertFails(bobDb.collection("user_profiles").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("user_profiles").get());
  // Bob CAN list PUBLIC profiles only
  await assertSucceeds(bobDb.collection("user_profiles").where("profileVisibility", "==", "PUBLIC").get());

  // Alice can delete her own profile and account (account deletion workflow)
  await assertSucceeds(aliceDb.collection("user_profiles").doc(ALICE_UID).delete());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).delete());
});

test("Blocks prevent friend requests and enforce ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate();

  // Alice blocks Bob using deterministic ID
  await assertSucceeds(
    aliceDb.collection("user_blocks").doc(`${ALICE_UID}_${BOB_UID}`).set({
      blockerId: ALICE_UID,
      blockedId: BOB_UID,
      createdAt: now,
    })
  );

  // Wrong deterministic ID rejected
  await assertFails(
    aliceDb.collection("user_blocks").doc("wrong_id").set({
      blockerId: ALICE_UID,
      blockedId: BOB_UID,
      createdAt: now,
    })
  );

  // Bob CANNOT delete Alice's block
  await assertFails(bobDb.collection("user_blocks").doc(`${ALICE_UID}_${BOB_UID}`).delete());

  // Bob CANNOT send a friend request to Alice while blocked
  await assertFails(
    bobDb.collection("friendships").doc(`${ALICE_UID}_${BOB_UID}`).set({
      requesterId: BOB_UID,
      recipientId: ALICE_UID,
      memberUids: [BOB_UID, ALICE_UID],
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // After Alice unblocks Bob, friend request succeeds
  await assertSucceeds(aliceDb.collection("user_blocks").doc(`${ALICE_UID}_${BOB_UID}`).delete());
  await assertSucceeds(
    bobDb.collection("friendships").doc(`${ALICE_UID}_${BOB_UID}`).set({
      requesterId: BOB_UID,
      recipientId: ALICE_UID,
      memberUids: [BOB_UID, ALICE_UID],
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Presence privacy respects showPresence flag", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate();

  await assertSucceeds(
    aliceDb.collection("user_presence").doc(ALICE_UID).set({
      userId: ALICE_UID,
      online: true,
      showPresence: false,
      lastSeenAt: now,
      updatedAt: now,
    })
  );
  // Bob cannot read hidden presence
  await assertFails(bobDb.collection("user_presence").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("user_presence").get());

  // When Alice enables showPresence, Bob can read it
  await assertSucceeds(
    aliceDb.collection("user_presence").doc(ALICE_UID).update({
      online: true,
      showPresence: true,
      lastSeenAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(bobDb.collection("user_presence").doc(ALICE_UID).get());
  await assertSucceeds(bobDb.collection("user_presence").where("showPresence", "==", true).get());
});

test("Group chat permissions, reactions, read receipts, delete-for-everyone, and admin chat privacy", async () => {
  await seedAdminRole(ADMIN_UID, "SUPER_ADMIN", "super@vyora.test");
  await seedAdminRole(MOD_UID, "MODERATOR", "mod@vyora.test");
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const modDb = testEnv.authenticatedContext(MOD_UID).firestore();
  const charlieUid = "charlie_uid_003";
  const now = pastDate();

  // Alice creates a GROUP with Bob (Alice is group admin)
  await assertSucceeds(
    aliceDb.collection("conversations").doc("grp_1").set({
      title: "Nebula Squad",
      type: "GROUP",
      groupDescription: "Co-op builders",
      memberUids: [ALICE_UID, BOB_UID],
      adminUids: [ALICE_UID],
      typingUids: [],
      lastMessage: "Group created",
      lastSenderId: ALICE_UID,
      lastReadBy: {},
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin & Moderator CANNOT browse private conversations
  await assertFails(adminDb.collection("conversations").doc("grp_1").get());
  await assertFails(modDb.collection("conversations").get());

  // Bob (non-admin) CANNOT add Charlie
  await assertFails(
    bobDb.collection("conversations").doc("grp_1").update({
      memberUids: [ALICE_UID, BOB_UID, charlieUid],
      updatedAt: pastDate(1000),
    })
  );

  // Alice (group admin) CAN add Charlie
  await assertSucceeds(
    aliceDb.collection("conversations").doc("grp_1").update({
      memberUids: [ALICE_UID, BOB_UID, charlieUid],
      updatedAt: pastDate(900),
    })
  );

  // Alice sends a message
  await assertSucceeds(
    aliceDb.collection("conversations").doc("grp_1").collection("messages").doc("m1").set({
      conversationId: "grp_1",
      senderId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID, charlieUid],
      body: "Welcome squad!",
      messageType: "TEXT",
      mediaDurationMs: 0,
      readByUids: [ALICE_UID],
      deletedForUids: [],
      deletedForAll: false,
      createdAt: now,
    })
  );

  // Bob can react and mark read
  await assertSucceeds(
    bobDb.collection("conversations").doc("grp_1").collection("messages").doc("m1").update({
      reactions: { "🔥": [BOB_UID] },
      readByUids: [ALICE_UID, BOB_UID],
    })
  );

  // Bob CANNOT delete Alice's message for everyone
  await assertFails(
    bobDb.collection("conversations").doc("grp_1").collection("messages").doc("m1").update({
      body: "Message deleted",
      deletedForAll: true,
    })
  );

  // Admin CANNOT freely read private message
  await assertFails(adminDb.collection("conversations").doc("grp_1").collection("messages").doc("m1").get());

  // Alice CAN delete her own message for everyone
  await assertSucceeds(
    aliceDb.collection("conversations").doc("grp_1").collection("messages").doc("m1").update({
      body: "Message deleted",
      deletedForAll: true,
    })
  );

  // Bob CAN leave group (remove self only)
  await assertSucceeds(
    bobDb.collection("conversations").doc("grp_1").update({
      memberUids: [ALICE_UID, charlieUid],
      updatedAt: pastDate(500),
    })
  );
});

test("Social posts, deterministic likes, comments, saved posts, appeals, and scoped notifications", async () => {
  await seedAdminRole(MOD_UID, "MODERATOR", "mod@vyora.test");
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const modDb = testEnv.authenticatedContext(MOD_UID).firestore();
  const now = pastDate();

  // Alice creates a PUBLIC post
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorHandle: "alicenova",
      authorArchetype: "Architect",
      postType: "WORLD_SHARE",
      content: "Launched a new orbital citadel!",
      visibility: "PUBLIC",
      status: "ACTIVE",
      likeCount: 0,
      commentCount: 0,
      shareCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot hijack Alice's post text
  await assertFails(
    bobDb.collection("posts").doc("post_1").update({
      content: "Hacked!",
      updatedAt: pastDate(1000),
    })
  );

  // Deterministic like prevents duplicate IDs
  await assertSucceeds(
    bobDb.collection("post_likes").doc(`post_1_${BOB_UID}`).set({
      postId: "post_1",
      userId: BOB_UID,
      createdAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").update({
      likeCount: 1,
      updatedAt: pastDate(900),
    })
  );

  // Bob cannot jump likeCount by +50
  await assertFails(
    bobDb.collection("posts").doc("post_1").update({
      likeCount: 51,
      updatedAt: pastDate(800),
    })
  );

  // Bob can comment and bookmark
  await assertSucceeds(
    bobDb.collection("comments").doc("c1").set({
      postId: "post_1",
      authorId: BOB_UID,
      authorName: "Bob",
      authorHandle: "bob_explorer",
      body: "Amazing realm!",
      createdAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("saved_posts").doc(`${BOB_UID}_post_1`).set({
      userId: BOB_UID,
      postId: "post_1",
      createdAt: now,
    })
  );
  await assertFails(aliceDb.collection("saved_posts").doc(`${BOB_UID}_post_1`).get());

  // Moderator can hide post
  await assertSucceeds(
    modDb.collection("posts").doc("post_1").update({
      status: "HIDDEN",
      updatedAt: pastDate(600),
    })
  );

  // Alice submits appeal, moderator resolves it
  await assertSucceeds(
    aliceDb.collection("appeals").doc("app_1").set({
      userId: ALICE_UID,
      reason: "This post follows community guidelines.",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("appeals").doc("app_1").get());
  await assertSucceeds(
    modDb.collection("appeals").doc("app_1").update({
      status: "APPROVED",
      resolutionNote: "Verified safe.",
      updatedAt: pastDate(400),
    })
  );

  // Scoped social notifications allowed; SYSTEM spoof still rejected
  await assertSucceeds(
    bobDb.collection("notifications").doc("notif_soc_1").set({
      userId: ALICE_UID,
      title: "Post Liked",
      body: "Bob liked your post.",
      category: "SOCIAL",
      read: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("notifications").doc("notif_sys_bad").set({
      userId: ALICE_UID,
      title: "Free Credits",
      body: "Spoof",
      category: "SYSTEM",
      read: false,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Prompt 5: Extended virtual_worlds enforce FRIENDS_ONLY, safe ±1 counters, and moderator controls", async () => {
  await seedAdminRole(MOD_UID, "MODERATOR", "mod@vyora.test");
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const modDb = testEnv.authenticatedContext(MOD_UID).firestore();
  const now = pastDate();

  // Normal user cannot create a pre-featured world
  await assertFails(
    aliceDb.collection("virtual_worlds").doc("world_feat_bad").set({
      ownerId: ALICE_UID,
      title: "Fake Featured",
      theme: "Neon",
      category: "SOCIAL_GALAXY",
      description: "Trying to self-feature.",
      visibility: "PUBLIC",
      status: "ACTIVE",
      featured: true,
      visitCount: 0,
      favoriteCount: 0,
      participantCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid extended world
  await assertSucceeds(
    aliceDb.collection("virtual_worlds").doc("world_ext_1").set({
      ownerId: ALICE_UID,
      title: "Aurora Plaza",
      theme: "Starlight Glass",
      category: "SOCIAL_GALAXY",
      description: "Public meetup plaza floating above the clouds.",
      atmosphere: "Cyan mist",
      rules: "Respect all explorers.",
      visibility: "PUBLIC",
      status: "ACTIVE",
      approvalStatus: "APPROVED",
      featured: false,
      portalVisible: true,
      ageRating: "ALL",
      visitCount: 0,
      favoriteCount: 0,
      participantCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // FRIENDS_ONLY world is readable by owner, blocked from random stranger
  await assertSucceeds(
    aliceDb.collection("virtual_worlds").doc("world_friends_1").set({
      ownerId: ALICE_UID,
      title: "Friends Lounge",
      theme: "Cozy Orbit",
      category: "VIRTUAL_LIFE_CITY",
      description: "Private hangout for friends.",
      visibility: "FRIENDS_ONLY",
      status: "ACTIVE",
      featured: false,
      visitCount: 0,
      favoriteCount: 0,
      participantCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("virtual_worlds").doc("world_friends_1").get());

  // Safe +1 visitCount and favoriteCount allowed; +10 jump blocked
  await assertSucceeds(
    bobDb.collection("virtual_worlds").doc("world_ext_1").update({
      visitCount: 1,
      updatedAt: pastDate(900),
    })
  );
  await assertFails(
    bobDb.collection("virtual_worlds").doc("world_ext_1").update({
      visitCount: 11,
      updatedAt: pastDate(800),
    })
  );
  await assertSucceeds(
    bobDb.collection("virtual_worlds").doc("world_ext_1").update({
      favoriteCount: 1,
      updatedAt: pastDate(700),
    })
  );

  // Owner cannot self-feature, moderator CAN feature/suspend
  await assertFails(
    aliceDb.collection("virtual_worlds").doc("world_ext_1").update({
      featured: true,
      updatedAt: pastDate(600),
    })
  );
  await assertSucceeds(
    modDb.collection("virtual_worlds").doc("world_ext_1").update({
      featured: true,
      portalVisible: true,
      status: "ACTIVE",
      approvalStatus: "APPROVED",
      updatedAt: pastDate(500),
    })
  );
});

test("Prompt 5: world_categories, world_visits, world_favorites, world_access_requests, world_participants, creator_worlds, and extended live_events", async () => {
  await seedAdminRole(MOD_UID, "MODERATOR", "mod@vyora.test");
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const modDb = testEnv.authenticatedContext(MOD_UID).firestore();
  const now = pastDate();

  // world_categories: moderator write, user read, user write blocked
  await assertFails(
    aliceDb.collection("world_categories").doc("cyber_hub").set({
      name: "Cyber Hub",
      zoneKey: "SOCIAL_GALAXY",
      description: "Unauthorized write",
      accentHex: "#22D3EE",
      enabled: true,
      sortOrder: 1,
      updatedBy: ALICE_UID,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    modDb.collection("world_categories").doc("cyber_hub").set({
      name: "Cyber Hub",
      zoneKey: "SOCIAL_GALAXY",
      description: "Neon social realms",
      accentHex: "#22D3EE",
      enabled: true,
      sortOrder: 1,
      updatedBy: MOD_UID,
      updatedAt: now,
    })
  );
  await assertSucceeds(bobDb.collection("world_categories").doc("cyber_hub").get());

  // world_visits: owner create/update duration, cross-user read blocked
  await assertSucceeds(
    bobDb.collection("world_visits").doc("visit_1").set({
      userId: BOB_UID,
      worldId: "world_ext_1",
      worldTitle: "Aurora Plaza",
      category: "SOCIAL_GALAXY",
      durationSeconds: 0,
      enteredAt: now,
      exitedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("world_visits").doc("visit_1").update({
      durationSeconds: 95,
      exitedAt: pastDate(500),
    })
  );
  await assertFails(aliceDb.collection("world_visits").doc("visit_1").get());
  await assertSucceeds(modDb.collection("world_visits").doc("visit_1").get());

  // world_favorites: deterministic uid_worldId
  await assertFails(
    bobDb.collection("world_favorites").doc("bad_fav_id").set({
      userId: BOB_UID,
      worldId: "world_ext_1",
      createdAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("world_favorites").doc(`${BOB_UID}_world_ext_1`).set({
      userId: BOB_UID,
      worldId: "world_ext_1",
      worldTitle: "Aurora Plaza",
      category: "SOCIAL_GALAXY",
      createdAt: now,
    })
  );
  await assertFails(aliceDb.collection("world_favorites").doc(`${BOB_UID}_world_ext_1`).get());

  // world_access_requests: deterministic worldId_requesterId; owner approves; stranger blocked
  await assertSucceeds(
    bobDb.collection("world_access_requests").doc(`world_friends_1_${BOB_UID}`).set({
      worldId: "world_friends_1",
      worldTitle: "Friends Lounge",
      worldOwnerId: ALICE_UID,
      requesterId: BOB_UID,
      requesterName: "Bob",
      message: "Can I visit?",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("world_access_requests").doc(`world_friends_1_${BOB_UID}`).update({
      status: "APPROVED",
      updatedAt: pastDate(400),
    })
  );
  await assertSucceeds(
    aliceDb.collection("world_access_requests").doc(`world_friends_1_${BOB_UID}`).update({
      status: "APPROVED",
      updatedAt: pastDate(300),
    })
  );

  // world_participants: deterministic worldId_userId + owner active toggle
  await assertSucceeds(
    bobDb.collection("world_participants").doc(`world_ext_1_${BOB_UID}`).set({
      worldId: "world_ext_1",
      userId: BOB_UID,
      displayName: "Bob",
      active: true,
      enteredAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("world_participants").doc(`world_ext_1_${BOB_UID}`).update({
      active: false,
      updatedAt: pastDate(200),
    })
  );
  await assertSucceeds(
    bobDb.collection("world_participants").doc(`world_ext_1_${BOB_UID}`).update({
      active: false,
      updatedAt: pastDate(100),
    })
  );

  // creator_worlds: owner submits SUBMITTED, moderator approves, stranger hijack blocked
  await assertSucceeds(
    aliceDb.collection("creator_worlds").doc("cw_1").set({
      ownerId: ALICE_UID,
      title: "Nebula Arcade",
      category: "CREATOR_GALAXY",
      description: "Retro-futuristic social gallery.",
      rules: "Play fair.",
      priceCredits: 0,
      visibility: "PUBLIC",
      status: "SUBMITTED",
      featured: false,
      visitCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("creator_worlds").doc("cw_1").update({
      title: "Stolen",
      updatedAt: pastDate(300),
    })
  );
  await assertSucceeds(
    modDb.collection("creator_worlds").doc("cw_1").update({
      status: "APPROVED",
      featured: true,
      updatedAt: pastDate(200),
    })
  );
  await assertSucceeds(bobDb.collection("creator_worlds").doc("cw_1").get());

  // extended live_events with portalZone and featured
  await assertSucceeds(
    modDb.collection("live_events").doc("ev_portal_1").set({
      title: "Cosmic Launch Summit",
      description: "Live community meetup in Event Galaxy.",
      category: "Summit",
      portalZone: "LIVE_EVENT_GALAXY",
      worldId: "world_ext_1",
      visibility: "PUBLIC",
      featured: true,
      participantCount: 0,
      status: "LIVE",
      hostId: MOD_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(bobDb.collection("live_events").doc("ev_portal_1").get());
});

test("Expansion: media_assets enforce owner create, MIME allowlist, size cap, and immutability", async () => {
  await seedAdminRole(MOD_UID, "MODERATOR", "mod@vyora.test");
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const modDb = testEnv.authenticatedContext(MOD_UID).firestore();
  const now = pastDate();

  // Valid small JPEG asset
  await assertSucceeds(
    aliceDb.collection("media_assets").doc("asset_img_1").set({
      ownerId: ALICE_UID,
      scope: "FEED",
      mimeType: "image/jpeg",
      dataBase64: "dGVzdA==",
      byteSize: 4,
      durationMs: 0,
      createdAt: now,
    })
  );
  // Signed-in users can fetch media by id, cannot spoof owner or mutate
  await assertSucceeds(bobDb.collection("media_assets").doc("asset_img_1").get());
  await assertFails(aliceDb.collection("media_assets").doc("asset_img_1").update({ scope: "CHAT" }));
  await assertFails(bobDb.collection("media_assets").doc("asset_img_1").delete());

  // Disallowed MIME type rejected
  await assertFails(
    aliceDb.collection("media_assets").doc("asset_bad_mime").set({
      ownerId: ALICE_UID,
      scope: "FEED",
      mimeType: "application/x-msdownload",
      dataBase64: "dGVzdA==",
      byteSize: 4,
      createdAt: now,
    })
  );

  // Oversized byteSize rejected
  await assertFails(
    aliceDb.collection("media_assets").doc("asset_too_big").set({
      ownerId: ALICE_UID,
      scope: "CHAT",
      mimeType: "image/jpeg",
      dataBase64: "dGVzdA==",
      byteSize: 999999,
      createdAt: now,
    })
  );

  // Moderator can remove abusive media
  await assertSucceeds(modDb.collection("media_assets").doc("asset_img_1").delete());
});

test("Expansion: mystery_progress, mini_game_scores, event_rsvps, and event_room_messages enforce deterministic IDs and scoping", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate();

  // mystery_progress: deterministic uid_caseId, strictly owner-isolated
  await assertFails(
    aliceDb.collection("mystery_progress").doc("wrong_id").set({
      userId: ALICE_UID,
      caseId: "case_1",
      discoveredClues: [1],
      attempts: 0,
      status: "IN_PROGRESS",
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("mystery_progress").doc(`${ALICE_UID}_case_1`).set({
      userId: ALICE_UID,
      caseId: "case_1",
      discoveredClues: [1, 2],
      selectedHypothesis: "hyp_a",
      attempts: 1,
      status: "SOLVED",
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("mystery_progress").doc(`${ALICE_UID}_case_1`).get());

  // mini_game_scores: bounded score, immutable
  await assertSucceeds(
    aliceDb.collection("mini_game_scores").doc("score_1").set({
      userId: ALICE_UID,
      displayName: "Alice",
      worldId: "world_ext_1",
      gameKey: "COSMIC_ORBS",
      score: 420,
      durationSeconds: 25,
      createdAt: now,
    })
  );
  await assertFails(
    bobDb.collection("mini_game_scores").doc("score_cheated").set({
      userId: BOB_UID,
      displayName: "Bob",
      worldId: "world_ext_1",
      gameKey: "COSMIC_ORBS",
      score: 9999999,
      durationSeconds: 25,
      createdAt: now,
    })
  );
  await assertFails(aliceDb.collection("mini_game_scores").doc("score_1").update({ score: 999 }));
  await assertSucceeds(bobDb.collection("mini_game_scores").get());

  // event_rsvps: deterministic eventId_uid + owner update
  await assertSucceeds(
    aliceDb.collection("event_rsvps").doc(`ev_1_${ALICE_UID}`).set({
      eventId: "ev_1",
      userId: ALICE_UID,
      displayName: "Alice",
      status: "GOING",
      updatedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("event_rsvps").doc(`ev_1_${ALICE_UID}`).update({
      status: "LEFT",
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    aliceDb.collection("event_rsvps").doc(`ev_1_${ALICE_UID}`).update({
      status: "CHECKED_IN",
      updatedAt: pastDate(400),
    })
  );

  // event_room_messages: immutable, sender scoped
  await assertSucceeds(
    aliceDb.collection("event_room_messages").doc("em_1").set({
      eventId: "ev_1",
      senderId: ALICE_UID,
      senderName: "Alice",
      body: "Hello from the live summit!",
      createdAt: now,
    })
  );
  await assertFails(
    bobDb.collection("event_room_messages").doc("em_spoof").set({
      eventId: "ev_1",
      senderId: ALICE_UID,
      senderName: "Fake",
      body: "Spoofed!",
      createdAt: now,
    })
  );
  await assertFails(aliceDb.collection("event_room_messages").doc("em_1").update({ body: "Edited" }));
  await assertSucceeds(bobDb.collection("event_room_messages").get());
});

test("Expansion: order_requests and owned_items enforce zero-trust billing and Finance fulfillment", async () => {
  await seedAdminRole(FINANCE_UID, "FINANCE_ADMIN", "finance@vyora.test");
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const financeDb = testEnv.authenticatedContext(FINANCE_UID).firestore();
  const now = pastDate();

  // Normal user can create PENDING_VERIFICATION order only
  await assertFails(
    aliceDb.collection("order_requests").doc("ord_forged").set({
      userId: ALICE_UID,
      userDisplayName: "Alice",
      kind: "CREDITS",
      itemId: "pack_3000",
      itemTitle: "3,000 Star Credits",
      itemCategory: "Credits",
      priceCredits: 0,
      amountCents: 1299,
      currency: "USD",
      status: "FULFILLED",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("order_requests").doc("ord_1").set({
      userId: ALICE_UID,
      userDisplayName: "Alice",
      kind: "MARKETPLACE",
      itemId: "item_jacket",
      itemTitle: "Nebula Jacket",
      itemCategory: "Wearable",
      priceCredits: 250,
      amountCents: 0,
      currency: "USD",
      status: "PENDING_VERIFICATION",
      createdAt: now,
      updatedAt: now,
    })
  );
  // Cross-user read blocked; owner cannot self-fulfill
  await assertFails(bobDb.collection("order_requests").doc("ord_1").get());
  await assertFails(
    aliceDb.collection("order_requests").doc("ord_1").update({
      status: "FULFILLED",
      updatedAt: pastDate(500),
    })
  );
  // Finance Admin fulfills order & grants owned_items
  await assertSucceeds(
    financeDb.collection("order_requests").doc("ord_1").update({
      status: "FULFILLED",
      fulfillmentNote: "Verified",
      updatedAt: pastDate(400),
    })
  );
  await assertSucceeds(
    financeDb.collection("owned_items").doc(`${ALICE_UID}_item_jacket`).set({
      userId: ALICE_UID,
      itemId: "item_jacket",
      title: "Nebula Jacket",
      category: "Wearable",
      priceCredits: 250,
      equipped: false,
      acquiredAt: now,
    })
  );

  // User CAN claim free (priceCredits == 0) item directly, CANNOT claim paid item
  await assertSucceeds(
    aliceDb.collection("owned_items").doc(`${ALICE_UID}_item_free`).set({
      userId: ALICE_UID,
      itemId: "item_free",
      title: "Starter Emblem",
      category: "Badge",
      priceCredits: 0,
      equipped: false,
      acquiredAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("owned_items").doc(`${ALICE_UID}_item_paid_hack`).set({
      userId: ALICE_UID,
      itemId: "item_paid_hack",
      title: "Expensive Wing",
      category: "Wearable",
      priceCredits: 500,
      equipped: false,
      acquiredAt: now,
    })
  );
  // Owner can toggle equipped only
  await assertSucceeds(
    aliceDb.collection("owned_items").doc(`${ALICE_UID}_item_free`).update({
      equipped: true,
    })
  );
  await assertFails(
    aliceDb.collection("owned_items").doc(`${ALICE_UID}_item_free`).update({
      title: "Tampered",
    })
  );
});

test("Chunked media, device registration, world_positions, and Finance Admin fulfillment rules hold", async () => {
  await seedAdminRole(FINANCE_UID, "FINANCE_ADMIN", "finance@vyora.test");
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const financeDb = testEnv.authenticatedContext(FINANCE_UID).firestore();
  const now = pastDate();

  // Chunked media header with empty dataBase64 and chunkCount = 2 succeeds
  await assertSucceeds(
    aliceDb.collection("media_assets").doc("asset_chunked_1").set({
      ownerId: ALICE_UID,
      scope: "FEED",
      mimeType: "image/jpeg",
      dataBase64: "",
      chunkCount: 2,
      byteSize: 320000,
      durationMs: 0,
      createdAt: now,
    })
  );
  // Deterministic chunk ID enforced; immutable after create
  await assertSucceeds(
    aliceDb.collection("media_chunks").doc("asset_chunked_1_0").set({
      assetId: "asset_chunked_1",
      index: 0,
      ownerId: ALICE_UID,
      dataBase64: "AAAA",
      createdAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("media_chunks").doc("wrong_chunk_id").set({
      assetId: "asset_chunked_1",
      index: 1,
      ownerId: ALICE_UID,
      dataBase64: "BBBB",
      createdAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("media_chunks").doc("asset_chunked_1_0").update({ dataBase64: "CCCC" })
  );
  await assertSucceeds(bobDb.collection("media_chunks").doc("asset_chunked_1_0").get());

  // Device registration strictly owner-scoped
  const aliceDeviceId = `${ALICE_UID}_abc123`;
  await assertSucceeds(
    aliceDb.collection("user_devices").doc(aliceDeviceId).set({
      userId: ALICE_UID,
      notificationsEnabled: true,
      platform: "ANDROID",
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("user_devices").doc(aliceDeviceId).get());
  await assertFails(
    bobDb.collection("user_devices").doc(`${ALICE_UID}_spoof`).set({
      userId: BOB_UID,
      notificationsEnabled: true,
      platform: "ANDROID",
      updatedAt: now,
    })
  );

  // World positions (2.5D multiplayer): deterministic worldId_userId, bounded coords 0..1
  const posId = `world_alpha_${ALICE_UID}`;
  await assertSucceeds(
    aliceDb.collection("world_positions").doc(posId).set({
      worldId: "world_alpha",
      userId: ALICE_UID,
      displayName: "Alice",
      archetype: "Explorer",
      x: 0.45,
      y: 0.62,
      accentHex: "#22D3EE",
      emote: "👋",
      updatedAt: now,
    })
  );
  await assertSucceeds(bobDb.collection("world_positions").doc(posId).get());
  await assertFails(bobDb.collection("world_positions").doc(posId).update({ x: 0.1, updatedAt: pastDate(500) }));
  await assertFails(
    aliceDb.collection("world_positions").doc(posId).update({ x: 1.5, updatedAt: pastDate(500) })
  );

  // Order request accepts optional paymentRef
  await assertSucceeds(
    aliceDb.collection("order_requests").doc("ord_ref_1").set({
      userId: ALICE_UID,
      userDisplayName: "Alice",
      kind: "CREDITS",
      itemId: "pack_500",
      itemTitle: "500 Star Credits",
      itemCategory: "Credits",
      priceCredits: 500,
      amountCents: 299,
      currency: "USD",
      status: "PENDING_VERIFICATION",
      paymentRef: "TXN-12345",
      fulfillmentNote: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Seed user doc so Finance Admin can fulfill credits & membershipTier ONLY (not status/email)
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      profileCompleted: true,
      membershipTier: "FREE",
      creditsBalance: 100,
      status: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    });
  });

  await assertSucceeds(financeDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(
    financeDb.collection("users").doc(ALICE_UID).update({
      creditsBalance: 600,
      updatedAt: pastDate(400),
    })
  );
  await assertFails(
    financeDb.collection("users").doc(ALICE_UID).update({
      status: "SUSPENDED",
      updatedAt: pastDate(300),
    })
  );
  // Finance Admin can dispatch MARKETPLACE/MEMBERSHIP fulfillment notifications
  await assertSucceeds(
    financeDb.collection("notifications").doc("notif_fin_1").set({
      userId: ALICE_UID,
      title: "Order Fulfilled",
      body: "500 Star Credits added.",
      category: "MARKETPLACE",
      read: false,
      createdAt: now,
      updatedAt: now,
    })
  );
});


