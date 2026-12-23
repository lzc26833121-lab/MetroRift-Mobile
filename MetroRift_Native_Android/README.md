# MetroRift Native Android Port

Native Android Java + OpenGL ES 2.0 port of the Unity prototype gameplay.
This source was used for `MetroRift-v0.1.apk` (package `com.metrorift.mobile`,
versionName 0.1 / versionCode 1, minSdk 26, landscape). The direction-corrected
source targets `MetroRift-v0.2.apk` (versionName 0.2 / versionCode 2).

## Known defect in v0.1 (fix required for v0.2)

Device testing found left/right controls reversed: camera drag, walking
joystick, and driving steering. Forward/back is correct.

Root cause: the port carried Unity-style direction formulas into OpenGL
without converting coordinate handedness. With
`forward = (sin yaw, cos yaw)` in XZ, the screen-right vector is
`(-cos yaw, sin yaw)`, not `(cos yaw, -sin yaw)`.

Fix walking, vehicle steering, and camera drag consistently, increment the
version, rebuild, and device-test all direction inputs before claiming the
defect is fixed.

## v0.2 direction changes

- Walk and vehicle steering use the OpenGL port's screen-right basis `(-cos(yaw), sin(yaw))`.
- Rightward steering applies negative yaw; reverse steering retains its existing inversion.
- Rightward camera drag decreases camera yaw; vertical camera drag and joystick forward/back mappings are unchanged.
- Source-level checks only. Device direction tests must be recorded separately; do not infer device success from the source diff.

## Build

Requires JDK 17 and Android SDK build-tools 34.0.0 / platform android-34.

```sh
export ANDROID_SDK_ROOT=/path/to/android-sdk
export KEYSTORE_PATH=/path/to/your.keystore
export KEYSTORE_PASSWORD='...'
export KEY_ALIAS='...'
export KEY_PASSWORD='...'
./build.sh
```

The signing keystore is intentionally not stored in this repository.
Building with a different keystore produces an APK that cannot upgrade an
install signed with the original v0.1 key; uninstall v0.1 first in that case; Android will reject an update signed by a different key.
The original launcher icon is also not included in this source drop; the
manifest currently uses the Android default app icon.
