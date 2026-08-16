# Dubly-Ai-App

**Studio AI Translation** is a modern Android application leveraging Artificial Intelligence to automatically dub and translate videos into multiple languages. Users can choose local video files from their devices or paste direct **YouTube** links to generate natural-sounding voiceovers while keeping a smooth, real-time user experience.

---

## ✨ Key Features

* 🤖 **AI-Powered Dubbing:** Seamless integration with **ElevenLabs API** for high-quality, realistic voice translation.
* 🎥 **Multi-Source Support:** Accepts local video uploads from device storage or direct **YouTube** video links.
* ⚡ **Media Conversion:** Automatically converts and compresses local videos into standard `MP4` format using **AndroidX Media3 Transformer**.
* 📊 **Real-Time Upload & Progress Tracking:** Live display of upload percentage, real-time speed (`MB/s`), total size, and session status synced via **Firebase Realtime Database**.
* 🎯 **Points & Analytics System:** Dynamically deducts points based on video duration in seconds and tracks user statistics (dubbed videos count & time saved).
* 🔐 **Authentication & Security:** Secure login via **Google Sign-In** powered by **Firebase Authentication**.
* 📥 **Video Downloader:** Direct downloading of completed dubbed videos to the device's Downloads folder via **DownloadManager**.

---

## 🛠️ Tech Stack

* **Language:** [Kotlin](https://kotlinlang.org/)
* **UI Framework:** [Jetpack Compose](https://developer.android.com/jetpack/compose) (Modern Declarative UI)
* **Architecture:** MVVM (Model-View-ViewModel) + Clean Architecture principles
* **Asynchronous & State Management:** Kotlin Coroutines, StateFlow, LiveData
* **Networking:** Retrofit2, OkHttp3 (with Custom Progress Request Body)
* **Backend & Cloud:**
  * Firebase Authentication (Google Sign-In)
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
├── repository/       # Repository layer handling API & Firebase operations
├── utils/            # Media converters & upload monitors (VideoConverter, ProgressRequestBody)
├── viewmodels/       # UI state management & business logic (HomeViewModel, AuthViewModel)
└── ui/               # Jetpack Compose UI screens and components
