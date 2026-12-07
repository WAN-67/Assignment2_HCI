# PawsConnect — Stray Animal Rescue & Breed Scanner (Android Prototype)

**PawsConnect** is an Android functional prototype built in **Java + XML Views + Material 3** with **on-device TensorFlow Lite (LiteRT)** breed classification. It helps users scan or upload a photo of a stray cat or dog, identify its species and breed offline, log its observed condition, and navigate to nearby shelters or an emergency volunteer SOS flow.

---

## Key Features

- **On-Device AI Breed Classification (`LiteRT 1.4.0`)**: Classifies **37 breeds** (12 cats + 25 dogs) offline using `pawsconnect_breed_model.tflite` (`FLOAT32 [1, 224, 224, 3]` -> `FLOAT32 [1, 37]`).
- **Low-Confidence Gate (`Not Detected!`)**: Computes probability via softmax and flags predictions `< 45%` as `Not Detected!` (for humans, objects, or unclear photos) without playing animal audio.
- **Species-Matched Audio Feedback**: Plays a short cat meow (`cat_meow.wav`) or dog bark (`dog_bark.wav`) on detection, with manual replay and automatic lifecycle cleanup.
- **Full End-to-End Prototype Flow**:
  - **Screen 1 — Rescue Scanner**: Camera capture (`FileProvider` full-res URI), Android Photo Picker gallery upload, torch notice, and animated scanner overlay.
  - **Screen 2 — Scan Result**: Undistorted photo preview, `Animal Detected!` / `Not Detected!` status, Species & Breed cards, audio replay, and 3-column condition selector (`Injured`, `Healthy`, `Unsure`).
  - **Screen 3 — Help**: Summary of photo, species, breed, and condition, plus **Find Nearby Clinics** and **Call For Help (SOS)**.
  - **Nearby Shelters (Demo)**: Static map + 3 nearby vet clinics with ratings, distance, and direction actions.
  - **Emergency SOS (4-Step Demo)**: `Request for Help` -> `Location Shared / Searching` -> `Volunteer Found` -> `Volunteer Location`.
  - **Bottom Navigation Tabs (Demo)**: Switchable demo screens for **Home**, **Playground**, **SOS** (Scanner), **Shop**, and **Profile**.

---

## Project Structure & File Roles

```text
app/src/main/
├── assets/
│   ├── pawsconnect_breed_model.tflite   # On-device MobileNetV2-based 37-breed model
│   ├── labels.txt                       # Ordered 37 breed labels (must stay unsorted)
│   ├── breed_species.json               # Maps each raw breed key to "Cat" or "Dog"
│   └── sample_gallery/                  # 38 bundled test pet photos auto-seeded to gallery
├── res/
│   ├── raw/                             # cat_meow.wav, dog_bark.wav
│   ├── layout/                          # XML layouts for all screens & demo tabs
│   └── drawable/                        # Vector icons, selector cards, demo maps & clinics
└── java/com/example/assignment2hci/
    ├── MainActivity.java                # Single-activity host, edge-to-edge insets, Fragment nav
    ├── ml/
    │   ├── BreedClassifier.java         # TFLite interpreter, RGB preprocessing, softmax & threshold
    │   ├── AssetLabelMapper.java        # Loads labels.txt & breed_species.json; argmax lookup
    │   ├── BreedFormatter.java          # Formats raw keys (e.g. shiba_inu -> Shiba Inu)
    │   └── ModelMetadata.java           # Holds validated input/output tensor metadata
    ├── media/
    │   ├── ImageUtils.java              # OOM-safe sampling, EXIF rotation, temp file storage
    │   ├── SampleGallerySeeder.java     # Auto-seeds 38 sample photos into Pictures/PawsConnect
    │   └── SoundPlayer.java             # MediaPlayer wrapper for species audio + replay
    ├── model/
    │   ├── PredictionResult.java        # Immutable result (breed, species, confidence, detected)
    │   └── AnimalCondition.java         # Enum: INJURED, HEALTHY, UNSURE
    └── ui/
        ├── RescueViewModel.java         # Holds UI state, runs background inference, manages audio
        ├── RescueUiState.java           # Immutable state snapshot across screens
        ├── RescueScannerFragment.java   # Screen 1: Camera, Photo Picker, bottom nav
        ├── AnimalConditionFragment.java # Screen 2: Scan Result & condition selection
        ├── HelpSummaryFragment.java     # Screen 3: Summary + Shelters / SOS navigation
        ├── NearbySheltersFragment.java  # Demo clinic map & clinic cards
        ├── EmergencySosFragment.java    # 4-step Emergency SOS volunteer demo flow
        ├── DemoTabFragment.java         # Reusable controller for Home, Playground, Shop, Profile
        └── ScannerOverlayView.java      # Custom animated viewfinder brackets & scan line
```

---

## Setup & Running Locally (Reproducing the Exact Emulator & Gallery)

Follow these steps to open and run the exact same environment as the demo:

1. **Install Required Tools**:
   - **Android Studio** (Meerkat / Narwhal or newer, with bundled **JDK 11+** / JBR).
   - **Android SDK Components** (in Android Studio → `Settings` → `Languages & Frameworks` → `Android SDK`):
     - **SDK Platform**: Android **API 36** (`compileSdk 36`, `targetSdk 36`, `minSdk 24`).
     - **SDK Tools**: Android SDK Build-Tools 36, Android Emulator, Android SDK Platform-Tools.
2. **Clone & Open Project**:
   - Clone this repository and open the root folder in Android Studio (`File` → `Open...`).
   - Wait for **Gradle Sync** to finish (uses Gradle `9.4.1`, AGP `9.2.1`, LiteRT `1.4.0` configured in `gradle/libs.versions.toml`).
3. **Create / Open the Matching Emulator (`Pixel 4`)**:
   - Open **Device Manager** (right sidebar or `Tools` → `Device Manager`).
   - Click **`+` (Create Virtual Device)** → select **Phone** → **`Pixel 4`** → **Next**.
   - Select the latest **Google Play / Google APIs x86_64** system image (API 35 / 36 / 37) → **Finish**.
   - Click **▶ (Start)** on `Pixel_4` and wait for the Android home screen to finish booting.
   - *(Tip: If the emulator screen does not appear, open `View` → `Tool Windows` → `Running Devices` in Android Studio.)*
4. **Run the App**:
   - Select **`app`** and **`Pixel_4`** in the top toolbar, then click **Run ▶** (or run `.\gradlew.bat assembleDebug installDebug` in Terminal).
   - On first launch, `SampleGallerySeeder` automatically copies all **38 pet photos** from `app/src/main/assets/sample_gallery/` into `Pictures/PawsConnect/` on the emulator (with `dog_pomeranian_featured.jpg` pinned at the top), so tapping **Upload** immediately displays the same test gallery.
5. **Run Unit Tests (Optional)**:
   ```powershell
   .\gradlew.bat testDebugUnitTest
   ```

---

## Steps to Navigate the App

1. **Launch App (`Rescue Scanner`)**:
   - Tap **Upload** to pick an animal photo from the system Photo Picker, or tap the **Paw Shutter Button** to take a photo with the camera.
   - Use the **Bottom Navigation Bar** (`Home`, `Playground`, `SOS`, `Shop`, `Profile`) to preview each section's demo screen; tap the center red **SOS** button anytime to return to the scanner.
2. **Scan Result (`AnimalConditionFragment`)**:
   - View the image, `Animal Detected!` (or `Not Detected!`), predicted **Species**, and **Breed**.
   - Tap **Replay Sound** to hear the species sound again (hidden if `Not Detected!`).
   - Select one condition (**Injured**, **Healthy**, or **Unsure**) to enable **Next**.
3. **Help (`HelpSummaryFragment`)**:
   - Review the photo, Species, Breed, and Condition together.
   - Tap **Find Nearby Clinics** -> opens **Nearby Shelters** (map + clinic list).
   - Tap **Call For Help (SOS)** -> opens the 4-step **Emergency SOS** flow (`Send SOS` -> `Searching` -> `Volunteer Found` -> `Volunteer Location`).
   - Tap **Scan Another Animal** to reset state and start a new scan.

---

## Important Code Parts

### 1. On-Device Inference & `Not Detected!` Gate (`BreedClassifier.java`)
- **Input Contract**: The model expects `FLOAT32 [1, 224, 224, 3]` RGB pixels in the **`0..255`** range (rescaling is baked into the model, so pixels are not divided by `255`).
- **Probability & Threshold**: `computeTopProbability()` checks if outputs are already normalized probabilities (`sum ~ 1.0`) or applies numerically stable softmax if logits. Any prediction below **`0.45f` (45%)** sets `detected = false`, causing the UI to display **`Not Detected!`**.

### 2. Memory-Safe Image Loading & EXIF Rotation (`ImageUtils.java`)
- Uses `BitmapFactory.Options` (`inJustDecodeBounds` + `inSampleSize`) to decode gallery/camera photos safely without `OutOfMemoryError`.
- Reads EXIF orientation tags via `ExifInterface` so rotated camera/gallery photos are upright before display and inference.

### 3. Unidirectional State & Background Execution (`RescueViewModel.java`)
- Inference runs off the main thread via `ExecutorService` while UI updates flow through `LiveData<RescueUiState>`.
- Navigation events use single-shot `Event<T>` wrappers so screen rotation or back-stack changes do not re-trigger navigation or duplicate sound playback.
