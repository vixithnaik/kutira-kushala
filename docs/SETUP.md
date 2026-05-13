# Kutira-Kushala — Setup Guide

## 1. Prerequisites
- Android Studio Hedgehog (2023.1.1) or newer
- JDK 17+
- A Google account (for Firebase + Gemini)

---

## 2. Create Android Studio Project

1. Open Android Studio → **New Project**
2. Select **Empty Activity** (NOT Empty Compose Activity — we'll add Compose manually)
3. Set:
   - **Name**: `KutiraKushala`
   - **Package**: `com.kutirakushala`
   - **Min SDK**: API 26 (Android 8.0)
   - **Language**: Kotlin
   - **Build config**: Kotlin DSL (build.gradle.kts)

---

## 3. Firebase Setup

### 3a. Create Firebase Project
1. Go to [console.firebase.google.com](https://console.firebase.google.com)
2. Click **Add project** → name it `kutira-kushala`
3. Disable Google Analytics (optional)

### 3b. Add Android App to Firebase
1. In Firebase Console → **Add App** → Android icon
2. Package name: `com.kutirakushala`
3. Download `google-services.json`
4. Place it in `app/` folder of your project

### 3c. Enable Firebase Services
In Firebase Console, enable:
- **Authentication** → Email/Password provider ✓
- **Firestore Database** → Start in test mode
- **Storage** → Start in test mode

### 3d. Firestore Security Rules (for development)
```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /{document=**} {
      allow read, write: if request.auth != null;
    }
  }
}
```

---

## 4. Gemini API Setup

1. Go to [aistudio.google.com](https://aistudio.google.com)
2. Click **Get API Key** → Create API key
3. Copy the key
4. In your project, open `app/src/main/res/values/secrets.xml` (create if missing):
```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="gemini_api_key">YOUR_GEMINI_API_KEY_HERE</string>
</resources>
```
> ⚠️ Add `secrets.xml` to `.gitignore` — never commit API keys!

---

## 5. Paste All Source Files

Copy the provided source files into their respective paths under `app/src/main/`:

```
java/com/kutirakushala/
├── MainActivity.kt
├── data/
│   ├── model/Models.kt
│   └── repository/
│       ├── AuthRepository.kt
│       ├── BusinessRepository.kt
│       └── GeminiRepository.kt
├── ui/
│   ├── theme/
│   │   ├── Color.kt
│   │   ├── Theme.kt
│   │   └── Type.kt
│   ├── components/
│   │   └── CommonComponents.kt
│   ├── screens/
│   │   ├── auth/
│   │   │   ├── SplashScreen.kt
│   │   │   └── AuthScreen.kt
│   │   ├── buyer/
│   │   │   ├── BuyerDashboard.kt
│   │   │   └── BusinessDetailScreen.kt
│   │   ├── seller/
│   │   │   ├── SellerDashboard.kt
│   │   │   └── AddProductScreen.kt
│   │   └── shared/
│   │       └── ChatbotScreen.kt
└── viewmodel/
    ├── AuthViewModel.kt
    ├── BusinessViewModel.kt
    └── ChatViewModel.kt
```

---

## 6. Firestore Data Structure

```
users/{uid}
  ├── name: String
  ├── phone: String
  ├── role: "buyer" | "seller"
  └── location: String

businesses/{uid}
  ├── ownerUid: String
  ├── name: String
  ├── skillArea: String
  ├── location: String
  ├── profileImageUrl: String
  ├── capacityThisWeek: Int
  ├── capacityReady: Boolean
  └── products: subcollection

businesses/{uid}/products/{productId}
  ├── name: String
  ├── description: String
  ├── category: String   // "Food" | "Craft" | "Textile"
  ├── imageUrl: String
  ├── wholesalePrice: Double
  ├── minOrder: Int
  └── unit: String
```

---

## 7. Run the App
1. Connect Android device or start emulator (API 26+)
2. Click **Run ▶**
3. On first launch → Sign up → choose **Seller** or **Buyer**

---

## 8. Key Features by Role

### Seller
- Create business profile (name, skill, location, photo)
- Add products with AI-generated descriptions
- Update capacity meter weekly
- View incoming buyer interest

### Buyer  
- Browse all businesses
- Filter by product category and location
- View business profiles + product catalog
- Direct call / WhatsApp to seller
- AI chatbot for recommendations
