# KUTDAX Grocery

Android grocery-shopping MVP built with Kotlin and Jetpack Compose.

## Current prototype
- Grocery catalogue with category filters and product search
- Add/remove cart items and automatic total calculation
- Cart contents saved locally on the device
- Delivery address field, saved locally on the device
- Demo checkout and demo order status saved locally on the device
- Customer / Shopkeeper / Admin dashboard preview
- GitHub Actions workflow builds a debug APK and uploads it as an artifact

## Build
Open this repository in Android Studio (Giraffe or newer), allow Gradle sync, then run the app on an Android device or emulator. Alternatively, download the debug APK from a successful GitHub Actions run under its **Artifacts** section.

## Important limitations
This is a local prototype, not a production ordering service. It does not yet have user authentication, a cloud database, verified shop accounts, live multi-shop inventory, nearby-shop fallback, delivery dispatch, live tracking, notifications, or payment processing. Cart, delivery address and demo order status are stored only on this device and are not shared with shopkeepers. Prices and products are sample data. Do not use it to accept real customer orders or payments yet.
