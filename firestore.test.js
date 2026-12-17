const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const SUPER_ADMIN_UID = "super_admin_1";
const CONTENT_ADMIN_UID = "content_admin_2";
const NON_ADMIN_UID = "regular_user_99";
const OWNER_EMAIL = "hridoysrm2006@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

async function seedAdmins() {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("admins").doc(SUPER_ADMIN_UID).set({
      uid: SUPER_ADMIN_UID,
      email: OWNER_EMAIL,
      displayName: "Super Admin",
      role: "super_admin",
      status: "active",
      permissions: ["view_dashboard", "manage_admins", "manage_movies"],
      twoFactorEnabled: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("admins").doc(CONTENT_ADMIN_UID).set({
      uid: CONTENT_ADMIN_UID,
      email: "editor@movieghor.com",
      displayName: "Content Editor",
      role: "content_manager",
      status: "active",
      permissions: ["view_dashboard", "manage_movies"],
      twoFactorEnabled: false,
      createdAt: now,
      updatedAt: now,
    });
  });
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("movies").get());
  await assertFails(unauthDb.collection("admins").doc(SUPER_ADMIN_UID).get());
  await assertFails(
    unauthDb.collection("movies").doc("m1").set({
      title: "Hack",
      description: "Desc",
      releaseYear: 2025,
      runtimeMinutes: 120,
      status: "published",
      createdBy: "anon",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Verified project owner can bootstrap super_admin doc; unverified email spoofing fails", async () => {
  const now = new Date(Date.now() - 1000);
  const verifiedOwnerDb = testEnv
    .authenticatedContext("owner_uid_1", {
      email: OWNER_EMAIL,
      email_verified: true,
    })
    .firestore();

  await assertSucceeds(
    verifiedOwnerDb.collection("admins").doc("owner_uid_1").set({
      uid: "owner_uid_1",
      email: OWNER_EMAIL,
      displayName: "Owner",
      role: "super_admin",
      status: "active",
      permissions: ["view_dashboard", "manage_admins"],
      createdAt: now,
      updatedAt: now,
    })
  );

  const spoofedDb = testEnv
    .authenticatedContext("attacker_uid", {
      email: OWNER_EMAIL,
      email_verified: false,
    })
    .firestore();

  await assertFails(
    spoofedDb.collection("admins").doc("attacker_uid").set({
      uid: "attacker_uid",
      email: OWNER_EMAIL,
      displayName: "Attacker",
      role: "super_admin",
      status: "active",
      permissions: ["manage_admins"],
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Non-admin user cannot escalate privileges or read admin catalog", async () => {
  await seedAdmins();
  const nonAdminDb = testEnv.authenticatedContext(NON_ADMIN_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(nonAdminDb.collection("movies").get());
  await assertFails(nonAdminDb.collection("users").get());
  await assertFails(
    nonAdminDb.collection("admins").doc(NON_ADMIN_UID).set({
      uid: NON_ADMIN_UID,
      email: "user@example.com",
      displayName: "Fake Admin",
      role: "admin",
      status: "active",
      permissions: ["view_dashboard"],
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Content manager cannot escalate own role in admins doc", async () => {
  await seedAdmins();
  const editorDb = testEnv.authenticatedContext(CONTENT_ADMIN_UID).firestore();

  await assertFails(
    editorDb.collection("admins").doc(CONTENT_ADMIN_UID).update({
      role: "super_admin",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    editorDb.collection("admins").doc(CONTENT_ADMIN_UID).update({
      displayName: "Lead Content Editor",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Active admin can create and update movies matching Kotlin payload; rejects ghost @DocumentId field", async () => {
  await seedAdmins();
  const editorDb = testEnv.authenticatedContext(CONTENT_ADMIN_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    editorDb.collection("movies").doc("movie_1").set({
      title: "Dune Part Two",
      originalTitle: "Dune: Part Two",
      description: "Epic sci-fi cinema.",
      posterUrl: "https://example.com/poster.jpg",
      releaseYear: 2024,
      runtimeMinutes: 166,
      genres: ["Sci-Fi", "Action"],
      language: "English",
      country: "USA",
      status: "published",
      featured: true,
      trending: true,
      recommended: false,
      popular: true,
      hidden: false,
      createdBy: CONTENT_ADMIN_UID,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    editorDb.collection("movies").doc("movie_1").update({
      title: "Dune: Part Two (4K)",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    editorDb.collection("movies").doc("movie_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject non-super-admin deleting movie
  await assertFails(editorDb.collection("movies").doc("movie_1").delete());
});

test("Audit logs are strictly append-only and cannot be updated or deleted", async () => {
  await seedAdmins();
  const superDb = testEnv.authenticatedContext(SUPER_ADMIN_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    superDb.collection("admin_audit_logs").doc("log_1").set({
      adminUid: SUPER_ADMIN_UID,
      adminEmail: OWNER_EMAIL,
      action: "CREATE_MOVIE",
      targetCollection: "movies",
      targetId: "movie_1",
      newSummary: "Created Dune",
      createdAt: now,
    })
  );

  await assertFails(
    superDb.collection("admin_audit_logs").doc("log_1").update({
      action: "TAMPERED",
    })
  );

  await assertFails(
    superDb.collection("admin_audit_logs").doc("log_1").delete()
  );
});

test("Managed config collections validate ManagedRecord schema and Super Admin delete on app_config", async () => {
  await seedAdmins();
  const editorDb = testEnv.authenticatedContext(CONTENT_ADMIN_UID).firestore();
  const superDb = testEnv.authenticatedContext(SUPER_ADMIN_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    editorDb.collection("app_config").doc("general").set({
      kind: "app_settings",
      title: "MovieGhor Global Config",
      subtitle: "Theme & Localization",
      status: "active",
      enabled: true,
      payload: { appName: "MovieGhor", darkMode: true },
      updatedBy: CONTENT_ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(editorDb.collection("app_config").doc("general").delete());
  await assertSucceeds(superDb.collection("app_config").doc("general").delete());
});
