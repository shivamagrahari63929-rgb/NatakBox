const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const SUPER_ADMIN_UID = "super_admin_001";
const ADMIN_UID = "admin_002";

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

test("Unauthenticated user: denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("movies").where("status", "==", "PUBLISHED").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("movies").doc("m1").set({
      title: "Hack",
      description: "Desc",
      posterUrl: "",
      backdropUrl: "",
      streamUrl: "https://example.com/a.m3u8",
      releaseYear: 2026,
      language: "Hindi",
      genre: "Action",
      durationMinutes: 120,
      ageRating: "UA 13+",
      featured: false,
      trending: false,
      premiumOnly: false,
      status: "PUBLISHED",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("User profile: self creation/update allowed, privilege & subscription escalation blocked, PII protected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();

  const now = pastDate(10000);

  // Escalation attempt on create must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      role: "ADMIN",
      preferredLanguage: "en",
      subscriptionStatus: "FREE",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      role: "USER",
      preferredLanguage: "en",
      subscriptionStatus: "PREMIUM_YEARLY",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid profile create
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      role: "USER",
      preferredLanguage: "en",
      subscriptionStatus: "FREE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Allowed profile update (displayName & language)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Verma",
      preferredLanguage: "hi",
      updatedAt: pastDate(1000),
    })
  );

  // Blocked role / subscription update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "SUPER_ADMIN",
      updatedAt: pastDate(500),
    })
  );

  // Cross-user PII read & list blocked
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
});

test("User watchHistory & watchlist: owner CRUD works; cross-user & manual subscription writes blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(8000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchHistory").doc("movie_1").set({
      userId: ALICE_UID,
      contentId: "movie_1",
      contentType: "MOVIE",
      title: "Monsoon Noir",
      posterUrl: "https://example.com/p.jpg",
      progressSeconds: 120,
      durationSeconds: 5400,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchHistory").doc("movie_1").update({
      progressSeconds: 450,
      updatedAt: pastDate(1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchHistory").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchlist").doc("movie_1").set({
      userId: ALICE_UID,
      contentId: "movie_1",
      contentType: "MOVIE",
      title: "Monsoon Noir",
      posterUrl: "https://example.com/p.jpg",
      genre: "Thriller",
      releaseYear: 2026,
      premiumOnly: false,
      createdAt: created,
    })
  );

  // Cross-user access denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("watchHistory").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("watchlist").get());

  // User cannot forge subscriptions or payments
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("subscriptions").doc("sub_1").set({
      userId: ALICE_UID,
      planId: "PREMIUM_YEARLY",
      provider: "GOOGLE_PLAY",
      status: "ACTIVE",
      startDate: created,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Email spoofing test: unverified super admin email rejected", async () => {
  const spoofedDb = testEnv.authenticatedContext("spoof_uid", {
    email: "shivamagrahari63929@gmail.com",
    email_verified: false,
  }).firestore();

  await assertFails(
    spoofedDb.collection("movies").doc("m_spoof").set({
      title: "Spoofed Movie",
      description: "Should fail",
      posterUrl: "",
      backdropUrl: "",
      streamUrl: "https://example.com/stream.m3u8",
      releaseYear: 2026,
      language: "Hindi",
      genre: "Action",
      durationMinutes: 110,
      ageRating: "U",
      featured: false,
      trending: false,
      premiumOnly: false,
      status: "PUBLISHED",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Super Admin & Admin: content publishing, RBAC delegation, and user query alignment", async () => {
  const superAdminDb = testEnv.authenticatedContext(SUPER_ADMIN_UID, {
    email: "shivamagrahari63929@gmail.com",
    email_verified: true,
  }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "editor@natakbox.com",
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  const created = pastDate(10000);

  // Super Admin grants ADMIN role to ADMIN_UID
  await assertSucceeds(
    superAdminDb.collection("admins").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      email: "editor@natakbox.com",
      displayName: "Content Editor",
      role: "ADMIN",
      grantedByUid: SUPER_ADMIN_UID,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Regular Admin cannot grant admin roles or update appSettings
  await assertFails(
    adminDb.collection("admins").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice",
      role: "ADMIN",
      grantedByUid: ADMIN_UID,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Admin creates published and draft movies + series + episode
  await assertSucceeds(
    adminDb.collection("movies").doc("movie_pub").set({
      title: "Midnight in Mumbai",
      originalTitle: "Mumbai Raat",
      description: "A gripping neo-noir crime drama.",
      posterUrl: "https://example.com/poster.jpg",
      backdropUrl: "https://example.com/backdrop.jpg",
      streamUrl: "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
      releaseYear: 2026,
      language: "Hindi",
      genre: "Thriller",
      durationMinutes: 128,
      ageRating: "UA 16+",
      director: "R. Sharma",
      cast: ["Aarav Mehta", "Nisha Kapoor"],
      featured: true,
      trending: true,
      premiumOnly: false,
      rating: 8.6,
      viewCount: 0,
      status: "PUBLISHED",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    adminDb.collection("series").doc("series_1").set({
      title: "Darbar Chronicles",
      description: "Royal court intrigue.",
      posterUrl: "https://example.com/sp.jpg",
      backdropUrl: "https://example.com/sb.jpg",
      genre: "Drama",
      language: "Hindi",
      releaseYear: 2026,
      ageRating: "UA 13+",
      totalSeasons: 1,
      featured: true,
      trending: true,
      premiumOnly: true,
      rating: 9.1,
      status: "PUBLISHED",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    adminDb.collection("episodes").doc("ep_1").set({
      seriesId: "series_1",
      seasonNumber: 1,
      episodeNumber: 1,
      title: "The Crown Shadow",
      description: "Episode 1 premiere.",
      thumbnailUrl: "https://example.com/ep1.jpg",
      streamUrl: "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
      durationMinutes: 46,
      releaseDate: "2026-11-01",
      status: "PUBLISHED",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Normal user aligned query succeeds; unfiltered query fails; write fails
  await assertSucceeds(aliceDb.collection("movies").where("status", "==", "PUBLISHED").get());
  await assertFails(aliceDb.collection("movies").get());
  await assertFails(
    aliceDb.collection("movies").doc("movie_pub").update({ title: "Tampered", updatedAt: pastDate(500) })
  );
  await assertSucceeds(
    aliceDb.collection("episodes").where("seriesId", "==", "series_1").where("status", "==", "PUBLISHED").get()
  );
});
