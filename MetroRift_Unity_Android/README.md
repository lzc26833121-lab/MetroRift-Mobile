# MetroRift Mobile — Unity Android prototype

Original open-world mobile game prototype built for Unity 2022.3 LTS and Android. It does not use Rockstar/GTA assets or code.

## Current systems
- Procedurally generated city blocks, roads, sidewalks, crosswalks, street lamps and trees
- Third-person movement, sprint and jump
- Drivable player vehicle with throttle, braking, reverse and speed-sensitive steering
- One root vehicle collider; decorative body, roof and wheel colliders are removed
- Multi-touch movement and camera orbit, plus Editor mouse/keyboard fallback that does not erase touch input
- Ambient traffic with kinematic rigidbodies, sidewalk pedestrians without blocking colliders
- Intro mission: enter the red car, then drive to the blue checkpoint
- Eight collectible coins ($25 each). Money and which coins were taken are saved
- Vehicle RESET (`R` or the on-screen button) if the car is stuck off the road
- Day/night lighting cycle
- Pause/resume, manual save, autosave, mission progress and whether the player was driving

## Open and run
1. Install Unity Hub and Unity Editor 2022.3 LTS.
2. Add this folder as an existing Unity project.
3. Open `Assets/Scenes/MetroRift.unity` and press Play.
4. The runtime bootstrap builds the city and gameplay objects after scene load.

## Android build
Install Android Build Support, Android SDK & NDK Tools and OpenJDK for the matching Unity Editor. Switch the project to Android, set a unique package identifier and ARM64/IL2CPP in Player Settings, then build.

## Validation
Source was compared with `MetroRift_Unity_Android_Prototype.zip` on `main`. This environment has no Unity Editor, so the project is **source-reviewed** only. It is not Unity-compiled, Android-built, or device-tested.
