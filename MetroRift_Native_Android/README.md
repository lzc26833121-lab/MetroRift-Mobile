# MetroRift Native Android Port

Native Android Java + OpenGL ES 2.0 port of the Unity prototype gameplay.
This source produced `MetroRift-v0.1.apk` (package `com.metrorift.mobile`,
versionName 0.1 / versionCode 1, minSdk 26, landscape).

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
install signed with the original v0.1 key; uninstall first in that case.
The original launcher icon is also not included in this source drop; the
manifest currently uses the Android default app icon.
