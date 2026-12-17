# E-Cest — Native Android Multi-Role Marketplace

**E-Cest** is a Kotlin + Jetpack Compose (Material 3) native Android marketplace application featuring Clean Architecture, strict Multi-Role RBAC (7 Roles + Sub-roles), Guest Mode gating, 2-tier coupon stacking, an 8-stage parcel tracking timeline, idempotent tokenized payments, and offline Mock Mode with optional Supabase REST sync.

> **รหัสเข้าสู่ระบบด่วน (Quick Test Login):**
> - **Customer (ลูกค้า):** `user-user` / `password-fakeadmin`
> - **Store Manager (ร้าน `user-ecs1`):** `user-ecs1` / `password-store`
> - **Admin (ผู้ดูแลระบบ):** `user-admin` / `password-realadmin`
> - **Role อื่นๆ ครบทุกตำแหน่ง** (`STORE_STAFF`, `HUB_STAFF`, `COURIER`, `FINANCE`, `PR`, `INFLUENCER`): ดูตารางทั้งหมดใน [หัวข้อที่ 6: รหัสเข้าระบบสำหรับทดลองใช้งาน](#6-รหัสเข้าระบบสำหรับทดลองใช้งาน-test-accounts-ครบทุก-role)

---

## 1. Tech Stack & Build Configuration
- **Language & UI:** Kotlin `2.0.21`, Jetpack Compose, Material 3 (Outlined icons, Light & Dark Themes, Thai `th` / English `en` i18n, Coil `2.7.0` `AsyncImage`)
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
    ├── theme/                           # Color.kt, Type.kt, Theme.kt (Light / Dark / System)
    ├── i18n/                            # AppStrings.kt (Thai default / English live switcher)
    ├── components/CommonComponents.kt   # ProductImage (Coil), ProductGridCard, ShippingTimelineView, LanguageSwitcherPill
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

## 5. คู่มือวิธีติดตั้งและใช้งานแอป (สำหรับผู้ใช้งาน / ผู้ทดสอบ)

> **ไม่ต้องตั้งค่า Server หรือ Database เพิ่มเติม:** เมื่อเปิดแอป **E-Cest** ขึ้นมา แอปจะทำงานในโหมดข้อมูลจำลอง (Offline Mock Mode) ให้ทดลองใช้งานได้ครบทุกฟังก์ชันทันที

### A. วิธีดาวน์โหลดและใช้งานบนมือถือ Android
1. **ดาวน์โหลดไฟล์ติดตั้ง (.apk):**
   - เปิดลิงก์ GitHub Repository ของโปรเจกต์นี้ -> เข้าแท็บ **Actions**
   - เลือกรายการล่าสุดของ **Build E-Cest Debug APK**
   - เลื่อนลงไปที่หัวข้อ **Artifacts** แล้วกดดาวน์โหลด **`E-Cest-Debug-APK`** (จะได้ไฟล์ `.zip`)
   - *(หมายเหตุ: ต้องล็อกอินบัญชี GitHub ก่อนจึงจะกดดาวน์โหลดไฟล์จากแท็บ Actions ได้)*
2. **แตกไฟล์และติดตั้งลงเครื่อง:**
   - เปิดไฟล์ `.zip` ที่ดาวน์โหลดมา แล้วแตกไฟล์ออกมาจะได้ไฟล์ **`app-debug.apk`**
   - แตะที่ไฟล์ `app-debug.apk` เพื่อเริ่มติดตั้ง
   - หากมือถือแจ้งเตือนความปลอดภัย ให้กด **Settings (การตั้งค่า)** แล้วเปิดอนุญาต **"ติดตั้งแอปที่ไม่รู้จัก (Allow from this source)"** จากนั้นย้อนกลับมาแล้วกด **ติดตั้ง (Install)**
3. **เปิดแอปใช้งาน:**
   - แตะเปิดไอคอนแอป **E-Cest** บนหน้าจอมือถือได้ทันที (รองรับ Android 8.0 / API 26 ขึ้นไป)

---

### B. วิธีดาวน์โหลดและใช้งานบนคอมพิวเตอร์ PC (Windows / macOS)

#### วิธีที่ 1: รันผ่านโปรแกรมจำลอง Android บน PC (ง่ายที่สุด ไม่ต้องลงเครื่องมือเขียนโปรแกรม)
1. ดาวน์โหลดไฟล์ **`E-Cest-Debug-APK`** จากแท็บ **Actions** บน GitHub แล้วแตกไฟล์ `.zip` ให้ได้ไฟล์ **`app-debug.apk`** (ขั้นตอนเดียวกับด้านบน)
2. เปิดโปรแกรมจำลอง Android บน PC ที่มีอยู่ (เช่น **BlueStacks**, **LDPlayer**, **NoxPlayer**, **MuMu Player** หรือ **Android Studio Emulator**)
3. ลากไฟล์ **`app-debug.apk`** ไปวางลงในหน้าต่างโปรแกรมจำลอง (Drag & Drop) หรือกดปุ่ม **Install APK** แล้วเลือกไฟล์ `app-debug.apk`
4. รอติดตั้งเสร็จ แล้วคลิกไอคอน **E-Cest** เพื่อเริ่มใช้งานบนหน้าจอ PC ได้เลย

#### วิธีที่ 2: เปิดรันจากโค้ดด้วย Android Studio (กรณีต้องการรันผ่าน Source Code)
1. ดาวน์โหลดโค้ดจาก GitHub (กด **Code -> Download ZIP** แล้วแตกไฟล์ หรือ `git clone <REPO_URL>`)
2. เปิดโปรแกรม **Android Studio** -> เลือก **Open** -> เลือกโฟลเดอร์โปรเจกต์ `E-Cest` แล้วรอ Gradle โหลดสักครู่
3. เลือกหรือสร้าง **Virtual Device (Emulator)** ที่มุมขวาบน (แนะนำ Android 8.0 / API 26 ขึ้นไป)
4. กดปุ่ม **Run (▶)** แอปจะเปิดขึ้นมาบนหน้าจอ Emulator อัตโนมัติ

*(ทางเลือก Command Line สำหรับผู้ที่มี JDK 17 และ Android SDK อยู่แล้ว: สร้างไฟล์ `local.properties` ระบุ `sdk.dir=...` จากนั้นเปิด Emulator แล้วรัน `./gradlew installDebug` หรือ `gradlew.bat installDebug`)*

---

### C. วิธีทดลองใช้งานแอปเบื้องต้น (สำหรับผู้ทดสอบ)
1. **เข้าใช้งานครั้งแรก (Guest Mode):** เปิดแอปขึ้นมาจะดูสินค้า ค้นหา กรองตามหมวดหมู่ กดดูรายละเอียดสินค้าและอ่านรีวิวได้ทันที แต่ถ้ากด *ซื้อสินค้า / เพิ่มลงตะกร้า / เก็บคูปอง / เขียนรีวิว* แอปจะพาไปหน้า **Sign In**
2. **ทดลองซื้อของแบบลูกค้า (Customer):**
   - กด **Sign In** แล้วกรอก Username / Password ของ **Customer** จากตารางในหัวข้อที่ 6
   - ไปที่แท็บ **Vouchers** เพื่อกดเก็บคูปอง -> เลือกสินค้าที่แท็บ **Marketplace** กด **Add to Cart**
   - เปิดแท็บ **Cart** -> เลือกใช้คูปอง 2 ชั้น (คูปองร้าน `STORE` + คูปองแอป `PLATFORM`) -> กด **Pay Safely** เพื่อชำระเงิน
   - เปิดแท็บ **Orders** เพื่อดูสถานะพัสดุแบบ 8 ขั้นตอน และทดลองกด **Write Verified Review** บนออเดอร์ที่สถานะ `DELIVERED`
3. **ทดลองสลับบทบาทอื่น (7 Roles + Sub-roles):**
   - เข้าแท็บ **Workspace / Account** -> กด **Sign Out** มุมขวาบน -> ล็อกอินด้วยบัญชีอื่นจากตารางด้านล่าง เช่น `STORE_MANAGER`, `STORE_STAFF`, `HUB_STAFF`, `COURIER`, `FINANCE`, `PR`, `INFLUENCER` หรือ `ADMIN` เพื่อดูหน้า Dashboard และสิทธิ์การใช้งานของแต่ละตำแหน่ง

---

## 6. รหัสเข้าระบบสำหรับทดลองใช้งาน (Test Accounts ครบทุก Role)

> **หมายเหตุ:** เพื่อความปลอดภัย บนหน้า Login ของแอปจะแสดงเฉพาะรูปแบบการกรอกข้อมูลเท่านั้น ผู้ทดสอบสามารถนำ **Username** และ **Password** ด้านล่างไปกรอกเข้าใช้งานได้ทันที

| บทบาท (Role) | ตำแหน่งย่อย (Sub-Role) | Username (บัญชี) | Password (รหัสผ่าน) | สิทธิ์และฟีเจอร์ที่ทดสอบได้ |
| :--- | :--- | :--- | :--- | :--- |
| **Guest** | `-` | *(ไม่ต้องล็อกอิน)* | `-` | ดูสินค้า ค้นหา กรองหมวดหมู่ ดูรีวิว (กดซื้อ/ตะกร้า/คูปอง/รีวิว จะพาไปหน้า Sign In) |
| **Customer (ลูกค้า)** | `NONE` | `user-user` | `password-fakeadmin` | ซื้อสินค้า, จัดการตะกร้า, เก็บและใช้คูปอง 2 ชั้น, ชำระเงิน, ติดตามพัสดุ 8 สถานะ, รีวิวสินค้าที่ `DELIVERED`, ขอคืนเงิน |
| **Admin (ผู้ดูแลระบบ)** | `NONE` | `user-admin` | `password-realadmin` | จัดการ/ระงับผู้ใช้, อนุมัติ/ระงับร้านค้า, จัดการสินค้าและคูปองทั้งหมด, ดู Audit Log |
| **Store (ผู้จัดการร้าน)** | `STORE_MANAGER` | `user-ecs1` | `password-store` | เพิ่ม/แก้ไข/ลบสินค้า, ปรับราคาและสต็อก, สร้างคูปองร้าน (`STORE`), เพิ่มพนักงานร้าน, แพ็กพัสดุ, ดูยอดขาย |
| **Store (พนักงานร้าน)** | `STORE_STAFF` | `user-staff1` | `password-staff1` | ดูออเดอร์ของร้าน, กดแพ็กพัสดุ (`PACKING`), อัปเดตสต็อกเบื้องต้น *(ห้ามลบสินค้า/ห้ามสร้างคูปอง)* |
| **Logistic (ศูนย์กระจายสินค้า)** | `HUB_STAFF` | `user-hub1` | `password-hub1` | รับพัสดุและอัปเดตสถานะ `PICKED_UP`, `AT_HUB`, `IN_TRANSIT` |
| **Logistic (พนักงานส่งของ)** | `COURIER` | `user-courier1` | `password-courier1` | อัปเดตสถานะ `OUT_FOR_DELIVERY`, `DELIVERED`, `FAILED_DELIVERY` พร้อมระบุสถานที่และหมายเหตุ |
| **Finance (การเงิน)** | `NONE` | `user-finance` | `password-finance` | ตรวจสอบรายการชำระเงิน, อนุมัติ/ปฏิเสธคำขอคืนเงิน (Refund), ดูสรุปยอดโอนให้ร้านค้า |
| **PR (การตลาด/โปรโมชัน)** | `NONE` | `user-pr` | `password-pr` | สร้าง/แก้ไข/เปิด-ปิดคูปองระดับแพลตฟอร์ม (`PLATFORM`) และแคมเปญโปรโมชัน |
| **Influencer (ครีเอเตอร์)** | `NONE` | `user-influencer` | `password-influencer` | สร้าง Affiliate Code และโพสต์รีวิวโปรโมตแท็กสินค้า (ขึ้นป้าย `Verified Influencer`) |
