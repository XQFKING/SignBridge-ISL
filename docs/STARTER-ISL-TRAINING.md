# SignBridge ISL starter vocabulary

Five built-in, experimental ISL labels: Hello, Thank you, School, Hospital, Market.
Training: 33 distinct INCLUDE clips (4, 7, 8, 8, 6 clips respectively), expanded to
132 time-normalized landmark templates (original, mirrored, portrait aspect ratio,
and mirrored portrait aspect ratio). The downloaded MediaPipe hand detector is
unchanged; the sign classifier uses distance to these learned examples plus
previously supported personal examples. Training assets contain only normalized templates. The separate licensed Hello test clip is not training material. No personal videos are stored.

Original publisher: AI4Bharat INCLUDE (Sridhar et al., 2020).
License CC BY 4.0. Attribution: see assets/notices/STARTER-ISL-NOTICE.txt.
The clip provenance JSON lists the actual included source files and checksums.

## Evaluation, not a validated accuracy estimate
122 source clips for six exact labels were processed. Only sequences with at least
eight valid frames and 75% visibility after trimming non-visible leading/trailing
frames were retained. Friend was excluded from the vocabulary due to insufficient
usable training examples. Official validation/test membership took precedence over
training where the publisher metadata overlapped; no identical selected clip
was included in both training and evaluation. Independent signer identities were
not available, so repeated signers may occur in both sets.

The Java recognition engine, with the bundled template values rounded to five
decimals, gave 72 correct suggestions, eight rejections, and zero incorrect
suggestions on 80 transformed instances of 20 distinct retained test clips from
the supported labels. Validation: 12 correct and four rejected on 16 transformed
instances. These are small, exploratory, correlated clip-level tests, not a
population or phone accuracy estimate. Also, eight transformed out-of-vocabulary
instances from two Friend clips were incorrectly classified as Hello. Thus unknown
signs are NOT reliably rejected; confirm every suggested word and never use for
critical communication. The app does not auto-speak labels and can be disabled
or personalized in Teach. Full real-phone recognition is still to be tested.

The original 14 synthetic engine regression tests pass. Sign classifier code uses
a hand-shape-relative DTW metric for starter templates and retains the original
metric for user recordings; if both accepted results disagree, return no suggestion.
