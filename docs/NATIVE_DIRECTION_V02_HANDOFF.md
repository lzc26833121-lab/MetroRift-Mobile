# MetroRift Native v0.2 — Direction Fix Handoff

## Scope and source
- Source baseline: PR #3 branch `add/native-port-source` (native Android Java + OpenGL ES 2.0).
- Working branch: `fix/native-direction-v02`, based on the PR #3 source branch.
- Native source: `MetroRift_Native_Android/src/com/metrorift/mobile/MainActivity.java`.
- Unity source is not changed by this native-port fix.

## Coordinate convention
For yaw angle \(\theta\), the native port defines:
- Forward: \(F=(\sin\theta,\cos\theta)\).
- Screen-right: \(R=(-\cos\theta,\sin\theta)\).

The previous native implementation used \((\cos\theta,-\sin\theta)=-R\) as its right vector. That inverted lateral movement and lateral velocity decomposition.

## Changes made
1. **Walking:** `updatePlayer()` now uses `rx = -cos(yaw)`, `rz = sin(yaw)`. The forward component `fx = sin(yaw)`, `fz = cos(yaw)` and `joyY` mapping are unchanged.
2. **Driving lateral basis:** `updateCar()` now uses the same screen-right vector for lateral velocity projection and reconstruction.
3. **Driving steering:** positive `joyX` now applies negative yaw. At forward motion this turns the forward vector toward screen-right. The existing reverse-motion yaw inversion is retained, so reverse steering remains physically mirrored.
4. **Camera horizontal drag:** rightward finger movement now subtracts from `camYaw`, rotating the camera's forward direction toward screen-right under the native coordinate convention.
5. **Vertical camera drag:** unchanged. Android touch Y increases downward; increasing `camPitch` raises the camera and looks further down. Upward finger drag decreases pitch and raises the view.
6. **Forward/back:** `joyY` mapping, forward vector, throttle, brake and reverse acceleration are unchanged.
7. **Version:** UI/build defaults now target versionName `0.2`, versionCode `2`, output `MetroRift-v0.2.apk`.

## Direction test record

| Test | Static source result | Physical device result |
|---|---|---|
| Walk joystick left | Negative screen-right component; maps left | NOT TESTED |
| Walk joystick right | Positive screen-right component; maps right | NOT TESTED |
| Walk joystick forward | Existing forward vector and positive joyY retained | NOT TESTED |
| Walk joystick backward | Existing negative forward vector retained | NOT TESTED |
| Drive steering left, forward | Positive joyX is negative yaw; turns toward screen-left | NOT TESTED |
| Drive steering right, forward | Positive joyX is negative yaw; forward vector turns toward screen-right | NOT TESTED |
| Drive steering left, reverse | Existing reverse yaw inversion retained; reverse travel turns left | NOT TESTED |
| Drive steering right, reverse | Existing reverse yaw inversion retained; reverse travel turns right | NOT TESTED |
| Camera drag left | camYaw increases; view turns toward screen-left | NOT TESTED |
| Camera drag right | camYaw decreases; view turns toward screen-right | NOT TESTED |
| Camera drag up | Existing pitch decreases; view looks higher | NOT TESTED |
| Camera drag down | Existing pitch increases; view looks lower | NOT TESTED |

**Important:** These are static sign-path checks, not gameplay tests. No Android device was connected, so every physical-device result remains NOT TESTED. Acceptance requires the owner to run these controls on-device.

## Build and signing status
- Build script defaults: versionName 0.2 / versionCode 2.
- Build was not run: this execution environment has JDK 21 but no Android SDK, no `android.jar`, no `aapt2`, and no `d8`. Network access from the build container is unavailable, so the Android SDK could not be provisioned.
- No APK was produced. APK file size and SHA256 are therefore unavailable.
- The original v0.1 signing key is not in the repository. If v0.2 is built with a newly generated key, Android will not allow it to update v0.1 in place: uninstall v0.1 first, then install v0.2. Local save data may be removed by uninstalling; back it up before removal if needed.

## Status
Source changes are committed to the feature branch and await PR review. Native build, APK artifact, install, and all physical direction tests remain outstanding. Do not mark the direction fix accepted until device tests pass.
