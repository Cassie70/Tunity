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
**Total Duration:** 12m 35s

### Task_1_AudioPitchDetection: Implement audio permission handling, AudioRecord capture, low-frequency pitch detection algorithm (E1~41.2Hz to G2~98Hz), and ViewModel StateFlow pipeline.
- **Status:** COMPLETED
- **Updates:** Implemented RECORD_AUDIO permission, YIN low-frequency pitch detection algorithm optimized for bass guitar notes (E1 41.20Hz, A1 55.00Hz, D2 73.42Hz, G2 98.00Hz), AudioRecord capture engine, TunerViewModel with StateFlow<TunerUiState>, and verified unit tests pass and app builds cleanly with assembleDebug.
- **Acceptance Criteria:**
  - RECORD_AUDIO permission configured and handled
  - AudioRecord captures continuous audio stream
  - Pitch detection accurately identifies low frequencies E1, A1, D2, G2
  - ViewModel exposes real-time pitch state via StateFlow
- **Duration:** 6m 17s

### Task_2_TunerUIAndGauge: Build Jetpack Compose UI with a semicircular visual tuning gauge indicator and display for note name and frequency, connected to the ViewModel.
- **Status:** COMPLETED
- **Updates:** Implemented Jetpack Compose UI in TunerScreen and SemicircularTuningGauge with custom Canvas arc gauge, indicator circle moving left/right/center based on pitch cents offset, dynamic pitch colors, note & Hz display, and microphone permission launcher. Verified assembleDebug and tests pass.
- **Acceptance Criteria:**
  - Semicircular dial gauge component rendered with indicator moving flat (left), sharp (right), and centered (in-tune)
  - Display note name (E1, A1, D2, G2) and target frequency in Hz
  - UI stays responsive with continuous real-time audio state updates
- **Duration:** 4m 21s

### Task_3_RunAndVerify: Run the application, instruct critic_agent to verify application stability (no crashes), confirm alignment with user requirements, and report critical UI issues.
- **Status:** COMPLETED
- **Updates:** Verified application with critic_agent. App builds and deploys cleanly, launches without crashes, renders semicircular gauge with animated indicator knob, note badge (E1, A1, D2, G2), target frequency, and real-time detected Hz display. Permission handling is verified. All acceptance criteria met.
- **Acceptance Criteria:**
  - build pass
  - app does not crash
  - make sure all existing tests pass
  - critic_agent verifies application stability and responsiveness
  - confirm alignment with user requirements for bass tuner MVP
- **Duration:** 1m 57s

