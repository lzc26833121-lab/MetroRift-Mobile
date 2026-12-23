# MetroRift Native Android Port

Native Android Java + OpenGL ES 2.0 port of the Unity prototype gameplay.
This source was used for `MetroRift-v0.1.apk` (package `com.metrorift.mobile`,
versionName 0.1 / versionCode 1, minSdk 26, landscape). The direction-corrected
source targets `MetroRift-v0.3.apk` (versionName 0.3 / versionCode 3).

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

## v0.3 visual pass

- Three palette states (day / dusk / night) crossfade with smoothstep over a 180-second cycle. The sky is a camera-facing gradient sky plane rendered by a dedicated shader; fog, road, sidewalk, ground and four building palette groups are shader uniforms.
- Buildings use per-face directional factors (top 1.12, +Z 1.00, +X 0.86, -X 0.82, -Z 0.72) and the lower 3.6m receives an additional 0.88 factor.
- Facade windows use 3.2m floor spacing, 3.0m column spacing, 1.40 x 1.75m panels, 0.04m protrusion and deterministic hash-selected night lighting. Since generated buildings are 7–25m tall, the roof antenna threshold is 22m rather than the unavailable 28m.
- Street-lamp crossed additive cones and ground pools fade in with the night-light factor and are disabled in daylight.
- These are source changes; APK build, frame rate and device appearance require owner-side validation.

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
