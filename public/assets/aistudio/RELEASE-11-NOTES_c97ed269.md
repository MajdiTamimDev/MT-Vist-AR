# MT-Vist AR 2.3.2 (Build 11)

## Changes
- Auto orientation now maps to `SCREEN_ORIENTATION_UNSPECIFIED`; Land and Port remain explicit sensor-based choices.
- Android package version advanced to 2.3.2 / 11.
- CI now runs unit tests, builds debug and unsigned release APKs, verifies outputs, and publishes both APKs as workflow artifacts.

## Verification boundaries
- This source bundle was not built with Gradle in the authoring environment because Android SDK and Gradle are not installed there.
- CI must complete successfully before treating either APK as build-verified.
- The release APK is unsigned. A production-signed APK requires the owner's private signing key and secure CI secrets.
- This build does not claim completed skeletal feeding animations, head-tracked VR, photo cutout/relief generation, FBX/OBJ rendering, or AR compositing into recorded video.
