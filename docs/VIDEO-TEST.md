# Test from Video

Update source, build and run from Android Studio. On Translate, tap **Test built-in
Hello video**. The expected result is Hello, but the app actually decodes and
analyzes the video and may return another suggestion or reject it. It does not use
a fixed result. If correct, tap Speak video result. Camera permission is not
needed for video testing. Choose your own video accepts 1–10-second local videos
with one isolated known ISL sign. No personal video copies or uploads are made.

The bundled Hello example is a real held-out INCLUDE video:
Sridhar et al., INCLUDE: A Large Scale Dataset for Indian Sign Language Recognition,
ACM MM 2020, https://doi.org/10.1145/3394171.3413528
Source https://huggingface.co/datasets/ai4bharat/INCLUDE
Re-encoded copy https://huggingface.co/datasets/vidit031/isl-isolated-40words/resolve/main/hello/hello__INCLUDE__00566__MVI_0029.mp4
Original MVI_0029.MOV; CC BY 4.0 https://creativecommons.org/licenses/by/4.0/
Downloaded file SHA-256 2d514421e048da47b8a8b743c63ae8970e273bb0ef3e4a66fd050e99ec0a8188.
Remuxed with FFmpeg to remove any audio, no generated gestures.
The clip is not included in training. The original research-clip test succeeded
on held-out Hello examples; Android's video decoder and live camera still require
device validation.

Video tests are bounded to 100 sampled frames. 17 recognition-engine regression
tests and 5 video timestamp/boundary tests pass. This is not general ISL
translation or a real-world accuracy guarantee. Confirm suggestions.

Cloud-side direct sample verification: extracted 26/26 tracked frames at 10 Hz
from the exact bundled clip using MediaPipe Python 0.10.32, then passed the raw
landmarks to the same Java classifier and 132 bundled templates. Predicted
Hello (distance 0.131, margin 0.256). All app Java sources compiled against
Android SDK 35 and AndroidX/MediaPipe dependency APIs; Gradle APK installation
and Android's own video decoder remain unverified on the physical phone.
