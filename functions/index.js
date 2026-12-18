const { onDocumentCreated, onDocumentUpdated } = require("firebase-functions/v2/firestore");
const { onSchedule } = require("firebase-functions/v2/scheduler");
const admin = require("firebase-admin");

admin.initializeApp();

const DATABASE_ID = "ai-studio-android-6ee1e7e2-4410-44ea-aed7-218242cfde49";

function db() {
  return admin.firestore(DATABASE_ID);
}

// 1. Atomic order number + push notification to shop owner on new order
exports.onNewPrintOrder = onDocumentCreated(
  { document: "shops/{shopId}/orders/{orderId}", database: DATABASE_ID },
  async (event) => {
    const snap = event.data;
    if (!snap) return;
    const order = snap.data();
    const { shopId, orderId } = event.params;

    const shopRef = db().collection("shops").doc(shopId);
    let assignedNumber = Number(order.orderNumber) || 1;
    await db().runTransaction(async (tx) => {
      const shopSnap = await tx.get(shopRef);
      if (!shopSnap.exists) return;
      const shopData = shopSnap.data();
      const shopNext = Number(shopData.nextOrderNumber) || 1;
      if (!order.orderNumber || Number(order.orderNumber) < 1) {
        assignedNumber = shopNext;
        tx.update(snap.ref, { orderNumber: assignedNumber });
        tx.set(
          shopRef.collection("order_status").doc(orderId),
          {
            shopId,
            ownerId: shopData.ownerId,
            orderNumber: assignedNumber,
            fileName: order.fileName,
            totalPrice: order.totalPrice,
            status: order.status,
            updatedAt: admin.firestore.FieldValue.serverTimestamp(),
          },
          { merge: true }
        );
      }
      if (shopNext <= assignedNumber) {
        tx.update(shopRef, {
          nextOrderNumber: assignedNumber + 1,
          updatedAt: admin.firestore.FieldValue.serverTimestamp(),
        });
      }
    });

    // Notify shopkeeper topic if subscribed via FCM
    await admin.messaging().send({
      topic: `shop_${shopId}`,
      notification: {
        title: `طلب طباعة جديد #${assignedNumber}`,
        body: `${order.customerName} • ${order.fileName} (${order.pageCount} صفحة)`,
      },
      data: { shopId, orderId, orderNumber: String(assignedNumber) },
    }).catch(() => {});
  }
);

// 2. Notify customer topic when order becomes ready
exports.onOrderStatusUpdated = onDocumentUpdated(
  { document: "shops/{shopId}/orders/{orderId}", database: DATABASE_ID },
  async (event) => {
    const before = event.data.before.data();
    const after = event.data.after.data();
    if (before.status === after.status) return;
    if (after.status === "ready") {
      await admin.messaging().send({
        topic: `order_${event.params.orderId}`,
        notification: {
          title: `طلبك #${after.orderNumber} جاهز للاستلام!`,
          body: `يمكنك الآن استلام ${after.fileName} من المكتبة.`,
        },
      }).catch(() => {});
    }
  }
);

// 3. Delete customer uploaded files & expired orders automatically after 7 days
exports.cleanupExpiredOrders = onSchedule("every 24 hours", async () => {
  const now = admin.firestore.Timestamp.now();
  const bucket = admin.storage().bucket();

  const expiredSnap = await db()
    .collectionGroup("orders")
    .where("expiresAt", "<=", now)
    .limit(200)
    .get();

  const batch = db().batch();
  for (const docSnap of expiredSnap.docs) {
    const data = docSnap.data();
    const { shopId } = data;
    const orderId = docSnap.id;

    // Delete files under orders/{shopId}/{orderId}/
    await bucket.deleteFiles({ prefix: `orders/${shopId}/${orderId}/` }).catch(() => {});

    // Delete order & public status mirror
    batch.delete(docSnap.ref);
    batch.delete(db().collection("shops").doc(shopId).collection("order_status").doc(orderId));
  }
  await batch.commit();
});
