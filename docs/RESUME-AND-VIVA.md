# Résumé and interview notes

**SignBridge ISL | Android accessibility research prototype**  
Java · CameraX · MediaPipe · On-device ML · Dynamic Time Warping · Android speech APIs

Suggested portfolio bullets (adapt to the applicant's actual contribution):
- Built an AI-assisted native Android prototype for isolated Indian Sign Language recognition using MediaPipe hand landmarks and DTW templates; included 31 learned labels, guided automatic capture and optional conservative rejection.
- Added English/Hindi text-to-speech, 78 searchable communication shortcuts, compatible on-device speech-to-text, and guided ISL practice with privacy-preserving local storage.
- Documented licensed INCLUDE and ISL-Connect research data, signer-held-out exploratory tests, known limitations and 64 passing regression checks.

## Viva questions

1. What is MediaPipe? A hand-landmark neural network, not a trained ISL translator.
2. Why Dynamic Time Warping? It compares trajectories with time variation.
3. What is a conservative guard? It compares alternative known and unfamiliar templates and rejects uncertain results instead of automatically speaking a guess.
4. Why ISL rather than ASL? They are distinct natural languages, with their own grammar and vocabulary.
5. Why does the app use isolated-sign boundaries? It does not yet model continuous language, facial grammar or context.
6. How was the experiment tested? Training, validation and held-out ISL-Connect signer subsets; transformed clips are correlated and sample sizes are small. The guard rejected 48/48 unfamiliar instances in one exploratory test, not a guarantee.
7. How is personal data protected? Local processing, permissions when needed, raw camera frames not saved, no network permission, optional local history, consent before collecting sign examples.
8. What needs further work? Phone testing with real users, better temporal modeling, independent signers and robustness evaluation.

Do not describe this app as a qualified interpreter or validated medical/emergency communication device. Do not attribute AI-assisted code work to independent manual implementation if that is not accurate.
