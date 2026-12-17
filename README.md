# E-Cest — Native Android Multi-Role Marketplace

**E-Cest** is a Kotlin + Jetpack Compose (Material 3) native Android marketplace application featuring Clean Architecture, strict Multi-Role RBAC (7 Roles + Sub-roles), Guest Mode gating, 2-tier coupon stacking, an 8-stage parcel tracking timeline, idempotent tokenized payments, and offline Mock Mode with optional Supabase REST sync.

---

## 1. Tech Stack & Build Configuration
- **Language & UI:** Kotlin `2.0.21`, Jetpack Compose, Material 3 (Outlined icons, clean `#0F3D82` / `#1E64C8` / `#F6F8FC` / `#0F172A` / `#D97706` palette)
- **Android Gradle Plugin (AGP):** `8.7.3` (Gradle `8.9`, JDK `17`)
- **BuildConfig Secrets:** `SUPABASE_URL` and `SUPABASE_ANON_KEY` are read from `local.properties` (never hardcoded in source control)
- **Cloud Build:** GitHub Actions workflow at `.github/workflows/build.yml`

---

## 2. Project Architecture (`app/src/main/java/com/ecest/app/`)

```text
com.ecest.app/
├── MainActivity.kt
├── data/
│   ├── model/Models.kt                  # Roles, SubRoles, Products, Coupons, 8-Stage Orders, Payments, Reviews, Audit Logs
│   ├── remote/SupabaseRestClient.kt     # HTTPS-only PostgREST client with graceful offline fallback
│   └── repository/ECestRepository.kt    # StateFlow single source of truth, RBAC checks, 2-tier pricing, idempotent payment
├── security/
│   ├── PasswordHasher.kt                # SHA-256 + per-user random salt + constant-time verification
│   ├── SecureSessionManager.kt          # Keystore-backed EncryptedSharedPreferences session storage
│   ├── InputSanitizer.kt                # Control-char/HTML stripping, numeric & credential validation
│   └── AccessControl.kt                 # Centralized RBAC guard for UI & Repository mutations
├── viewmodel/
│   └── ECestViewModel.kt                # Reactive UI state, Guest Mode redirect, checkout idempotency key lifecycle
└── ui/
    ├── theme/                           # Color.kt, Type.kt, Theme.kt
    ├── components/CommonComponents.kt   # ProductGridCard, ShippingTimelineView, VerifiedBadge, StatusPill
    └── screens/
        ├── ECestApp.kt                  # Root Scaffold + Bottom Navigation Bar
        ├── HomeScreen.kt                # Marketplace search, campaign banner, categories, 2-col product grid
        ├── VouchersScreen.kt            # Store & Platform voucher claiming
        ├── ProductDetailScreen.kt       # Product details, Guest-gated purchase, Verified Purchase & Influencer reviews
        ├── CartCheckoutScreen.kt        # Live repo prices, 2-tier coupon stack, tokenized payment vault
        ├── OrdersScreen.kt              # 8-step shipping timeline, Verified Review trigger, Refund request
        ├── LoginScreen.kt               # Secure sign-in form (format guide only; no hardcoded credentials on UI)
        ├── RoleDashboardScreen.kt       # Role workspace router
        ├── AdminLogisticFinanceDashboards.kt
        └── StorePrInfluencerDashboards.kt
```

---

## 3. Security Highlights
- **Salted SHA-256 Passwords:** Mock accounts store only `passwordSalt` + `passwordHash` (`SHA-256(salt:password)`), verified in constant time via `MessageDigest.isEqual`.
- **Encrypted Session Persistence:** `SecureSessionManager` uses `androidx.security:security-crypto` `EncryptedSharedPreferences` (`AES256_SIV` keys, `AES256_GCM` values).
- **Backup & Network Hardening:** `android:allowBackup="false"`, `data_extraction_rules.xml`, and `network_security_config.xml` (`cleartextTrafficPermitted="false"`).
- **Input Validation & Sanitization:** Every form sanitizes text (`InputSanitizer`) and validates numeric bounds before reaching repository state.
- **Payment Safety:** Uses per-checkout `idempotencyKey` to prevent duplicate charges, enforces `INITIATED -> AUTHORIZED -> CAPTURED / FAILED / REFUNDED`, verifies live prices & stock from `ECestRepository`, and stores only masked references + token refs (never raw card numbers or CVV).
- **UI & Repository RBAC:** Every privileged action is hidden/restricted in UI **and** re-verified in `AccessControl` inside `ECestRepository`.

---

## 4. Connecting Supabase (Optional)
The app runs immediately in **Offline Mock Mode** with 10 products bound to store `user-ecs1`. To connect a live Supabase project:
1. Run [`supabase_schema.sql`](supabase_schema.sql) in your Supabase SQL Editor to create all tables, RLS policies, and seed data.
2. Add your project keys to `local.properties` (ignored by Git):
   ```properties
   SUPABASE_URL=https://your-project-ref.supabase.co
   SUPABASE_ANON_KEY=your-supabase-anon-key
   ```

---

## 5. คู่มือวิธีรันและติดตั้ง (ทั้งบน PC และ Android)

### A. วิธีรันบนมือถือ Android (เครื่องจริง)

#### วิธีที่ 1: ดาวน์โหลดจาก GitHub Actions (แนะนำ — ไม่ต้องลง Android Studio)
1. Push โค้ดขึ้น GitHub (`main` หรือ `master`)
2. เข้าหน้า GitHub Repository -> แท็บ **Actions** -> คลิกงานล่าสุดของ **Build E-Cest Debug APK**
3. เลื่อนลงไปที่ส่วน **Artifacts** แล้วดาวน์โหลด **`E-Cest-Debug-APK`** (จะได้ไฟล์ `.zip`)
4. ส่งหรือโหลดไฟล์ `.zip` ลงในมือถือ Android แล้วแตกไฟล์เพื่อนำไฟล์ **`app-debug.apk`** ออกมา
5. แตะไฟล์ `app-debug.apk` เพื่อติดตั้ง
   - หากระบบถามสิทธิ์ ให้เปิดอนุญาต **"ติดตั้งแอปที่ไม่รู้จัก (Install unknown apps)"** สำหรับแอปจัดการไฟล์/เบราว์เซอร์ที่ใช้เปิด
6. กด **ติดตั้ง (Install)** และเปิดแอป **E-Cest** ได้เลย (ทำงานได้ทันทีใน Offline Mock Mode)

#### วิธีที่ 2: ติดตั้งจาก PC เข้ามือถือผ่านสาย USB (ADB)
1. บนมือถือ Android: ไปที่ **Settings -> About phone** แตะ **Build number** 7 ครั้งเพื่อเปิด Developer options จากนั้นเปิด **USB Debugging**
2. เสียบสาย USB เข้า PC แล้วรันคำสั่ง:
   - **Windows (PowerShell / CMD):**
     ```bat
     gradlew.bat assembleDebug
     adb install -r app\build\outputs\apk\debug\app-debug.apk
     ```
   - **macOS / Linux:**
     ```bash
     chmod +x gradlew
     ./gradlew assembleDebug
     adb install -r app/build/outputs/apk/debug/app-debug.apk
     ```

---

### B. วิธีรันบน PC (Windows / macOS / Linux)

> **สิ่งที่ต้องมีบน PC:**
> - **JDK 17** (เช่น Eclipse Temurin 17) ตั้งค่า `JAVA_HOME` ให้เรียบร้อย
> - **Android SDK** (API 35) พร้อม `ANDROID_HOME` หรือกำหนด `sdk.dir` ในไฟล์ `local.properties`
>   - ตัวอย่าง `local.properties` บน Windows:
>     ```properties
>     sdk.dir=C\:\\Users\\<YourUser>\\AppData\\Local\\Android\\Sdk
>     ```

#### วิธีที่ 1: รันผ่าน Android Studio (สะดวกที่สุดบน PC)
1. เปิด **Android Studio** -> เลือก **Open** -> เลือกโฟลเดอร์ `e:\E-Cest`
2. รอ Gradle Sync จนเสร็จ (หากยังไม่มี `gradle-wrapper.jar` ระบบจะใช้ Gradle ตาม `gradle-wrapper.properties` หรือให้รัน `gradlew.bat --version` 1 ครั้ง)
3. สร้างหรือเลือก **Android Emulator** (แนะนำ Pixel / API 34–35, Min SDK 26+) ที่ Device Manager
4. กดปุ่ม **Run ▶** (หรือ `Shift + F10`) เพื่อเปิดแอป E-Cest บน Emulator บนหน้าจอ PC

#### วิธีที่ 2: รันผ่าน Command Line + Android Emulator (ไม่ต้องเปิด Android Studio)
1. เปิด Android Emulator จาก Terminal:
   ```bash
   emulator -list-avds
   emulator -avd <AVD_NAME>
   ```
2. เปิด Terminal อีกหน้าต่างในโฟลเดอร์โปรเจกต์ `E-Cest` แล้วสั่ง Build + ติดตั้ง + เปิดแอปอัตโนมัติ:
   - **Windows:**
     ```bat
     gradlew.bat installDebug
     adb shell am start -n com.ecest.app/.MainActivity
     ```
   - **macOS / Linux:**
     ```bash
     chmod +x gradlew
     ./gradlew installDebug
     adb shell am start -n com.ecest.app/.MainActivity
     ```

---

### C. ลำดับการทดสอบฟีเจอร์หลังเปิดแอป (Quick Walkthrough)
1. **Guest Mode:** เปิดแอปจะเข้าสู่หน้าร้านทันที สามารถค้นหา กรองหมวดหมู่ ดูรายละเอียดสินค้าและรีวิวได้ แต่หากกดซื้อ/เพิ่มลงตะกร้า/เก็บคูปอง/เขียนรีวิว ระบบจะพาไปหน้า **Sign In**
2. **Customer Flow:** เข้าสู่ระบบด้วยบัญชี Customer -> กด **Claim** คูปองในแท็บ Vouchers -> หยิบสินค้าลงตะกร้า -> เลือกคูปอง 2 ชั้น (`STORE` + `PLATFORM`) -> กดชำระเงิน (ทดสอบทั้งจ่ายสำเร็จและปุ่ม Test Payment Failure) -> ดู Timeline 8 สถานะในแท็บ **Orders** และลองกดเขียนรีวิวสินค้าที่สถานะ `DELIVERED`
3. **Store & Operations Flow:** Sign Out แล้วสลับล็อกอินเป็น `STORE_MANAGER` (เพิ่ม/แก้ไข/ลบสินค้า, สร้างคูปองร้าน, เพิ่มพนักงาน), `STORE_STAFF` (แพ็กพัสดุ, ปรับสต็อกเบื้องต้น), `HUB_STAFF` -> `COURIER` -> `FINANCE` -> `PR` -> `INFLUENCER` -> `ADMIN` เพื่อดู Dashboard และสิทธิ์ที่แยกจากกันอย่างชัดเจน

---

## 6. Test Accounts (All 7 Roles & Sub-Roles)

> **Note:** Credentials are intentionally omitted from the Android Login UI and documented here for testing only.

| Role | Sub-Role | Username | Password | Key Capabilities |
| :--- | :--- | :--- | :--- | :--- |
| **Guest** | `-` | *(No login)* | `-` | Browse marketplace, search, filter categories, read reviews (blocked from cart/checkout/coupons/writing reviews) |
| **Admin** | `NONE` | `user-admin` | `password-realadmin` | Manage/suspend users, approve/suspend stores, manage all products & coupons, view Audit Log |
| **Customer** | `NONE` | `user-user` | `password-fakeadmin` | Shop, manage cart, claim & stack 2-tier coupons, pay securely, track 8-step timeline, review `DELIVERED` items, request refunds |
| **Store** | `STORE_MANAGER` | `user-ecs1` | `password-store` | Add/edit/delete products, edit price & stock, create `STORE` coupons, add `STORE_STAFF` members, pack orders, view sales |
| **Store** | `STORE_STAFF` | `user-staff1` | `password-staff1` | View store orders, mark `PACKING`, update basic stock (cannot delete products, create coupons, or add members) |
| **Logistic** | `HUB_STAFF` | `user-hub1` | `password-hub1` | Receive parcels and update `PICKED_UP`, `AT_HUB`, `IN_TRANSIT` |
| **Logistic** | `COURIER` | `user-courier1` | `password-courier1` | Update `OUT_FOR_DELIVERY`, `DELIVERED`, `FAILED_DELIVERY` with location, notes, and timestamp |
| **Finance** | `NONE` | `user-finance` | `password-finance` | Inspect payment ledger, approve/reject refund requests, view store payout settlement |
| **PR** | `NONE` | `user-pr` | `password-pr` | Create/toggle `PLATFORM` coupons and launch promotional campaigns |
| **Influencer** | `NONE` | `user-influencer` | `password-influencer` | Generate affiliate codes and publish `Verified Influencer` product promo reviews |
