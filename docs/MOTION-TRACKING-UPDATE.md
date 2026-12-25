# Hand-motion tracking update

- Use MediaPipe VIDEO mode with monotonically increasing camera timestamps,
  rather than detecting each independent image; restart the tracker when the camera changes.
- Use CameraX ImageProxy.toBitmap() to convert frames instead of manually unpacking pixel bytes.
- Attempt analysis up to 20 frames/second while dropping old frames when busy.
- Adjust hand detection/presence to 0.40 and tracking to 0.45.
- Display real tracked-frame counts during capture. Trim brief leading/trailing
  empty frames before matching, but reject captures with fewer than 8 valid frames,
  fewer than half of all captured frames tracked, or poor tracking inside the sign.
- Preserve all built-in ISL templates and all personal recordings. No video is saved.
- 17 pure Java engine tests pass. Methods checked in CameraX 1.4.1 and MediaPipe 0.10.21
  library classes. Android device compilation and moving-hand performance need phone validation.

On phone: Start camera, move one hand slowly across the frame, check status.
Then Recognize a sign, hold the signing hand(s) in view, perform a known sign during
the recording, and check the tracked/total count. If tracking is low, try rear camera
and brighter lighting. No candidate should be accepted without checking the word.
