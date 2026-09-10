# Dubly-Ai-App

**Studio AI Translation** is a modern Android application leveraging Artificial Intelligence to automatically dub and translate videos into multiple languages. Users can upload local video files or paste direct **YouTube** links to generate natural-sounding voiceovers with real-time session tracking.

🔗 **Live on Google Play**  
https://play.google.com/store/apps/details?id=com.a2004256_ahmedmohamed.studioaitranslation

---

## ✨ Key Features

* 🤖 **AI-Powered Dubbing:** Seamless integration with **ElevenLabs API** for high-quality, realistic voice translation in multiple target languages.
* 🎥 **Multi-Source Video Input:** Supports both local video uploads from device storage and direct **YouTube** video links.
* ⚡ **Smart Video Processing:** Automatically converts and normalizes local videos to standard `MP4` format using **AndroidX Media3 Transformer**.
* 🔐 **Authentication & Account Management:** 
  * Quick and secure authentication powered by **Firebase Auth** (Google Sign-In).
  * User profile customization and account management synced with **Firebase Realtime Database**.
* 💎 **In-App Purchases (Dubbing Minutes):** Integrated billing system allowing users to purchase additional dubbing minutes/points directly within the app.
* 📊 **Real-Time Upload & Progress Tracking:** Live display of upload percentage, speed (`MB/s`), total file size, and dubbing progress.
* 🎯 **Dynamic Credit System:** Dynamically calculates video duration in seconds and deducts corresponding credits from the user's balance.
* 📥 **Video Downloader:** Direct downloading of completed dubbed videos to the device's storage using **DownloadManager**.

---

## 🗺️ Roadmap & Upcoming Features

- [ ] 👥 **Invite-a-Friend (Referral System):** Earn bonus dubbing minutes by inviting friends to join the app.
- [ ] 🌐 **Expanded Language Support:** Adding more regional accents and voice customization models.
- [ ] 🎨 **Enhanced UI Themes:** Dark/Light mode customization options.

---

## 🛠️ Tech Stack

* **Language:** [Kotlin](https://kotlinlang.org/)
* **UI Framework:** [Jetpack Compose](https://developer.android.com/jetpack/compose) (Modern Declarative UI)
* **Architecture:** MVVM (Model-View-ViewModel) + Clean Architecture principles
* **Asynchronous & State Management:** Kotlin Coroutines, StateFlow, LiveData
* **Networking & Billing:** Retrofit2, OkHttp3, Google Play Billing Library
* **Backend & Database:**
  * Firebase Authentication (Google Auth)
  * Firebase Realtime Database
* **Media Processing:**
  * AndroidX Media3 Transformer
  * MediaMetadataRetriever
* **Utilities:** DocumentFile API, DownloadManager

---

## 🏗️ Project Structure

```text
com.a2004256_ahmedmohamed.studioaitranslation/
│
├── models/           # Data models (UserModel, DubbingResponse, etc.)
├── repository/       # Repository layer handling API, Firebase & Billing
├── utils/            # Media converters & upload monitors (VideoConverter, ProgressRequestBody)
├── viewmodels/       # UI state management & business logic (HomeViewModel, AuthViewModel)
└── ui/               # Jetpack Compose UI screens and components
