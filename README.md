# 🍔 CanteenQ+ – Multi-Shop Smart Token System

A real-time queue management Android app for college environments. Supports Canteen and Print Shop with digital tokens, live queue tracking, and push notifications.

---

## 📱 Features

### User App
- Splash screen with warm animated logo
- Email/Password Authentication (Firebase Auth)
- Home screen with Canteen & Print Shop selection
- Token generation (C1, C2... / P1, P2...)
- Real-time queue tracking with animated progress bar
- Pre-order for Canteen / Print details for Print Shop
- Push notifications: "Almost your turn" & "Your turn NOW"
- Dark mode toggle

### Admin Panel
- Separate admin login (mark user as admin in Firebase)
- Live queue view per shop
- "Next Token" button to advance queue
- Mark individual tokens as completed
- Full queue reset with confirmation dialog

---

## 🚀 Setup Instructions

### Step 1 – Clone / Open Project

```bash
# Open Android Studio → File → Open → select CanteenQPlus folder
```

### Step 2 – Firebase Setup

1. Go to [https://console.firebase.google.com](https://console.firebase.google.com)
2. Create a new project (e.g. `CanteenQPlus`)
3. Click **Add App → Android**
   - Package name: `com.canteenqplus`
   - App nickname: CanteenQ+
4. Download `google-services.json`
5. **Replace** `app/google-services.json` with your downloaded file

### Step 3 – Enable Firebase Services

In Firebase Console:

| Service | Steps |
|---|---|
| **Authentication** | Build → Authentication → Sign-in method → Enable Email/Password |
| **Realtime Database** | Build → Realtime Database → Create database → Start in test mode |
| **Cloud Messaging** | Automatically enabled |

### Step 4 – Initialize Database

1. Go to Realtime Database → Import JSON
2. Upload `firebase-initial-data.json` from project root
3. This creates the initial shop nodes

### Step 5 – Set Database Rules

1. Go to Realtime Database → Rules tab
2. Paste contents of `firebase-database-rules.json`
3. Publish rules

### Step 6 – Create Admin User

1. Run the app → Sign up with any email
2. In Firebase Console → Realtime Database → `users/{uid}`
3. Add field: `isAdmin: true`
4. That account can now access Admin Panel

---

## 🏗️ Project Structure

```
app/src/main/java/com/canteenqplus/
├── activities/
│   ├── SplashActivity.kt          # Animated splash entry
│   ├── AuthActivities.kt          # Login + Signup screens
│   ├── HomeActivity.kt            # Shop selection
│   ├── QueueActivity.kt           # Live queue + token screen
│   └── AdminActivities.kt         # Admin login + dashboard
├── viewmodels/
│   └── ViewModels.kt              # AuthVM, QueueVM, AdminVM (MVVM)
├── firebase/
│   ├── FirebaseRepository.kt      # All DB + Auth operations
│   └── CanteenQFirebaseMessagingService.kt  # FCM handler
├── models/
│   └── Models.kt                  # TokenModel, UserModel, ShopType, etc.
├── ui/theme/
│   └── Theme.kt                   # Warm color palette + Material3 theme
└── utils/
    └── Utils.kt                   # Constants, extensions, NotificationHelper
```

---

## 🏃 Build & Run

### Debug APK
```bash
# In Android Studio terminal:
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

### Release APK
```bash
./gradlew assembleRelease
```

### Install on device
```bash
adb install app/build/outputs/apk/debug/app-debug.apk
```

---

## 🔥 Firebase Database Structure

```
/shops
  /canteen
    currentToken: 0       ← token being served now
    nextToken: 1          ← next token to assign
    isOpen: true
  /printshop
    currentToken: 0
    nextToken: 1
    isOpen: true

/users
  /{uid}
    uid: "..."
    name: "Student Name"
    email: "student@college.edu"
    isAdmin: false
    fcmToken: "..."

/activeTokens
  /canteen
    /{uid}
      tokenNumber: 5
      shopType: "CANTEEN"
      userId: "..."
      userName: "..."
      status: "WAITING"
      extraInfo: "2x Biriyani"
      timestamp: 1234567890
  /printshop
    /{uid}
      tokenNumber: 3
      shopType: "PRINTSHOP"
      ...

/fcmMappings
  /canteen
    /5: "fcm_token_of_user_holding_C5"
```

---

## 🔔 Notification Logic

Notifications are triggered **locally** when the app is in foreground, by observing the `currentToken` value:

| Condition | Notification |
|---|---|
| `tokensAhead == 3` | "3 tokens remaining" |
| `tokensAhead == 2` | "2 tokens remaining" |
| `tokensAhead == 1` | "Almost your turn!" |
| `tokensAhead == 0` | "YOUR TURN NOW! 🍔" |

For **background notifications**, deploy the included Cloud Functions (see `/functions` folder if available) or use Firebase Console to send manual FCM messages.

---

## 🎨 Theme

| Element | Value |
|---|---|
| Primary | `#E07B39` (Warm Orange) |
| Background | `#FFF8EE` (Cream) |
| Surface variant | `#F5ECD7` (Beige) |
| Text primary | `#5C3D2E` (Dark Brown) |
| Text secondary | `#A0714F` (Light Brown) |

---

## 🛠 Tech Stack

- **Language**: Kotlin
- **UI**: Jetpack Compose + Material3
- **Architecture**: MVVM (ViewModel + StateFlow)
- **Backend**: Firebase (Auth + Realtime DB + FCM)
- **Build**: Gradle 8.2, compileSdk 34

---

## ⚠️ Troubleshooting

| Issue | Fix |
|---|---|
| `google-services.json` error | Replace placeholder file with real one from Firebase |
| Database permission denied | Check database rules; ensure user is authenticated |
| Build fails on first run | Sync Gradle → File → Sync Project with Gradle Files |
| FCM not working | Check google-services.json has correct `mobilesdk_app_id` |
| Admin can't log in | Ensure `isAdmin: true` is set in `/users/{uid}` in Firebase |

---

## 📄 License

MIT License — Free to use for educational projects.

---

*Built with ❤️ for college canteens. No more standing in queues!*
