# Section 6.2 Factual Evidence — PawsConnect Rescue Android Prototype

All items below reflect only what is actually implemented, stored, built, and observed in `C:\Users\cwany\AndroidStudioProjects\Assignment2HCI` (APK: `app/build/outputs/apk/debug/app-debug.apk`).

---

## 6.2.1 Core Rescue UI & System Flow Implemented
1. **Screen 1 — `Rescue Scanner` (`RescueScannerFragment`, `fragment_rescue_scanner.xml`)**:
   - Presents the PawsConnect brand header (`PawsConnect` + `Rescue Scanner`), rounded cream scanner card with custom `ScannerOverlayView`, `Upload` primary button, circular camera shutter button, and visual 5-tab bottom bar (`Home`, `Playground`, active `SOS`, `Shop`, `Profile`).
   - Supports gallery image selection via Android Photo Picker (`PickVisualMedia`, `ImageOnly`) without broad storage permissions, and camera capture via `TakePicture` + `FileProvider` (`${applicationId}.fileprovider`).
   - Handles Photo Picker / camera cancellation (`Selection cancelled. Ready when you are.`), unreadable/corrupted image files (`Unable to read that image. Please choose a valid JPG/PNG photo and try again.`), and displays an inline loading state (`Analyzing animal photo on device...`) with buttons disabled and placeholder hidden to prevent overlap.
2. **Screen 2 — `Animal Condition` (`AnimalConditionFragment`, `fragment_animal_condition.xml`)**:
   - Displays the EXIF-oriented undistorted preview (`scaleType="fitCenter"`), pale cream `Animal Classification` card with `Species` (`Cat` or `Dog`) and human-readable `Breed`, unobtrusive prediction disclaimer (`On-device model prediction — please verify visually as predictions may be incorrect.`), species sound replay button (`Replay Cat Sound` / `Replay Dog Sound`), and three condition cards (`Injured`, `Healthy`, `Unsure`).
   - Selection state is communicated via border/tint color, `"Selected"` text badge, and checkmark badge (`ic_check_circle`); `Next` stays disabled until one condition is chosen.
3. **Screen 3 — `Help` (`HelpSummaryFragment`, `fragment_help_summary.xml`)**:
   - Preserves the same preview photo, predicted `Species` and `Breed`, and chosen `Condition` (`Injured`, `Healthy`, or `Unsure`).
   - Provides orange `Find` and red `SOS` buttons (both clearly disclose that shelter search and emergency dispatch/volunteer tracking are outside this three-screen prototype) and `Scan Another Animal`, which resets state and returns cleanly to Screen 1.

## 6.2.2 On-Device Machine Learning Pipeline (`LiteRT` / TensorFlow Lite)
- **Dependency**: `com.google.ai.edge.litert:litert:1.4.0` (16 KB ELF page-aligned compatible).
- **Bundled Assets (`app/src/main/assets/`)**:
  - `pawsconnect_breed_model.tflite`
  - `labels.txt` (37 breed keys in exact original order; does not contain `golden_retriever`)
  - `breed_species.json` (maps all 37 breed keys to `Cat` or `Dog`)
- **Execution & Validation (`BreedClassifier`, `AssetLabelMapper`, `BreedFormatter`, `RescueViewModel`)**:
  - Inference runs off the UI thread on a background `Executors.newSingleThreadExecutor()` in `RescueViewModel`.
  - Validates `FLOAT32 [1, 224, 224, 3]` input (RGB pixels `0..255`; rescaling happens inside the model) and `FLOAT32 [1, 37]` output matching 37 labels and JSON keys.
  - Converts snake_case breed labels (`shiba_inu` -> `Shiba Inu`) while preserving original keys for `Cat`/`Dog` lookup.
  - Strictly scoped to breed/species prediction: does **not** perform injury diagnosis, backend API calls, database storage, or artificial "unknown animal" confidence thresholds.

## 6.2.3 Standard Visual & Audio API Integration (Course Brief Criterion 9.0)
- **Visual APIs**:
  - Custom 2D graphics (`Canvas`, `Paint`, `RectF`, `ValueAnimator`) in `ScannerOverlayView` drawing corner viewfinder brackets and animated scan line motion.
  - Material Components 3 (`MaterialButton`, `MaterialAlertDialogBuilder`), edge-to-edge system-bar inset handling (`EdgeToEdge.enable`, `WindowInsetsCompat.Type.systemBars()`), and `ExifInterface` orientation normalization (`ImageUtils`).
- **Audio APIs (`SoundPlayer`)**:
  - Uses Android `MediaPlayer` + `AudioAttributes` (`USAGE_ASSISTANCE_SONIFICATION`, `CONTENT_TYPE_SONIFICATION`) with CC0 local WAV clips (`res/raw/cat_meow.wav`, `res/raw/dog_bark.wav`).
  - Uses `SavedStateHandle` sequence tracking (`classificationSequenceId` vs `lastAutoPlayedSequenceId`) so species sound plays once on arrival at Screen 2, can be replayed manually via button press, and does not replay unexpectedly on screen rotation or Back navigation from Screen 3.

## 6.2.4 Observed Verification Evidence (After Final Code Edit)
- **JVM Unit Tests** (`BreedClassifierHelpersTest`: 5/5 passed; `ExampleUnitTest`: 1/1 passed): validated label formatting, exact 37-label ordering & exclusion of `golden_retriever`, argmax score selection, mismatch rejection, and `AnimalCondition` parsing.
- **Android Instrumented Tests on `Pixel_4(AVD) - 17`** (`BreedClassifierInstrumentedTest`: 2/2 passed; `ExampleInstrumentedTest`: 1/1 passed): validated real `pawsconnect_breed_model.tflite` tensor metadata (`FLOAT32 [1, 224, 224, 3]` -> `FLOAT32 [1, 37]`), 37-label mapping, non-NaN classification on bitmap input, and readability of `R.raw.cat_meow` and `R.raw.dog_bark`.
- **Android Lint**: 0 errors, 0 `Aligned16KB` warnings (19 minor informational warnings).
- **Emulator End-to-End Runs (`Pixel_4(AVD) - 17`, `AndroidRuntime:E` empty)**:
  - Verified Camera capture (`TakePicture` + `FileProvider`) -> Screen 2 (`Species: Cat`, `Breed: British Shorthair`) + `SoundPlayer` playback.
  - Verified Photo Picker cancellation, corrupt JPG error banner, and non-SOS bottom navigation prototype dialog (`Playground`).
  - Verified Cat gallery photo (`abyssinian_test.jpg` -> `Species: Cat`, `Breed: Abyssinian`, `Injured` -> Screen 3 -> Back -> `Healthy` -> `Scan Another Animal`) plus single auto-play, manual replay, and zero extra replay on rotation or Back.
  - Verified Dog gallery photo (`shiba_test.jpg` -> `Species: Dog`, `Breed: Shiba Inu`, `Unsure` -> Screen 3) clears prior condition selection and switches `SoundPlayer` audio to `dog_bark`.
- **Visual Screenshot Evidence (`docs/screenshots/`)**:
  - `docs/screenshots/screen1_rescue_scanner.png` — Screen 1 idle scanner + bottom bar
  - `docs/screenshots/screen1_loading_check.png` — Screen 1 analyzing overlay without overlapping text
  - `docs/screenshots/screen2_animal_condition_cat.png` — Screen 2 Cat prediction (`Abyssinian`), undistorted preview, replay button, and above-the-fold `Next`
  - `docs/screenshots/screen3_help_cat.png` — Screen 3 Cat summary (`Condition: Injured`) + `Find` / `SOS` / `Scan Another Animal`
  - `docs/screenshots/screen2_animal_condition_dog.png` — Screen 2 Dog prediction (`Shiba Inu`), cleared condition selection
  - `docs/screenshots/screen3_help_dog.png` — Screen 3 Dog summary (`Condition: Unsure`)
