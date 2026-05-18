# 🏺 Kutira Kushala — Cottage Industry Marketplace

> **Kutira Kushala** (ಕುಟೀರ ಕುಶಲ / कुटीर कुशल) is an Android app that connects home-based micro-manufacturers (sellers) with bulk buyers. Sellers list their cottage products and manage orders; buyers browse, filter, and contact sellers directly via WhatsApp.

---

## 📱 What Is This App?

Kutira Kushala is a **B2B cottage industry marketplace** built for India. It bridges the gap between small home-based producers — making food, crafts, textiles, and more — and bulk buyers looking to source directly from artisans.

The app supports **three languages**: English, ಕನ್ನಡ (Kannada), and हिन्दी (Hindi), and the entire UI switches language live without a restart.

---

## ✨ Features

### For Sellers
| Feature | Description |
|---|---|
| **Business Profile** | Create a micro-factory profile with name, skill area, location, category, description, photos |
| **Product Listing** | Add products with name, price, description, category, and photo uploaded from gallery |
| **Capacity Management** | Set weekly capacity (units), daily capacity, and toggle Open / Busy status |
| **Inventory View** | See and manage all listed products in one place |
| **Order Alerts** | Get notified of new orders with an unread badge on the Alerts tab |
| **Analytics Dashboard** | See profile views, WhatsApp taps, products listed, and business health checklist |
| **AI Chat (Kushala AI)** | Ask anything about cottage products — powered by Google Gemini |
| **In-App Chat** | Message buyers directly inside the app |
| **Profile Screen** | Manage account, saved delivery addresses, edit business, sign out |

### For Buyers
| Feature | Description |
|---|---|
| **Browse Sellers** | Scroll a directory of all registered home businesses |
| **Search** | Filter by business name, skill area, location, tags, description, or owner name |
| **Category Filter** | Filter by All / Food / Craft / Textile / Other |
| **Open Only Toggle** | Show only sellers currently accepting orders |
| **WhatsApp Contact** | Tap to open a pre-filled WhatsApp message to the seller instantly |
| **In-App Chat** | Message sellers directly inside the app |
| **Orders Screen** | View placed orders and their status |
| **Notifications** | Get alerts on order updates |

### App-Wide
- 🌐 **Multilingual** — English, Kannada, Hindi (live switching, no restart needed)
- 🔒 **Firebase Auth** — phone/email sign-in
- ☁️ **Firebase Firestore** — real-time data sync
- 🖼️ **Firebase Storage** — photo uploads from gallery
- 🤖 **Gemini AI** — powers the Kushala AI chatbot

---

## 🗂️ Project Structure

```
app/src/main/java/com/kutirakushala/
│
├── ui/
│   ├── components/
│   │   ├── ImagePickerField.kt       ← Reusable gallery image picker
│   │   ├── CommonComponents.kt       ← Shared UI components (cards, buttons, chips)
│   │   └── LanguageSwitcher.kt       ← Language selector UI
│   │
│   ├── screens/
│   │   ├── auth/
│   │   │   └── AuthScreen.kt         ← Sign in / sign up
│   │   ├── seller/
│   │   │   ├── SellerDashboard.kt    ← Main seller screen (tabs: My Business, Inventory, Orders, Alerts, AI Chat)
│   │   │   ├── SetupProfileScreen.kt ← Create / edit business profile
│   │   │   ├── AddProductScreen.kt   ← Add a new product
│   │   │   └── SellerInventoryScreen.kt ← Manage all products
│   │   ├── buyer/
│   │   │   └── BrowseSellersScreen.kt ← Buyer directory with search & filters
│   │   └── shared/
│   │       ├── ChatbotScreen.kt      ← Kushala AI (Gemini) chat
│   │       ├── ChatInboxScreen.kt    ← In-app chat inbox
│   │       ├── InAppChatScreen.kt    ← Individual chat conversation
│   │       ├── NotificationsScreen.kt ← Order alerts
│   │       ├── OrdersScreen.kt       ← Orders list
│   │       └── ProfileScreen.kt      ← User profile & settings
│   │
│   └── theme/
│       ├── Color.kt                  ← Forest green, Parchment, Terracotta palette
│       ├── Theme.kt                  ← Material3 theme
│       └── Type.kt                   ← Typography
│
├── util/
│   ├── LanguageManager.kt            ← Multilingual string system (EN / KN / HI)
│   ├── StorageHelper.kt              ← Firebase Storage upload helper
│   └── WhatsAppHelper.kt            ← Opens WhatsApp with pre-filled message
│
└── viewmodel/
    ├── AuthViewModel.kt
    ├── BusinessViewModel.kt
    ├── OrderViewModel.kt
    ├── ChatViewModel.kt
    └── BusinessViewModel_PhotoUpload_additions.kt
```

---

## 🛠️ Tech Stack

| Layer | Technology |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose + Material 3 |
| Architecture | MVVM (ViewModel + StateFlow) |
| Auth | Firebase Authentication |
| Database | Firebase Firestore |
| Storage | Firebase Storage |
| Images | Coil (AsyncImage) |
| AI Chatbot | Google Gemini API |
| Messaging | WhatsApp deep link + In-app chat |
| Min SDK | Android 8.0 (API 26) |
| Target SDK | Android 14 (API 34) |
| Build | Gradle with Kotlin DSL (`build.gradle.kts`) |

---

## ⚙️ How to Run

### Prerequisites

- Android Studio **Hedgehog** (2023.1.1) or newer
- JDK 17
- A Firebase project with **Authentication**, **Firestore**, and **Storage** enabled
- A Google Gemini API key

### Step 1 — Clone & Open

```bash
git clone <your-repo-url>
```

Open the `KK_v19/` folder in Android Studio (`File → Open`).

### Step 2 — Add Firebase

1. Go to [Firebase Console](https://console.firebase.google.com/) → your project → Add Android app
2. Use package name: `com.kutirakushala`
3. Download `google-services.json`
4. Place it at: `app/google-services.json`

### Step 3 — Add Gemini API Key

In `local.properties` (create if missing):

```
GEMINI_API_KEY=your_api_key_here
```

Or add it directly to your `BuildConfig` in `build.gradle.kts`:

```kotlin
buildConfigField("String", "GEMINI_API_KEY", "\"your_key_here\"")
```

### Step 4 — Add Permissions to AndroidManifest.xml

Inside `<manifest>` before `<application>`:

```xml
<uses-permission android:name="android.permission.READ_MEDIA_IMAGES" />
<uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE"
    android:maxSdkVersion="32" />
<uses-permission android:name="android.permission.INTERNET" />
```

### Step 5 — Sync & Run

```
Android Studio → Sync Project with Gradle Files → Run ▶
```

Connect a device or start an emulator (API 26+), then hit Run.

---

## 📸 Image Upload

Photos are picked from the device **gallery / file manager** only (no camera). The `ImagePickerField` component handles this — tap the image box on any profile or product form to open the picker.

Uploaded images go to **Firebase Storage** via `StorageHelper.uploadImageToFirebase()`.

---

## 🌐 Multilingual Support

The app supports English, Kannada, and Hindi. All strings go through `LanguageManager`:

```kotlin
// In any Composable:
Text(str(S.ADD_PRODUCT))   // automatically uses current language
```

To switch language at runtime, call:

```kotlin
LanguageManager.setLanguage(AppLanguage.KANNADA)
```

The entire UI re-composes instantly — no restart needed.

---

## 💬 WhatsApp Integration

When a buyer taps **"Contact on WhatsApp"** on a seller's profile, the app:

1. Formats the seller's phone number to international format (`91XXXXXXXXXX`)
2. Pre-fills the message: *"Hi, I found your business [Name] on Kutira-Kushala. I'd like to place a bulk order."*
3. Opens WhatsApp → falls back to WhatsApp Business → falls back to browser if neither is installed

---

## 🔥 Firebase Setup (Firestore Collections)

| Collection | Description |
|---|---|
| `businesses` | Seller business profiles |
| `products` | Products under each business |
| `orders` | Buyer orders |
| `chats` | In-app chat threads |
| `messages` | Messages inside each chat thread |
| `users` | User profiles (role: seller / buyer) |

---

## 📋 Permissions Required

| Permission | Why |
|---|---|
| `READ_MEDIA_IMAGES` | Pick photos from gallery (Android 13+) |
| `READ_EXTERNAL_STORAGE` | Pick photos from gallery (Android 12 and below) |
| `INTERNET` | Firebase, Gemini API, WhatsApp links |

> **No camera permission** is used. Images are selected from the gallery only.

---

## 🐛 Known Issues

| Issue | Status |
|---|---|
| Bluetooth crash in logcat (`com.android.bluetooth SIGABRT`) | **Not your app** — this is an Android OS system bug in `/apex/com.android.bt`. Fix via Settings → Google Play system update on the device. |

---

## 🙌 Credits

Built with ❤️ using Jetpack Compose, Firebase, and Google Gemini.
