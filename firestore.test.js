const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_A = "owner_a_uid";
const OWNER_B = "owner_b_uid";
const SHOP_A = "shop_owner_a";
const SLUG_A = "maktabat-alnoor";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validShopPayload(ownerId, slug, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    ownerId,
    slug,
    name: "مكتبة النور الجامعية",
    phone: "07701234567",
    location: "كلية الهندسة - الطابق الأرضي",
    workingHours: "08:00 ص - 06:00 م",
    acceptingOrders: true,
    priceBwSingle: 50,
    priceBwDouble: 75,
    priceColorSingle: 150,
    priceColorDouble: 250,
    priceBinding: 1000,
    nextOrderNumber: 1,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validOrderPayload(shopId, ownerId, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  const expires = new Date(Date.now() + 7 * 24 * 60 * 60 * 1000);
  return {
    shopId,
    ownerId,
    orderNumber: 27,
    customerName: "علي حسين",
    customerPhone: "07719998888",
    fileName: "محاضرة_الفيزياء.pdf",
    fileUrl: "https://storage.example.com/files/lecture.pdf",
    fileType: "pdf",
    fileSizeBytes: 2450000,
    pageCount: 24,
    colorMode: "bw",
    duplexMode: "double",
    copies: 2,
    binding: true,
    pageRange: "1-24",
    notes: "تغليف سلكي",
    totalPrice: 4600,
    status: "received",
    createdAt: now,
    updatedAt: now,
    expiresAt: expires,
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

test("Unauthenticated users cannot list shops or read private orders", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("shops").get());
  await assertFails(unauthDb.collection("shops").doc(SHOP_A).get());
  await assertFails(unauthDb.collection("shops").doc(SHOP_A).collection("orders").get());
  await assertFails(unauthDb.collection("shops").doc(SHOP_A).collection("orders").doc("order_1").get());
});

test("Shop owner can create, read, update, and list only their own shop", async () => {
  const dbA = testEnv.authenticatedContext(OWNER_A).firestore();
  const dbB = testEnv.authenticatedContext(OWNER_B).firestore();

  await assertSucceeds(dbA.collection("shops").doc(SHOP_A).set(validShopPayload(OWNER_A, SLUG_A)));
  await assertSucceeds(dbA.collection("shops").where("ownerId", "==", OWNER_A).get());
  await assertSucceeds(
    dbA.collection("shops").doc(SHOP_A).update({
      acceptingOrders: false,
      priceBwSingle: 60,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-owner isolation
  await assertFails(dbB.collection("shops").doc(SHOP_A).get());
  await assertFails(dbB.collection("shops").doc(SHOP_A).update({ acceptingOrders: true, updatedAt: new Date(Date.now() - 500) }));
  // Unfiltered list fails
  await assertFails(dbA.collection("shops").get());
  // Ghost field injection fails
  await assertFails(
    dbA.collection("shops").doc("shop_ghost").set(validShopPayload(OWNER_A, "ghost-slug", { isAdmin: true }))
  );
});

test("Customer can submit order when shop accepts orders, track non-PII status, and cannot read private orders", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("shops").doc(SHOP_A).set(validShopPayload(OWNER_A, SLUG_A));
  });

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const orderId = "order_27_abcxyz";

  await assertSucceeds(
    unauthDb.collection("shops").doc(SHOP_A).collection("orders").doc(orderId).set(validOrderPayload(SHOP_A, OWNER_A))
  );
  await assertSucceeds(
    unauthDb.collection("shops").doc(SHOP_A).collection("orders").doc("order_excel_28").set(
      validOrderPayload(SHOP_A, OWNER_A, { orderNumber: 28, fileName: "جدول_الدرجات.xlsx", fileType: "excel" })
    )
  );
  await assertSucceeds(
    unauthDb.collection("shops").doc(SHOP_A).collection("orders").doc("order_ppt_29").set(
      validOrderPayload(SHOP_A, OWNER_A, { orderNumber: 29, fileName: "عرض_التخرج.pptx", fileType: "ppt" })
    )
  );
  await assertSucceeds(
    unauthDb.collection("shops").doc(SHOP_A).collection("orders").doc("order_other_30").set(
      validOrderPayload(SHOP_A, OWNER_A, { orderNumber: 30, fileName: "ملف_تصميم.cdr", fileType: "other" })
    )
  );
  await assertSucceeds(
    unauthDb.collection("shops").doc(SHOP_A).collection("order_status").doc(orderId).set({
      shopId: SHOP_A,
      ownerId: OWNER_A,
      orderNumber: 27,
      fileName: "محاضرة_الفيزياء.pdf",
      totalPrice: 4600,
      status: "received",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Customer can get their own public status doc, cannot list order_status, cannot read private orders doc
  await assertSucceeds(unauthDb.collection("shops").doc(SHOP_A).collection("order_status").doc(orderId).get());
  await assertFails(unauthDb.collection("shops").doc(SHOP_A).collection("order_status").get());
  await assertFails(unauthDb.collection("shops").doc(SHOP_A).collection("orders").doc(orderId).get());
});

test("Shop owner updates order status through lifecycle and terminal picked_up locks further edits", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("shops").doc(SHOP_A).set(validShopPayload(OWNER_A, SLUG_A));
    await ctx.firestore().collection("shops").doc(SHOP_A).collection("orders").doc("ord_1").set(validOrderPayload(SHOP_A, OWNER_A));
  });

  const dbA = testEnv.authenticatedContext(OWNER_A).firestore();
  const dbB = testEnv.authenticatedContext(OWNER_B).firestore();

  await assertSucceeds(dbA.collection("shops").doc(SHOP_A).collection("orders").where("ownerId", "==", OWNER_A).get());
  await assertFails(dbB.collection("shops").doc(SHOP_A).collection("orders").where("ownerId", "==", OWNER_A).get());
  await assertFails(dbB.collection("shops").doc(SHOP_A).collection("orders").get());

  await assertSucceeds(
    dbA.collection("shops").doc(SHOP_A).collection("orders").doc("ord_1").update({
      status: "printing",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    dbA.collection("shops").doc(SHOP_A).collection("orders").doc("ord_1").update({
      status: "picked_up",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Terminal lock check
  await assertFails(
    dbA.collection("shops").doc(SHOP_A).collection("orders").doc("ord_1").update({
      status: "ready",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Customer can atomically increment sequential order number on shop_slugs and owner can reset orders & sequence", async () => {
  const dbA = testEnv.authenticatedContext(OWNER_A).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(dbA.collection("shops").doc(SHOP_A).set(validShopPayload(OWNER_A, SLUG_A)));
  await assertSucceeds(
    dbA.collection("shop_slugs").doc(SLUG_A).set({
      shopId: SHOP_A,
      ownerId: OWNER_A,
      slug: SLUG_A,
      name: "مكتبة النور الجامعية",
      location: "كلية الهندسة - الطابق الأرضي",
      workingHours: "08:00 ص - 06:00 م",
      acceptingOrders: true,
      priceBwSingle: 50,
      priceBwDouble: 75,
      priceColorSingle: 150,
      priceColorDouble: 250,
      priceBinding: 1000,
      nextOrderNumber: 1,
      updatedAt: now,
    })
  );

  // Customer increments 1 -> 2
  await assertSucceeds(
    unauthDb.collection("shop_slugs").doc(SLUG_A).update({
      nextOrderNumber: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Customer cannot jump or reset sequence
  await assertFails(
    unauthDb.collection("shop_slugs").doc(SLUG_A).update({
      nextOrderNumber: 5,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    unauthDb.collection("shop_slugs").doc(SLUG_A).update({
      nextOrderNumber: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Customer cannot alter pricing alongside sequence update
  await assertFails(
    unauthDb.collection("shop_slugs").doc(SLUG_A).update({
      nextOrderNumber: 3,
      priceBwSingle: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Owner resets orders & sequence back to 1
  await assertSucceeds(
    dbA.collection("shops").doc(SHOP_A).collection("orders").doc("ord_seq_1").set(
      validOrderPayload(SHOP_A, OWNER_A, { orderNumber: 1 })
    )
  );
  await assertSucceeds(dbA.collection("shops").doc(SHOP_A).collection("orders").doc("ord_seq_1").delete());
  await assertSucceeds(
    dbA.collection("shops").doc(SHOP_A).update({
      nextOrderNumber: 1,
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertSucceeds(
    dbA.collection("shop_slugs").doc(SLUG_A).update({
      nextOrderNumber: 1,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Closed shop blocks customer increment
  await assertSucceeds(
    dbA.collection("shop_slugs").doc(SLUG_A).update({
      acceptingOrders: false,
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(
    unauthDb.collection("shop_slugs").doc(SLUG_A).update({
      nextOrderNumber: 2,
      updatedAt: new Date(Date.now() - 50),
    })
  );
});

test("Shop owner can atomically create shop and shop_slugs in a single WriteBatch", async () => {
  const dbA = testEnv.authenticatedContext(OWNER_A).firestore();
  const dbB = testEnv.authenticatedContext(OWNER_B).firestore();
  const now = new Date(Date.now() - 2000);
  const batchShopId = "shop_owner_a_batch";
  const batchSlug = "alnoor-batch";

  const batch = dbA.batch();
  batch.set(dbA.collection("shops").doc(batchShopId), validShopPayload(OWNER_A, batchSlug, { createdAt: now, updatedAt: now }));
  batch.set(dbA.collection("shop_slugs").doc(batchSlug), {
    shopId: batchShopId,
    ownerId: OWNER_A,
    slug: batchSlug,
    name: "مكتبة النور الجامعية",
    location: "كلية الهندسة - الطابق الأرضي",
    workingHours: "08:00 ص - 06:00 م",
    acceptingOrders: true,
    priceBwSingle: 50,
    priceBwDouble: 75,
    priceColorSingle: 150,
    priceColorDouble: 250,
    priceBinding: 1000,
    nextOrderNumber: 1,
    updatedAt: now,
  });
  await assertSucceeds(batch.commit());

  // Cross-owner cannot hijack existing slug
  const hijackBatch = dbB.batch();
  hijackBatch.set(dbB.collection("shops").doc("shop_owner_b"), validShopPayload(OWNER_B, batchSlug, { createdAt: now, updatedAt: now }));
  hijackBatch.set(dbB.collection("shop_slugs").doc(batchSlug), {
    shopId: "shop_owner_b",
    ownerId: OWNER_B,
    slug: batchSlug,
    name: "مكتبة أخرى",
    location: "الجامعة",
    workingHours: "08:00 ص - 06:00 م",
    acceptingOrders: true,
    priceBwSingle: 50,
    priceBwDouble: 75,
    priceColorSingle: 150,
    priceColorDouble: 250,
    priceBinding: 1000,
    nextOrderNumber: 1,
    updatedAt: now,
  });
  await assertFails(hijackBatch.commit());
});

test("Shop owner can save currency and compressed base64 logoUrl and edit shop profile", async () => {
  const dbA = testEnv.authenticatedContext(OWNER_A).firestore();
  const now = new Date(Date.now() - 2000);
  const sampleDataUrl = "data:image/jpeg;base64," + "A".repeat(4000);

  const batch = dbA.batch();
  batch.set(
    dbA.collection("shops").doc(SHOP_A),
    validShopPayload(OWNER_A, SLUG_A, { currency: "د.ع", logoUrl: sampleDataUrl, createdAt: now, updatedAt: now })
  );
  batch.set(dbA.collection("shop_slugs").doc(SLUG_A), {
    shopId: SHOP_A,
    ownerId: OWNER_A,
    slug: SLUG_A,
    name: "مكتبة النور الجامعية",
    location: "كلية الهندسة - الطابق الأرضي",
    currency: "د.ع",
    logoUrl: sampleDataUrl,
    workingHours: "08:00 ص - 06:00 م",
    acceptingOrders: true,
    priceBwSingle: 50,
    priceBwDouble: 75,
    priceColorSingle: 150,
    priceColorDouble: 250,
    priceBinding: 1000,
    nextOrderNumber: 1,
    updatedAt: now,
  });
  await assertSucceeds(batch.commit());

  await assertSucceeds(
    dbA.collection("shops").doc(SHOP_A).update({
      name: "مكتبة البركة",
      phone: "07746088000",
      location: "قرب كلية الهندسة",
      currency: "$",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    dbA.collection("shop_slugs").doc(SLUG_A).update({
      name: "مكتبة البركة",
      location: "قرب كلية الهندسة",
      currency: "$",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
