# Project Plan

Aplicación para afinar un bajo eléctrico con afinación estándar (E1 ~41.2 Hz, A1 ~55 Hz, D2 ~73.4 Hz, G2 ~98 Hz).
Características principales:
- Captura de audio mediante el micrófono del dispositivo.
- Detección de tono/frecuencia fundamental en tiempo real (procesamiento de audio con pitch detection para bajas frecuencias de bajo).
- UI sencilla en Jetpack Compose:
  - Indicador de afinación visual en forma de semicírculo (dial/indicador semicircular) con un círculo indicador central que se mueve hacia la izquierda (bemol/bajo) o derecha (sostenido/alto) según la desviación de frecuencia, y se centra exactamente cuando la afinación es correcta.
  - Muestra la frecuencia detectada en Hz en la parte inferior.
  - Muestra la nota objetivo/detectada (E1, A1, D2, G2).
- Arquitectura MVVM con StateFlow / Compose state.
- Manejo de permisos de micrófono (RECORD_AUDIO).

## Project Brief

# Project Brief: Electric Bass Tuner App (MVP)

## Features
1. **Microphone Audio Capture & Permission Handling**: Requests and manages `RECORD_AUDIO` runtime permissions to continuously capture device microphone audio streams.
2. **Real-Time Low-Frequency Pitch Detection**: Audio processing engine optimized to accurately detect low-frequency pitch signals for standard bass guitar strings (E1 ~41.2 Hz, A1 ~55 Hz, D2 ~73.4 Hz, G2 ~98 Hz).
3. **Semicircular Visual Tuning Gauge**: Interactive semicircular dial UI component with a moving indicator indicator circle that shifts left when flat, right when sharp, and aligns dead-center when correctly tuned.
4. **Note & Frequency Status Display**: Dynamic on-screen display highlighting the active detected note name (E1, A1, D2, G2) alongside the exact real-time frequency in Hertz (Hz).

## High-Level Tech Stack
- **Language**: Kotlin
- **UI Framework**: Jetpack Compose (Material 3)
- **Navigation & Adaptive Strategy**: Jetpack Navigation 3 (state-driven) and Compose Material Adaptive library
- **Architecture**: MVVM (Model-View-ViewModel) with `StateFlow` and Compose State
- **Concurrency & Data Streams**: Kotlin Coroutines & Flow
- **Audio Capturing & Processing**: Android `AudioRecord` API paired with low-frequency pitch detection logic

## Implementation Steps
**Total Duration:** 12h 30m 23s

### Task_1_InstrumentModelsAndPitchDetector: Implement InstrumentMode, TuningNote models, and update pitch detector to support dynamic frequency ranges for Bass (E1-G2, 30-140Hz) and Guitar (E2-E4, 70-360Hz).
- **Status:** COMPLETED
- **Updates:** Implemented InstrumentMode enum (BASS, GUITAR) with standard note sets (E1-G2 for bass, E2-E4 for guitar) and dynamic min/max frequency bounds. Refactored PitchDetector with sub-harmonic filtering and dynamic bounds. Added 19 unit tests that all pass cleanly.
- **Acceptance Criteria:**
  - InstrumentMode enum and TuningNote model created
  - Pitch detector configured with dynamic min/max frequency bounds based on active instrument
  - Unit tests pass for both bass and guitar note detection

### Task_2_ViewModelAndUIInstrumentSelector: Update TunerViewModel and TunerScreen to add Instrument Mode toggle (Bass / Guitar), update string reference chips, and connect state flow.
- **Status:** COMPLETED
- **Updates:** Implemented Instrument Mode Selector (SingleChoiceSegmentedButtonRow) in TunerScreen allowing users to switch between Bass and Guitar. Updated reference chips to dynamically display 4 bass notes or 6 guitar notes. Connected state management in TunerViewModel. All unit tests pass.
- **Acceptance Criteria:**
  - Instrument selector tab/segmented button rendered in TunerScreen
  - TunerViewModel handles instrument mode switching and resets pitch hold on switch
  - Reference note chips dynamically show 4 bass notes or 6 guitar notes
- **Duration:** 12h 28m 13s

### Task_3_VerificationAndTesting: Run unit tests, build assembleDebug, and instruct critic_agent to verify app deployment and instrument mode toggle.
- **Status:** COMPLETED
- **Updates:** Verified app with critic_agent on emulator. Multi-instrument support (Bajo and Guitarra toggle) tested cleanly without crashes. Verified 4 bass notes (E1, A1, D2, G2) and 6 guitar notes (E2, A2, D3, G3, B3, E4) render and toggle smoothly. All acceptance criteria met.
- **Acceptance Criteria:**
  - unit tests pass
  - assembleDebug succeeds
  - critic_agent verifies smooth toggle between Bass and Guitar without crashes
- **Duration:** 2m 10s

