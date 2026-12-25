# Real-phone acceptance checklist

The JVM recognition-engine tests verify mathematical behavior only. Before trusting communication, test on a real Android phone with consenting fluent ISL signers.

| Test | Expected behavior |
|---|---|
| Install APK on Android 8+ compatible phone | App opens to Translate; no network account or key (author confirmed startup after restoring missing Java/model files) |
| Test built-in videos | Hello and Thank you suggestions can be reviewed; no camera needed |
| Start automatic capture | Sign then lower hands; Add or Skip exactly one suggestion |
| Listen | Microphone permission requested only on demand; on-device speech or typing fallback |
| Learn | Reference videos and official dictionary open; practice match feedback visible |
| Deny camera permission | Typed text and quick phrases still available |
| Grant camera permission, test front/back | Preview opens, real hand count updates |
| Enroll three or more varied authentic clips | Label is enabled and survives app restart |
| Perform a known isolated sign | A candidate appears for review; user confirms |
| Perform unknown / visually ambiguous sign | Rejection or wrong suggestion can be corrected; no auto-speaking |
| Edit/undo/share text | Confirmed message can be changed and shared explicitly |
| English and Hindi offline voice installed | Speak button reads exact chosen text |
| No offline voice installed | Helpful message, text is still visible |
| Save then delete transcript history | Only explicitly saved messages appear; deletion persists |
| Turn airplane mode on | Hand tracking and installed offline TTS still work |
| Background app mid-capture | Recording cancels and camera lifecycle pauses |
| Flip camera and re-enroll | Model recognizes only appropriately captured labels |
| Ask user to verify result | No medical/emergency or full-conversation reliability claim |

Measure recognition performance separately using a consented signer-independent validation dataset and report per-label precision/recall. Do not treat synthetic unit-test outcomes as real-world sign accuracy.
