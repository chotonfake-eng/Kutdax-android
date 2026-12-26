# KUTDAX Grocery — cloud backend handoff

This repository currently builds a local Android demo. The following is the backend contract to implement when a Firebase project is connected. No Firebase project, credentials, live authentication, or production database is included yet.

## Services
- Firebase Authentication: customer and shopkeeper sign-in.
- Cloud Firestore: users, shops, products and orders.
- Cloud Functions (recommended): server-side order validation, stock reservation, nearby-shop fallback, order state transitions and notification triggers.
- Firebase Cloud Messaging: order and status notifications.
- Firebase App Check: reduce unauthorized client traffic.

## Suggested Firestore collections

### users/{uid}
Fields: displayName, phone, createdAt, updatedAt. Do not let clients assign their own role. Roles must be granted by a trusted admin process using Firebase custom claims.

### shops/{shopId}
Fields: ownerUid, name, description, phone, address, geohash/location, openingHours, status (pending/approved/suspended), createdAt, updatedAt. Only approved shops appear in customer browsing.

### products/{productId}
Fields: shopId, name, description, category, price, stock, imageUrl, active, updatedAt. Shopkeepers may edit only products belonging to their assigned shop. Validate price and stock on the server before accepting orders.

### orders/{orderId}
Fields: customerId, shopId, items [{productId, nameSnapshot, quantity, unitPriceSnapshot}], total, deliveryAddress, status, createdAt, updatedAt. The backend must calculate totals from trusted product records; never trust client-supplied prices or totals.

## Order lifecycle
placed -> accepted -> preparing -> out_for_delivery -> delivered
Possible terminal alternative: cancelled. Every transition should be checked by a Cloud Function or trusted server, with stock adjustments performed atomically in a Firestore transaction.

## Nearby-shop fallback
1. Find approved shops within the configured delivery radius.
2. Check active products and stock on the server.
3. If the selected shop cannot fulfil the basket, offer another eligible shop.
4. Do not silently split an order across shops unless multi-shop checkout and delivery fees are explicitly designed.
5. Re-check stock and price at order placement to prevent stale-cart orders.

## Security and setup
1. Create a Firebase project using an account eligible under Firebase/Google's current age and service terms; ask a parent/guardian to handle account setup if required.
2. Register an Android app with package name `com.kutdax.grocery`.
3. Download the project's `google-services.json` and place it at `app/google-services.json`. Never commit private service-account keys or admin credentials.
4. Enable Email/Password or phone Authentication and create the Firestore database.
5. Review and deploy `firestore.rules`. These rules are a restrictive starting point, not a substitute for emulator tests and a security review. The shopkeeper/admin custom claims must be assigned only by a trusted Admin SDK environment.
6. Add Cloud Functions, App Check and FCM only after the project is configured. Test with Firebase Emulator Suite before real users.

## Important
The supplied rules deliberately require authenticated users and trusted custom claims for privileged actions. Until Firebase is configured, this app remains a local demo. Do not accept real payments or customer orders.
