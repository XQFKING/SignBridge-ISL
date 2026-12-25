# Daily communication update

## 17 built-in isolated signs
Original 5: Hello, Thank you, School, Hospital, Market.
New 12: Bathroom, Family, Food, Friend, Go, Good morning, Medicine, Pain, Please,
Tomorrow, Water, What. The 280 new templates derive from 70 selected research
clips from the licensed ISL-Connect landmark dataset. See DAILY-ISL-PROVENANCE.json
and assets/notices/DAILY-ISL-NOTICE.txt for attribution and source identifiers.
The 132 original INCLUDE templates remain unchanged.

Select a topic in Translate > Choose recognition vocabulary, or choose All
trained signs. Original 5 remains the default to preserve the initial experiment.
Personal signs may be selected separately. The built-in video tests use the
original 5 signs; selected video clips and live camera use the chosen group.

## Evaluation
On a small exploratory signer-held-out test of the 12 new labels, 72 of 86
transformed instances were correctly suggested with all labels enabled, 14
rejected, zero incorrect. Two variants per clip are correlated, not independent
observations. The development set was used to choose promising new labels;
Where was excluded after poor initial test performance, so these results are
exploratory and not a statistically independent final benchmark. Cross-dataset
recognition of the original five labels was weak for the new dataset; original
Hello/Thank you video examples remain available using original templates and
their original test protocol. Unknown/untrained signs can still be misclassified.
Phone performance must be verified; don't use for critical communication.

## Communication shortcuts
78 searchable bilingual English/Hindi phrases, organized by greetings, basic
conversation, food, family, travel, health, school/work, shopping and time.
These are **text shortcuts**, not taught signs or translations of continuous ISL.
Yes, No, Goodbye, Help and many more are usable immediately as phrases.
Teach remains available for collecting real additional sign examples.
Full conversation requires a different continuous language model with facial
grammar, body pose, contextual segmentation, expert-labeled video sequences
and independent testing with the Deaf community.

Built-in Thank you video: cloud-side classifier recognized Thank you, tracking
24/26 sampled frames. Built-in Hello: 26/26 frames, predicted Hello. Actual
phone decoder and camera performance still require retesting.
