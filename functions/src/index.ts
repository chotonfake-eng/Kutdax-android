import { initializeApp } from "firebase-admin/app";
import { getFirestore, FieldValue } from "firebase-admin/firestore";
import { HttpsError, onCall } from "firebase-functions/v2/https";

initializeApp();
const db = getFirestore();

type RequestedItem = { productId: string; quantity: number };

export const placeOrder = onCall({ enforceAppCheck: true }, async (request) => {
  if (!request.auth) throw new HttpsError("unauthenticated", "Please sign in.");
  const customerId = request.auth.uid;
  const shopId = String(request.data?.shopId ?? "");
  const address = String(request.data?.deliveryAddress ?? "").trim();
  const rawItems = request.data?.items as RequestedItem[] | undefined;

  if (!shopId || address.length < 8 || address.length > 500 ||
      !Array.isArray(rawItems) || rawItems.length < 1 || rawItems.length > 30) {
    throw new HttpsError("invalid-argument", "A shop, delivery address and valid basket are required.");
  }
  const quantities = new Map<string, number>();
  for (const item of rawItems) {
    if (!item || typeof item.productId !== "string" ||
        !Number.isInteger(item.quantity) || item.quantity < 1 || item.quantity > 50) {
      throw new HttpsError("invalid-argument", "Invalid basket item.");
    }
    quantities.set(item.productId, (quantities.get(item.productId) ?? 0) + item.quantity);
  }

  const orderRef = db.collection("orders").doc();
  const result = await db.runTransaction(async (tx) => {
    const shopRef = db.collection("shops").doc(shopId);
    const shopSnap = await tx.get(shopRef);
    if (!shopSnap.exists || shopSnap.get("status") !== "approved") {
      throw new HttpsError("failed-precondition", "This shop is not available.");
    }

    const productRefs = [...quantities.keys()].map(id => db.collection("products").doc(id));
    const productSnaps = await Promise.all(productRefs.map(ref => tx.get(ref)));
    let total = 0;
    const items: Array<{ productId: string; nameSnapshot: string; quantity: number; unitPriceSnapshot: number }> = [];

    productSnaps.forEach((snap, index) => {
      const quantity = quantities.get(snap.id)!;
      if (!snap.exists || snap.get("shopId") !== shopId || snap.get("active") !== true) {
        throw new HttpsError("failed-precondition", "A product is unavailable at this shop.");
      }
      const price = snap.get("price");
      const stock = snap.get("stock");
      if (typeof price !== "number" || !Number.isFinite(price) || price < 0 ||
          !Number.isInteger(stock) || stock < quantity) {
        throw new HttpsError("failed-precondition", "Price or stock changed. Refresh your basket.");
      }
      total += price * quantity;
      items.push({ productId: snap.id, nameSnapshot: String(snap.get("name") ?? "Product"),
        quantity, unitPriceSnapshot: price });
      tx.update(productRefs[index], { stock: stock - quantity, updatedAt: FieldValue.serverTimestamp() });
    });

    tx.create(orderRef, { customerId, shopId, items, total, deliveryAddress: address,
      status: "placed", createdAt: FieldValue.serverTimestamp(), updatedAt: FieldValue.serverTimestamp() });
    return { orderId: orderRef.id, total };
  });
  return result;
});

export const updateOrderStatus = onCall({ enforceAppCheck: true }, async (request) => {
  if (!request.auth) throw new HttpsError("unauthenticated", "Please sign in.");
  const orderId = String(request.data?.orderId ?? "");
  const nextStatus = String(request.data?.status ?? "");
  const allowed = ["accepted", "preparing", "out_for_delivery", "delivered", "cancelled"];
  if (!orderId || !allowed.includes(nextStatus)) throw new HttpsError("invalid-argument", "Invalid order update.");

  const uid = request.auth.uid;
  const claims = request.auth.token;
  const ref = db.collection("orders").doc(orderId);
  await db.runTransaction(async tx => {
    const snap = await tx.get(ref);
    if (!snap.exists) throw new HttpsError("not-found", "Order not found.");
    const isAdmin = claims.admin === true;
    const isAssignedShopkeeper = claims.shopkeeper === true && claims.shopId === snap.get("shopId");
    if (!isAdmin && !isAssignedShopkeeper) throw new HttpsError("permission-denied", "Not allowed.");
    const current = snap.get("status");
    const transitions: Record<string, string[]> = {
      placed: ["accepted", "cancelled"], accepted: ["preparing", "cancelled"],
      preparing: ["out_for_delivery", "cancelled"], out_for_delivery: ["delivered"]
    };
    if (!(transitions[current] ?? []).includes(nextStatus)) {
      throw new HttpsError("failed-precondition", "That status transition is not allowed.");
    }
    tx.update(ref, { status: nextStatus, updatedAt: FieldValue.serverTimestamp(), updatedBy: uid });
  });
  return { success: true };
});
