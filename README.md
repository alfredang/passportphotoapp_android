# Passport Photo 📸 (Android)

<p><a href="https://play.google.com/store/apps/details?id=com.tertiaryinfotech.passportphotoapp"><img alt="Get it on Google Play" src="https://play.google.com/intl/en_us/badges/static/images/badges/en_badge_web_generic.png" height="80"></a></p>

> Passport photos, right the first time: checked against official rules, cropped to an official size and laid out on a 4×6 print. **100% on-device.**

![Platform](https://img.shields.io/badge/platform-Android%207%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?logo=kotlin&logoColor=white)
![Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white)
![ML Kit](https://img.shields.io/badge/Google-ML%20Kit-EA4335?logo=google&logoColor=white)
![License](https://img.shields.io/badge/license-MIT-green)
[![Get it on Google Play](https://img.shields.io/badge/Google%20Play-Get%20it%20now-34A853?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=com.tertiaryinfotech.passportphotoapp)

**[Get Tertiary Passport Photo on Google Play →](https://play.google.com/store/apps/details?id=com.tertiaryinfotech.passportphotoapp)** · package `com.tertiaryinfotech.passportphotoapp`

<p align="center">
  <img src="screenshot.png" alt="Passport Photo: home screen" width="300" />
</p>

The Android sibling of the iOS app [Tertiary Passport Photo](https://apps.apple.com/us/app/tertiary-passport-photo/id6782430909) — same features, built natively with Kotlin, Jetpack Compose, and Google ML Kit.

## ✨ Features

- **One-tap selfie capture** with a front-camera view and a head-positioning oval guide (CameraX).
- **Optional background replacement** using ML Kit selfie segmentation, for countries that accept it.
- **Distraction & noise filtering** — clutter behind you is removed with a soft, graded mask edge.
- **Face-aware cropping** that sizes and positions your head to official specifications (head height & eye line), using ML Kit face detection with real eye landmarks.
- **Per-country sizes** — pick your country (🇸🇬 Singapore by default) and the photo is cropped to that country's official passport dimensions.
- **300 DPI print-ready output** rendered at the exact pixel dimensions each authority expects (DPI stamped in EXIF).
- **4×6 inch print sheet** — lay out 1 to 6 photos (2 by default) on a standard 4×6 print, with spacing and dashed cutting guides.
- **Per-country edit rules** — Singapore, US, UK, EU, Australia and Canada reject digitally altered photos, so for these countries the photo is kept as taken (only cropped and resized) and the app warns if you switch on background replacement. India, China, Japan and Malaysia replace the background with white by default.
- **Photo check** — every result is checked for one face, head level and facing the camera, eyes open and a neutral expression, head size and position, even lighting, and a plain, light background, with what to fix. Links to the official rules for Singapore, the US and the UK.
- **Live camera coach** — a one-line hint (move closer, center your face, keep your head level, look straight at the camera) and a green oval when the pose is right.
- **Save to Gallery or Share** directly from the app.
- **Feedback & About tabs** — message us on WhatsApp, view app/developer info.
- **Privacy first** — every image is processed on-device. Nothing is uploaded.

## 📐 Supported Countries

The default is **Singapore (35 × 45 mm)**. Output pixel sizes are at 300 DPI.

| Country | Physical size | Output (300 DPI) |
|---------|---------------|------------------|
| 🇸🇬 Singapore *(default)* | 35 × 45 mm | 413 × 531 px |
| 🇺🇸 United States | 51 × 51 mm (2 × 2 in) | 602 × 602 px |
| 🇬🇧 United Kingdom | 35 × 45 mm | 413 × 531 px |
| 🇪🇺 EU / Schengen | 35 × 45 mm | 413 × 531 px |
| 🇦🇺 Australia | 35 × 45 mm | 413 × 531 px |
| 🇨🇦 Canada | 50 × 70 mm | 591 × 827 px |
| 🇮🇳 India | 35 × 45 mm | 413 × 531 px |
| 🇨🇳 China | 33 × 48 mm | 390 × 567 px |
| 🇯🇵 Japan | 35 × 45 mm | 413 × 531 px |
| 🇲🇾 Malaysia | 35 × 50 mm | 413 × 591 px |

## 🧠 How It Works

```
 Selfie  ──►  ML Kit selfie segmentation  ──►  Composite over white  ──►  Face-aware crop  ──►  Passport photo
             (background/clutter removed)      (per-pixel blend)         (head size + eye line)    (300 DPI)
```

For countries that reject edited photos (and whenever "Replace background with white" is off), steps 1 and 2 are skipped: the photo is only cropped and resized.

1. **Segment** — ML Kit `SelfieSegmenter` (single-image mode) produces a per-pixel person-confidence mask at full input resolution.
2. **Composite** — each pixel is blended over pure white by its confidence, giving a soft, natural cut-out edge.
3. **Crop** — ML Kit `FaceDetection` (accurate mode + landmarks) locates the face and eyes; the crop is scaled so the head fills the spec's target fraction and the eye line sits at the required height, padding with white where needed.
4. **Check** — ML Kit face detection (head Euler angles, eye-open and smiling probabilities) plus low-resolution brightness sampling of the face and background produce the photo check (`PhotoCheck.kt`). The live camera coach runs fast-mode face detection on CameraX preview frames (`LiveFaceCoach.kt`).

## 🏗️ Tech Stack

- **Kotlin 2.0** / **Jetpack Compose** (Material 3) — declarative, native UI (Android 7.0+, API 24)
- **Google ML Kit** — on-device selfie segmentation & face detection (models bundled, no network)
- **CameraX** — front-camera capture with lifecycle-aware binding
- **Android Photo Picker** — permissionless library import
- **MediaStore + FileProvider** — gallery save and share sheet

## 🚀 Getting Started

### Prerequisites
- **Android Studio** (Ladybug or newer) with JDK 17+
- Android SDK 36 (compile/target), device or emulator on **Android 7.0+ (API 24)**

### Build & Run

```bash
git clone https://github.com/alfredang/passportphotoapp_android.git
cd passportphotoapp_android

./gradlew :app:assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

Or open the folder in Android Studio and press **Run**.

> Segmentation works best with a real person in frame. The emulator has a simulated camera — use **Choose from Library** there.

### Release build

Release signing reads a gitignored `keystore.properties` at the project root:

```properties
RELEASE_STORE_FILE=/path/to/upload-keystore.jks
RELEASE_STORE_PASSWORD=...
RELEASE_KEY_ALIAS=...
RELEASE_KEY_PASSWORD=...
```

```bash
./gradlew :app:bundleRelease
# AAB: app/build/outputs/bundle/release/app-release.aab
```

## 📁 Project Structure

```
passportphotoapp_android/
├── app/
│   ├── build.gradle.kts                 # Module config + release signing
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── res/                         # Launcher icons, theme, FileProvider paths
│       └── java/com/tertiaryinfotech/passportphoto/
│           ├── MainActivity.kt          # App entry point
│           ├── PhotoSpec.kt             # Per-country sizes, edit policy and background rule
│           ├── PassportPhotoProcessor.kt# ML Kit face detection, segmentation + crop engine
│           ├── PhotoCheck.kt            # Photo checklist (pose, eyes, framing, lighting, background)
│           ├── LiveFaceCoach.kt         # Live pose coaching from camera frames
│           ├── PrintSheet.kt            # 4×6 in print-sheet layout and rendering
│           ├── ImageIO.kt               # Decode / save (300 DPI) / share helpers
│           └── ui/
│               ├── RootScreen.kt        # Bottom nav: Photo · Feedback · About
│               ├── MakePhotoScreen.kt   # Main flow: hero, country picker, background switch, actions
│               ├── HeroBanner.kt        # Home-screen banner with mock passport photos
│               ├── CameraScreen.kt      # CameraX capture + oval guide + live hint
│               ├── ResultScreen.kt      # Preview, photo check, single photo / 4×6 print, save & share
│               ├── FeedbackScreen.kt    # Feedback tab (WhatsApp)
│               ├── AboutScreen.kt       # About tab (app info, privacy policy & terms links)
│               └── Theme.kt             # Design tokens (Material 3)
├── gradle/libs.versions.toml            # Version catalog
├── CHANGELOG.md                         # Release notes (source of truth for Play)
└── PRIVACY.md                           # Privacy policy (on-device, no data collection)
```

## 🔒 Privacy

Passport Photo never sends your images anywhere. Capture, checks, background removal, cropping, and export all happen locally on your device. See [PRIVACY.md](PRIVACY.md) and the Tertiary Infotech [privacy policy](https://www.tertiaryinfotech.com/privacy) and [terms](https://www.tertiaryinfotech.com/terms).

## 🍎 iOS Version

The iOS app is available on the App Store: [Tertiary Passport Photo](https://apps.apple.com/us/app/tertiary-passport-photo/id6782430909).

## 🙏 Acknowledgements

- [Google ML Kit](https://developers.google.com/ml-kit) — on-device selfie segmentation & face detection
- [Jetpack Compose](https://developer.android.com/compose) & [CameraX](https://developer.android.com/media/camera/camerax)
- Developed by [Tertiary Infotech Academy Pte. Ltd.](https://www.tertiaryinfotech.com)

## 📄 License

MIT
