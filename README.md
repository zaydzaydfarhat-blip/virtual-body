# Virtual-Body

A lightweight Java Android motion-game prototype for tablets. Landscape camera preview, ML Kit pose tracking, gyroscope sensor availability, and a first wrist-controlled arcade game.

## Prototype 0.1.0
- CameraX front-camera preview.
- ML Kit Pose Detection Accurate stream mode for body landmarks, including wrists and ankles.
- Gyroscope availability and sensor listener.
- Fruit Cut prototype: move either wrist through fruit to score.
- No TensorFlow Lite GPU delegate is configured; pose detection uses the ML Kit runtime.

## Honest limitations
This first version uses body pose landmarks, NOT detailed 21-point finger tracking. It detects wrists and ankles, but does not yet recognize pinch or grab gestures. The tablet camera must see the player; feet may be outside the frame. Camera mirroring/orientation alignment may need device-specific calibration. The goal is a catalog of 200 games, not 200 finished games today: Fruit Cut is the first playable prototype.

## Build
Open in Android Studio with JDK 17 and Android SDK 35, then build the app debug variant. Or push to main / run Actions > Android APK. The workflow uploads an artifact named virtual-body-debug-apk. Install the generated APK and grant camera permission. Runtime requires no root, headset, or PC.

## Stack
Java 17; CameraX 1.4.1; ML Kit Pose Detection Accurate 18.0.0-beta5; Android SensorManager.

## License
MIT
