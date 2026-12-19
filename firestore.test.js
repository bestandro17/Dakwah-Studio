const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_dakwah_01";
const BOB_UID = "bob_dakwah_02";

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

test("Unauthenticated users cannot read or write brand_kit or drafts", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("drafts").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("brand_kit")
      .doc("profile")
      .set({
        userId: ALICE_UID,
        studioName: "Hack Studio",
        accountHandle: "@hack",
        tagline: "Bad",
        defaultTone: "HANGAT",
        defaultCta: "Follow",
        createdAt: past,
        updatedAt: past,
      })
  );
});

test("Owner can create and update brand_kit profile; ghost fields and invalid IDs fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  const profileRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("brand_kit")
    .doc("profile");

  await assertSucceeds(
    profileRef.set({
      userId: ALICE_UID,
      studioName: "Cahaya Hati Studio",
      accountHandle: "@cahayahati.id",
      tagline: "Pengingat lembut setiap hari",
      defaultTone: "HANGAT",
      defaultCta: "Simpan & bagikan jika bermanfaat",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    profileRef.update({
      studioName: "Cahaya Hati Digital",
      defaultTone: "STORYTELLING",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    profileRef.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    profileRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject wrong doc ID
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("brand_kit")
      .doc("other")
      .set({
        userId: ALICE_UID,
        studioName: "Wrong ID",
        accountHandle: "@wrong",
        tagline: "",
        defaultTone: "HANGAT",
        defaultCta: "",
        createdAt: created,
        updatedAt: created,
      })
  );
});

test("Owner can create, list, toggle favorite, update, and delete drafts; cross-user access denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 8000);

  // Empty subcollection list succeeds for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("drafts").get()
  );

  const draftRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("drafts")
    .doc("draft_101");

  await assertSucceeds(
    draftRef.set({
      userId: ALICE_UID,
      draftType: "SCRIPT",
      title: "Cara Menjaga Hati Saat Lelah",
      category: "Muhasabah",
      framework: "PAS",
      content: "Slide 1: Pernah merasa lelah padahal sudah berusaha?",
      promptSummary: "Topik muhasabah harian",
      favorite: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Toggle favorite partial update
  await assertSucceeds(
    draftRef.update({
      favorite: true,
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Cross-user read & write denied
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("drafts")
      .doc("draft_101")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("drafts")
      .doc("draft_101")
      .update({ favorite: false, updatedAt: new Date(Date.now() - 1000) })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("drafts")
      .doc("draft_future")
      .set({
        userId: ALICE_UID,
        draftType: "IDEA",
        title: "Future Draft",
        category: "Storytelling",
        framework: "Hijriyah",
        content: "Invalid future time",
        promptSummary: "",
        favorite: false,
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
  );

  // Reject storing DocumentId 'id' inside payload
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("drafts")
      .doc("draft_with_id")
      .set({
        id: "draft_with_id",
        userId: ALICE_UID,
        draftType: "IDEA",
        title: "Invalid ID key",
        category: "Storytelling",
        framework: "Hijriyah",
        content: "Must fail",
        promptSummary: "",
        favorite: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(draftRef.delete());
});
