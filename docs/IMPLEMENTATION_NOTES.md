# PawsConnect Android Functional Prototype — Implementation Notes

## 1. Project & Scope Summary
- **Project Location**: `C:\Users\cwany\AndroidStudioProjects\Assignment2HCI`
- **Package / Application ID**: `com.example.assignment2hci` (`minSdk = 24`, `targetSdk = 36`, `compileSdk = 36.1`, Java + XML Views + Material 3)
- **Strict 3-Screen Functional Scope**:
  1. **Screen 1 — Rescue Scanner** (`RescueScannerFragment`):
     - Gallery photo selection via Android system Photo Picker (`ActivityResultContracts.PickVisualMedia`, `ImageOnly`) with zero broad storage permissions (`READ_EXTERNAL_STORAGE` / `READ_MEDIA_IMAGES` omitted).
     - Camera capture via `ActivityResultContracts.TakePicture` writing a full-resolution photo into app cache (`res/xml/file_paths.xml`, `cache/camera/`) exposed through `FileProvider` (`${applicationId}.fileprovider`).
     - Custom animated `ScannerOverlayView` using Android 2D `Canvas`, `Paint`, `RectF`, and `ValueAnimator`.
     - Explicit handling of picker/camera cancellation, missing camera activity, and corrupted/unreadable images via the inline feedback banner.
     - Torch control omitted cleanly because `TakePicture` delegates camera UI to the system camera app.
     - Visual 5-tab bottom navigation bar (`Home`, `Playground`, active `SOS`, `Shop`, `Profile`) preserved for prototype visual fidelity; non-`SOS` tabs show an honest prototype-scope dialog.
     - Loading state hides the placeholder text/icon (`INVISIBLE`) while showing `Analyzing animal photo on device...` so text never overlaps.
  2. **Screen 2 — Animal Condition** (`AnimalConditionFragment`):
     - Displays the undistorted animal preview (`scaleType="fitCenter"`), pale cream `Animal Classification` card (`Species`, formatted `Breed`, unobtrusive prediction disclaimer), and species-matched sound interaction.
     - Plays short species sound (`res/raw/cat_meow.wav` for `Cat`, `res/raw/dog_bark.wav` for `Dog`) automatically once per new classification (`classificationSequenceId` / `lastAutoPlayedSequenceId` persisted in `SavedStateHandle`), plus an explicit `Replay Cat Sound` / `Replay Dog Sound` button; does not auto-replay on screen rotation or Back navigation from Screen 3.
     - Three accessible condition choices (`Injured`, `Healthy`, `Unsure`), each indicated by border/tint, an explicit `"Selected"` text badge, and a checkmark icon (`ic_check_circle`). `Next` stays disabled until a condition is chosen.
  3. **Screen 3 — Help / Classification Summary** (`HelpSummaryFragment`):
     - Carries over the same undistorted image, predicted species and breed, and selected `Condition`.
     - `Find` (orange) and `SOS` (red) open honest prototype-scope notices (no GPS/Maps, shelter database, backend server, or emergency dispatch).
     - `Scan Another Animal` clears the active prediction, condition, and audio state before returning to Screen 1; system/header Back returns to Screen 2 with selection preserved.

## 2. On-Device ML Contract & Asset Placement
- **ML Runtime**: Google AI Edge LiteRT `com.google.ai.edge.litert:litert:1.4.0` (16 KB ELF page-aligned compatible with Android 16/17 16 KB page-size emulators/devices).
- **Model & Metadata Assets (`app/src/main/assets/`)**:
  - `app/src/main/assets/pawsconnect_breed_model.tflite` (uncompressed via `androidResources { noCompress += "tflite" }`)
  - `app/src/main/assets/labels.txt` (37 breed keys in exact original index order; excludes `golden_retriever`)
  - `app/src/main/assets/breed_species.json` (maps all 37 breed keys to `Cat` or `Dog`)
- **Verified Tensor Contract (`BreedClassifier`)**:
  - Input: `FLOAT32 [1, 224, 224, 3]` RGB, raw channel values `0..255` (model handles rescaling internally; input is **not** normalized or divided by 255 in app code).
  - Output: `FLOAT32 [1, 37]`.
  - Preprocessing & Formatting:
    - Original preview image is decoded bounded (`MAX_PREVIEW_DIMENSION`) and EXIF-rotated (`ExifInterface`) into app files (`files/captures/`) without stretching.
    - A separate `224x224` bitmap feeds `BreedClassifier` off the main thread (`Executors.newSingleThreadExecutor()`).
    - Top output score index is resolved via `AssetLabelMapper.findBestScoreIndex(...)` against exact `labels.txt` order, mapped to `Cat`/`Dog`, and formatted for display via `BreedFormatter.formatBreedName(...)` (e.g., `shiba_inu` -> `Shiba Inu`).

## 3. Audio Assets & Sources (`app/src/main/res/raw/`)
- `app/src/main/res/raw/cat_meow.wav` — CC0-licensed Siamese cat meow audio (`Wikimedia Commons — File:Meow_of_a_Siamese_cat_-_freemaster2.wav`), trimmed locally to ~2.0 s PCM WAV (`88200` frames at `44100 Hz` observed via `AudioTrack` during playback).
- `app/src/main/res/raw/dog_bark.wav` — CC0-licensed dog bark audio (`OpenGameArt — https://opengameart.org/content/dog-barking-mono`, ~2.04 s mono WAV).
- Playback uses `android.media.MediaPlayer` with `AudioAttributes` (`USAGE_ASSISTANCE_SONIFICATION`, `CONTENT_TYPE_SONIFICATION`) inside `SoundPlayer`, releasing any active player before starting a new clip or on teardown.

## 4. Key Source & Documentation Files
- **Build & Manifest**:
  - `gradle/libs.versions.toml`, `app/build.gradle.kts`
  - `app/src/main/AndroidManifest.xml`, `app/src/main/res/xml/file_paths.xml`
- **Application Code (`app/src/main/java/com/example/assignment2hci/`)**:
  - `MainActivity.java`
  - `ml/BreedClassifier.java`, `ml/AssetLabelMapper.java`, `ml/BreedFormatter.java`, `ml/ModelMetadata.java`
  - `media/ImageUtils.java`, `media/SoundPlayer.java`
  - `model/AnimalCondition.java`, `model/PredictionResult.java`
  - `ui/RescueViewModel.java`, `ui/RescueUiState.java`, `ui/Event.java`, `ui/ScannerOverlayView.java`
  - `ui/RescueScannerFragment.java`, `ui/AnimalConditionFragment.java`, `ui/HelpSummaryFragment.java`
- **Layouts & Resources (`app/src/main/res/`)**:
  - `layout/activity_main.xml`, `layout/fragment_rescue_scanner.xml`, `layout/fragment_animal_condition.xml`, `layout/fragment_help_summary.xml`
  - `values/colors.xml`, `values/strings.xml`, `values/themes.xml`, `color/selector_primary_button_bg.xml`
  - Vector drawables & shape selectors under `drawable/`
- **Tests**:
  - JVM Unit Tests: `app/src/test/java/com/example/assignment2hci/BreedClassifierHelpersTest.java`, `ExampleUnitTest.java`
  - Instrumented Tests: `app/src/androidTest/java/com/example/assignment2hci/BreedClassifierInstrumentedTest.java`, `ExampleInstrumentedTest.java`
- **Assignment Reference & Alignment Docs (`docs/`)**:
  - `docs/materials/HCI_Assignment_2___Sept_2026_Revised-merged_-v3.pdf`
  - `docs/ASSIGNMENT_BRIEF_ALIGNMENT.md`
  - `docs/REPORT_6_2_EVIDENCE.md`
  - `docs/screenshots/` (`screen1_rescue_scanner.png`, `screen1_loading_check.png`, `screen2_animal_condition_cat.png`, `screen3_help_cat.png`, `screen2_animal_condition_dog.png`, `screen3_help_dog.png`)

## 5. Verification Results (Observed After Final Edit)
- **Gradle Verification (`testDebugUnitTest assembleDebug installDebug lintDebug connectedDebugAndroidTest --offline --no-daemon`)**:
  - Exited with code `0` (`BUILD SUCCESSFUL`).
  - **JVM Unit Tests** (`app/build/test-results/testDebugUnitTest/`):
    - `BreedClassifierHelpersTest`: **5 passed, 0 failed, 0 skipped**.
    - `ExampleUnitTest`: **1 passed, 0 failed, 0 skipped**.
  - **Android Instrumentation Tests on `Pixel_4(AVD) - 17`** (`app/build/outputs/androidTest-results/connected/debug/TEST-Pixel_4(AVD) - 17-_app-.xml`):
    - `BreedClassifierInstrumentedTest.speciesAudioResources_arePresentAndReadable`: **passed**
    - `BreedClassifierInstrumentedTest.tfliteModel_validatesTensorContractAndMapsAll37Labels`: **passed**
    - `ExampleInstrumentedTest.useAppContext`: **passed**
    - Total: **3 passed, 0 failed, 0 skipped**.
  - **Android Lint** (`app/build/reports/lint-results-debug.xml`):
    - **0 errors**, **0 `Aligned16KB` warnings**; 19 minor informational warnings (`OldTargetApi`, `UnusedAttribute` for API 31 `clipToOutline` on `minSdk = 24`, `AndroidGradlePluginVersion`, `GradleDependency`, `UseCompoundDrawables`, `Overdraw`, `UnusedResources`).
- **End-to-End Emulator Verification on `Pixel_4(AVD) - 17` (Reinstalled `app-debug.apk` & Verified End-to-End)**:
  - **Camera Flow (`TakePicture` + `FileProvider`)**: Launched `com.android.camera2`, captured shutter photo, confirmed `Done` -> off-main-thread LiteRT inference logged `Loaded TFLite model: Input=FLOAT32 [1, 224, 224, 3], Output=FLOAT32 [1, 37], Labels=37`, navigated to Screen 2 (`Species: Cat`, `Breed: British Shorthair`), and triggered `SoundPlayer` (`Playing species audio for Cat`).
  - **Gallery Cancel & Corrupt Image Error**: Verified `Playground` bottom-nav prototype dialog, Photo Picker cancellation (`Selection cancelled. Ready when you are.`), and corrupt image handling (`Unable to read that image. Please choose a valid JPG/PNG photo and try again.`).
  - **Cat Flow & Audio State Guards (`abyssinian_test.jpg`)**: Verified clean non-overlapping loading overlay (`screen1_loading_check.png`), Screen 2 prediction (`Species: Cat`, `Breed: Abyssinian`), 1 automatic `SoundPlayer` play on arrival, 2nd play on manual `Replay Cat Sound`, portrait-landscape-portrait rotation preserving state with **no** duplicate audio play, accessible `Selected` badge enabling `Next`, Screen 3 (`Help`) summary (`Condition: Injured`), `Find` & `SOS` prototype dialogs, Back navigation preserving `Injured` with **no** extra audio replay, and condition change (`Healthy`) reflected on Screen 3.
  - **Dog Flow & Non-Stale Reset (`shiba_test.jpg`)**: Tapping `Scan Another Animal` returned to Screen 1; selecting `shiba_test.jpg` updated prediction cleanly to `Species: Dog`, `Breed: Shiba Inu`, cleared prior condition (`Next` disabled, 0 `Selected` badges), switched audio playback to `dog_bark` (`Playing species audio for Dog`), and carried `Condition: Unsure` to Screen 3 with zero `AndroidRuntime` errors.

## 6. Build Output & Running in Android Studio
- **Debug APK**: `C:\Users\cwany\AndroidStudioProjects\Assignment2HCI\app\build\outputs\apk\debug\app-debug.apk`
- **Opening & Running**: Open `C:\Users\cwany\AndroidStudioProjects\Assignment2HCI` in Android Studio, select an emulator or Android device (`minSdk 24+`), and click **Run 'app'**.
- **Troubleshooting Note on Avast Antivirus + Gradle CLI**: If you add or refresh online Gradle dependencies from CLI on a Windows machine running Avast Web/Mail Shield, JBR's default truststore may report `PKIX path building failed` unless Avast HTTPS Scanning is configured or the root cert is trusted for Gradle; cached/offline builds inside Android Studio IDE or `--offline` work without network access.
