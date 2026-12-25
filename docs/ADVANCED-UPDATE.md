# SignBridge ISL Advanced

## Added
- 31 learned isolated labels: the existing 17, plus Book, Car, Cold, Doctor,
  Good, Good afternoon, Help, House, Lunch, Tea, Thirsty, Today, Work, Yes.
  332 new templates from 83 ISL-Connect clips. Six training signers, two validation
  signers and four held-out test signers in the selected subset. Not a 31-word
  accuracy certification. The 78 bilingual text shortcuts remain distinct.
- Optional conservative recognition compares the selected label against other
  learned labels and 104 unfamiliar-sign templates (26 training clips from 7
  non-vocabulary labels). It rejects if the competitor distance is too close.
  Rejected signs are not appended or spoken. Off-topic signs and new unknown
  signs may still be misrecognized; confirm the result.
- Automatic guided isolated-sign segmentation: Start camera, start automatic
  capture, lower hands, then perform one sign at a time and lower hands between
  signs. The segment ends after a short no-hand interval or a bounded duration.
  Each result is reviewed and added or skipped; no auto-speaking or auto-commit.
  This is automatic capture, NOT continuous conversational ISL translation.
- Listen: Android 12+ on-device speech recognition (English India/Hindi when
  supported/installed), microphone runtime permission only when Listen is used,
  editable large display and typed fallback. No cloud speech recognition is used.
  Availability and language packs depend on the installed OS/service; test in
  airplane mode. The app does not write audio or transcript history by default.
- Learn: choose a supported word, watch the built-in licensed Hello or Thank you
  videos, open the official ISL dictionary for other words, and practice the target.
  Track local matching exercises only (not evidence of fluent signing).
- Horizontal navigation exposes Listen and Learn, with links atop Translate.

## Exploratory evaluation
On the new 14-label subset, 100 transformed instances from 50 retained held-out
clips (original/mirrored, correlated) were checked with the full vocabulary.
Regular: 70 correct, 30 rejected, 0 incorrect suggestions.
Conservative: 64 correct, 36 rejected, 0 incorrect suggestions.
On 48 transformed held-out out-of-vocabulary instances, regular mode rejected
40; conservative mode rejected 48. This small chosen experiment does not
establish general accuracy, unseen-sign safety or phone performance. The
development validation set was used to select the 14 addition labels. Previous
INCLUDE and daily templates were preserved. Conservative mode is optional for
manual and imported-video captures, and always on for automatic capture.
The built-in Hello and Thank you tests deliberately preserve the original
5-sign baseline with no guard for reproducibility.

Source: ISL-Connect, https://arxiv.org/abs/2612.32802 and
https://huggingface.co/datasets/bsenselab/ISL-Connect-landmarks (CC BY 4.0 per
paper). Full source identifiers and training-only unknown reference provenance
are in this directory. No ISL-Connect raw videos are distributed.

## Phone acceptance checklist
1. Run project, open Translate, test Hello and Thank you built-in videos.
2. Start camera, Start automatic capture, lower hands for 450ms, raise hands,
   perform one sign, then lower hands. Confirm or Skip. Repeat; no duplicate
   result should occur while hands stay raised.
3. Choose daily group or All trained signs, test unknown/known gestures and
   conservative option. Treat no-result as safer than a wrong word.
4. Open Listen, grant microphone permission, select supported language, speak,
   Stop; edit incoming large text. If on-device recognizer unavailable, type.
5. Open Learn, choose Hello, Watch Hello, Practice selected sign, verify matching
   exercise progress; open official dictionary for other words.
6. Test device in airplane mode. An installed offline speech model is required.

All updated Java source compiled with Android SDK 35 and dependency classes.
Automatically generated synthetic regression tests cover engine, video sample
planning, phrases, vocabulary filters, automatic segment timing and guard
behavior. Actual physical phone camera, audio, video playback and Android
package build/installation must still be tested by the user. Not for
emergency, medical or professional interpretation.
