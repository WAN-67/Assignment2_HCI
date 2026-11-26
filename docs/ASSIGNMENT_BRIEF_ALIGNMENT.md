# PawsConnect Assignment 2 Brief Alignment (`ITS 63504 / ITS 69904`)

This document aligns the official course brief (**Taylor's University — ITS 63504 / ITS 69904 Human Computer Interaction, Assignment 2**, Weightage: 40%, Hand-in: 13 December 2026 Week 12, source PDF `HCI_Assignment_2___Sept_2026_Revised-merged_-v3.pdf`) with the **PawsConnect** Android functional prototype inside `Assignment2HCI`.

---

## 1. What the Coursework Brief Actually Requires

From Sections **2.0**, **Phase 1–3**, and **3.0 Marking Scheme** of the brief:

1. **System Prototype Scope (Phase 2 Item 3 & Criterion 10.0 — 10 marks)**
   - The brief states: *"build a high fidelity alpha version prototype, beta version is not necessary"* across **minimum 15 UI-UX storyboard screens** covering **minimum 10 functional requirements** (`You do not need to develop beta version prototype in this assignment`, p. 2–4).
   - That means the **full 15+ screen ecosystem** (Home, Adoption, Playground, Shop, Profile, SOS map/tracking, login, etc.) only needs a **high-fidelity alpha UI-UX prototype** (such as clickable Figma screens + demonstration UI flow), NOT full production backends, payments, live video streaming, or real emergency dispatch.

2. **Visual & Audio Standard API UI Implementation (Phase 2 Item 4 & Criterion 9.0 — 10 marks, highlighted in brief)**
   - *"Design and develop a user interface that incorporates visual and audio techniques used for a local organisation using a standard Application Programming Interface (API), e.g. OpenGL, etc."*
   - In `Assignment2HCI`, the Rescue workflow directly satisfies this coded UI + visual/audio API requirement using standard Android platform APIs:
     - **Visual APIs**: Android 2D Graphics `Canvas`, `Paint`, `RectF`, and `ValueAnimator` (`ScannerOverlayView`), Material Components 3 (`MaterialButton`, `MaterialAlertDialogBuilder`), Android `BitmapFactory` / `Matrix` / `ExifInterface`, and Android Photo Picker (`PickVisualMedia`) + `TakePicture` via `FileProvider`.
     - **Audio APIs**: Android `MediaPlayer` + `AudioAttributes` (`SoundPlayer`) playing short species-matched audio clips (`res/raw/cat_meow.wav` and `res/raw/dog_bark.wav`).

3. **Technology Integration (Phase 1 Item 1, Phase 1 Item 6, Criterion 3.0 — 10 marks)**
   - The brief requires integrating at least **three (3) latest IT technologies** in the overall proposed PawsConnect architecture.
   - **What actually runs live in this Android functional prototype**:
     - **On-device Deep Learning / Machine Learning**: `Google AI Edge LiteRT` (`com.google.ai.edge.litert:litert:1.4.0`, 16 KB page-aligned TensorFlow Lite runtime) executing `pawsconnect_breed_model.tflite` (`FLOAT32 [1, 224, 224, 3]` -> `FLOAT32 [1, 37]`) offline on the device.
     - **Visual & Audio Platform APIs**: Custom Canvas scanner overlay graphics + EXIF/bitmap processing + Android `MediaPlayer` species audio interaction.
     - **Full Architecture vs Prototype Boundary**: Cloud backend, shelter databases, GPS map matching, volunteer dispatch, and other future technologies described in the report architecture belong to the **planned Beta version architecture** and **Figma alpha mockups**, NOT this offline three-screen Android prototype.

---

## 2. How the Implemented Three-Screen Android App Fits PawsConnect

| Screen | Role in `Assignment2HCI` | Brief / Rubric Alignment | Explicit Alpha Boundary |
| :--- | :--- | :--- | :--- |
| **Screen 1: Rescue Scanner** | Real gallery selection (`PickVisualMedia`), real camera capture (`TakePicture` + `FileProvider`), custom animated `ScannerOverlayView`, off-main-thread TFLite inference (`BreedClassifier`), plus visual 5-tab bottom nav bar matching Figma UI (`Home`, `Playground`, `SOS` active, `Shop`, `Profile`). | Core AI/ML feature, Nielsen's *Visibility of system status* (progress overlay + inline error/cancel feedback) & *Error prevention*, Criterion 9.0 custom visual Canvas overlay. Non-SOS nav tabs preserve the full-app UI navigation bar chrome. | Torch control omitted (`TakePicture` delegates to system camera). Non-SOS tabs open a clear prototype-scope notice rather than unbuilt screens. |
| **Screen 2: Animal Condition** | Displays undistorted preview, predicted `Species` (`Cat` / `Dog`) & formatted `Breed`, model-prediction disclaimer, one-time species-matched sound + `Replay` button, and three accessible options (`Injured`, `Healthy`, `Unsure` with both color/border and `"Selected"` badge/text state). | Real `MediaPlayer` Audio API interaction (Criterion 9.0), Nielsen's *Match between system and the real world* & *User control and freedom* (Back & Replay), accessibility compliance. `Next` disabled until a human-observed condition is selected. | Model predicts breed/species only — never claims injury diagnosis or unknown-animal confidence thresholds. |
| **Screen 3: Help** | Displays the same photo, predicted `Species` & `Breed`, and chosen `Condition` summary alongside `Find` (orange) and `SOS` (red) CTA buttons plus `Scan Another Animal`. | Preserves full flow continuity without stale state; allows editing condition via Back or starting a fresh scan. | `Find` and `SOS` show honest prototype notices (no GPS/Maps, no server calls, no fake emergency dispatch). |

---

## 3. Report & Academic Integrity Reminders (Pages 1, 7–12 of Brief)

- Attach the **Assignment 2 Cover Sheet** (`p. 1`) AND **Assessment Submission Declaration Form (`THE-ACA-FORM-ASD`)** (`pp. 7–12`) completed by every group member.
- Ensure **Section 6.2** and **Section 3.0 / Methodology** descriptions stay honest: distinguish what is actually implemented in the **Android Alpha Rescue Prototype** (3 screens + real TFLite + Camera/Gallery + Audio + Scanner Canvas) from what is shown in the **15+ screen Figma UI-UX Alpha Prototype** and **planned Beta Architecture**.
