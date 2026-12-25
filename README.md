# SignBridge ISL · Android Accessibility & Communication

**[Interactive web lab](https://signbridge-isl-live-lab.orangehamster8.chatgpt.site)** — Browser-based port of the trained DTW matcher on held-out research landmark sequences. Not the native Android app, camera interpreter, or a continuous sign-language translator.

**An Android-first, offline Indian Sign Language (ISL) communication research prototype.**  
MCA in AI & Data Science portfolio project: on-device computer vision, isolated-sign recognition, speech, and human-confirmed messages.

![Original Android interface design mockup](docs/SignBridge-ISL-preview.png)

*The image is the original design mockup, not a screenshot of the current running app.*

## 23-second demo walkthrough

[![SignBridge verified model test preview — click to watch the full video](docs/SignBridge-ISL-Demo-Preview.gif)](docs/SignBridge-ISL-Demo.mp4)

[▶ Watch the full demo (MP4)](docs/SignBridge-ISL-Demo.mp4)

The walkthrough shows the **actual held-out Hello and Thank you research clips and measured cloud-side classifier outputs**. The original app interface is shown as a design preview, not live phone footage. No personal camera recordings are included. Research clips: AI4Bharat INCLUDE (CC BY 4.0); see [asset notice](app/src/main/assets/notices/STARTER-ISL-NOTICE.txt).

## Features

| Area | Advanced version |
|---|---|
| Recognition | 31 learned isolated ISL labels, plus personalized sign enrollment |
| Camera | Front/back CameraX, two-hand MediaPipe landmarks, manual capture and guided automatic segmentation |
| Uncertainty | Dynamic Time Warping template matching, ambiguity and out-of-vocabulary reference comparisons |
| Communication | Editable sign-to-text messages, on-demand offline English/Hindi TTS, 78 bilingual searchable phrases |
| Listen | On-device speech-to-text on compatible Android 12+ devices with an installed recognition service |
| Learn | Authentic Hello and Thank you sample videos, official ISL dictionary link, practice matches |
| Privacy | No account, backend, Internet permission, raw camera recordings or automatic history |

**Important:** This is an experimental isolated-sign recognizer, not a general ISL interpreter or spontaneous sentence translator. Facial grammar, body contact, contextual language and signer variation are not fully modeled. Unknown signs can still be misclassified. Always confirm the suggested word. Do not rely on this prototype for medical, emergency or other critical communication.

## Screens and workflow

1. **Translate:** choose a vocabulary, start the camera, capture one sign manually or use guided automatic capture. Review and accept or skip a result.
2. **Video test:** analyze the licensed, bundled Hello or Thank you clip; upload nothing. Choose a local 1–10-second isolated-sign video for further practice.
3. **Listen:** explicitly allow microphone access and use the Android on-device speech service if available; otherwise type in the large-text field.
4. **Learn / Teach:** watch reference clips, consult the official ISL dictionary, practice matching, or enroll at least three varied examples from a willing fluent signer.
5. **Phrases / History:** search and speak ready-made text phrases. Save messages explicitly; delete them whenever desired.

## Run on Android (Windows / Android Studio)

Requirements: Android Studio, Android SDK Platform 35, JDK 17 or compatible JDK 21, and Android 8.0+ (API 26). Speech input requires Android 12+ and a supported on-device recognition service.

1. Clone this repository or select **Code → Download ZIP** and extract it.
2. Open the folder containing **settings.gradle** in Android Studio; wait for Gradle sync. The app module's **app/build.gradle** must remain present.
3. Connect your Android phone, enable USB debugging, choose the device, and press **Run**.
4. Alternatively, select **Build → Generate App Bundles or APKs → Generate APKs** (wording varies by version).
5. Copy `app/build/outputs/apk/debug/app-debug.apk` to your phone, and install it from your file manager. Allow that file manager to install the APK if prompted. This produces a local debug build, not a Play Store release.

From Windows terminal, with a compatible JDK configured:

```powershell
.\gradlew.bat assembleDebug
```

From Linux/macOS:

```bash
./gradlew assembleDebug
```

If Gradle 8.10.2 cannot download because of a connection timeout, download its official ZIP from [Gradle distributions](https://downloads.gradle.org/distributions/gradle-8.10.2-bin.zip). Set the local wrapper distribution URL to the exact downloaded file URI temporarily, then sync. Do not commit your machine-specific path.

## Architecture

```mermaid
flowchart LR
    C["Camera or local video"] --> H["MediaPipe hand landmarks"]
    H --> N["Normalize 2 hands; 16 time steps"]
    N --> D["Dynamic Time Warping classifier"]
    T["Licensed + personal templates"] --> D
    D --> G["Distance, margin and optional conservative guard"]
    G --> U["User review and editable transcript"]
    U --> S["Offline Android TTS"]
    U --> M["Optional local saved messages"]
    A["Explicit microphone input"] --> L["Android on-device speech recognizer"]
    L --> U
```

MediaPipe is a pretrained hand-landmark detector; it is **not** a pretrained ISL language model. The sign matcher learns from normalized hand sequences and uses a shape/motion-aware DTW metric. The experimental guard compares alternative known and unfamiliar reference templates. The user can narrow the vocabulary to a topic. Automatic capture requires deliberate boundaries (lower hands between signs); it is not a continuous linguistic segmentation model.

## Testing and evidence

- **64 regression checks** passed (synthetic engine, capture state machine, video sampling, phrase and vocabulary filters, guard decisions).
- Java source compiled against SDK 35 and the dependency APIs.
- Android Studio generated a debug APK. After restoring the missing Java and model files on the author’s Windows checkout, the author confirmed that the rebuilt app opens on the connected Samsung phone. Live recognition, speech and full device acceptance still require systematic testing.
- On the 14 advanced labels: 70/100 transformed held-out instances correct and 30 rejected with the regular classifier; 64/100 correct and 36 rejected with the conservative guard.
- Unfamiliar-sign experiment: 40/48 transformed held-out instances rejected with the regular classifier, 48/48 with the guard. Correlated transformations, small selected vocabulary and exploratory conditions limit these results. **These are not general real-world accuracy estimates.**
- Bundled references: cloud extraction and matching predicted Hello (26/26 tracked frames) and Thank you (24/26 tracked frames). Android video decoder, live camera and audio behavior require phone checks.

Run Java checks with:

```bash
./scripts/test-core.sh
```

On Windows: `scripts\test-core.cmd` with JDK 17 or 21 available in PATH.

Read [advanced evaluation](docs/ADVANCED-UPDATE.md), [daily vocabulary](docs/DAILY-CONVERSATION.md), [starter training](docs/STARTER-ISL-TRAINING.md), and [device acceptance checklist](docs/TEST-CHECKLIST.md). 

## Data and privacy

Camera frames are used in memory and not saved; personal sign templates are local, labeled normalized landmarks and may contain sensitive data. Microphone access is requested only when the user taps Listen; there is no cloud speech fallback. The app does not request Internet permission. Offline TTS and speech recognition depend on compatible installed Android voices/services. Opening an official learning reference or sharing text is an explicit user action.

## Research attribution

- [AI4Bharat INCLUDE](https://huggingface.co/datasets/ai4bharat/INCLUDE), Sridhar et al., ACM MM 2020, [paper](https://doi.org/10.1145/3394171.3413528). CC BY 4.0; the original five learned signs and two reference videos use this source, with the re-encoded [subset](https://huggingface.co/datasets/vidit031/isl-isolated-40words).
- [ISL-Connect](https://arxiv.org/abs/2612.32802), [data card](https://huggingface.co/spaces/bsenselab/ISL-Connect-DataCard), [landmarks](https://huggingface.co/datasets/bsenselab/ISL-Connect-landmarks). CC BY 4.0 as identified in the publication. Additional learned and rejection-reference landmarks are derived from this dataset; no raw ISL-Connect footage is bundled.
- [MediaPipe Hand Landmarker](https://ai.google.dev/edge/mediapipe/solutions/vision/hand_landmarker), official float16 v1 neural model; [model asset notice](app/src/main/assets/notices/MODEL-NOTICE.txt).
- [CameraX](https://developer.android.com/media/camera/camerax/analyze), [Android TTS](https://developer.android.com/reference/android/speech/tts/TextToSpeech), [SpeechRecognizer](https://developer.android.com/reference/android/speech/SpeechRecognizer), and [Indian Sign Language Research and Training Centre](https://divyangjan.depwd.gov.in/islrtc/).

Asset-specific licenses and modifications are in [notices](app/src/main/assets/notices/). Individual research-clip provenance is supplied in [docs](docs/). The repository does not contain phone data, account credentials, signing keys or personal transcripts.

## Roadmap

Real device testing with willing fluent ISL users, independent held-out signers, stronger unknown rejection, body/face grammar and temporal context, and continuous ISL translation are future work. The current implementation deliberately supports isolated signs.
