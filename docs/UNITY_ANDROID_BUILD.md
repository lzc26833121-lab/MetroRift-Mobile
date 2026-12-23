# Unity Android APK build path

## Verified project facts

- Unity project root: MetroRift_Unity_Android/.
- Required Editor: **Unity 2022.3.62f1**, from ProjectSettings/ProjectVersion.txt.
- Enabled build scene: Assets/Scenes/MetroRift.unity.
- Package manifest currently contains only Unity built-in modules: imgui, jsonserialize, physics, and ui. There are no third-party package dependencies in the manifest.
- Android player settings already target ARM64 (AndroidTargetArchitectures: 2) and use the IL2CPP backend (scriptingBackend.Android: 1). Minimum SDK is 24; target SDK is left at Unity's automatic/default value.
- No custom Gradle templates, Gradle wrapper, Android SDK, NDK, JDK, Unity Editor installation, or license file is committed. This is expected for a Unity source project: Unity generates the Gradle export during an Android build.
- No signing keystore is committed. A debug-signed APK is sufficient for first install testing; release signing must use a separately managed keystore and secrets.

## What this change adds

- Assets/Editor/AndroidBuild.cs: deterministic batch-mode build entry point. It validates the enabled scene list, switches to Android, requests an APK (not AAB), and fails the process if Unity reports a failed build or the output file is missing.
- .github/workflows/unity-android-apk.yml: GitHub Actions workflow using GameCI's Unity builder image for the exact Editor version and Android target. It runs on pull requests touching the Unity project/workflow and can also be started manually.
- The workflow uploads Build/Android/MetroRift.apk as a 14-day artifact.

## Required owner setup: Unity license

A Unity Editor license is **not distributable from this repository** and must not be committed.

1. On a machine/account entitled to use Unity 2022.3 LTS, activate Unity and obtain the matching license file (.ulf) using Unity's official licensing flow.
2. In GitHub: repository **Settings → Secrets and variables → Actions → New repository secret**.
3. Name the secret exactly **UNITY_LICENSE**; paste the complete license file contents as its value.
4. Re-run the **Unity Android APK** workflow.

For a Unity Personal license, use a license file that is valid for the account and build environment. Do not put Unity passwords, serials, or license files in Git. If the license cannot legally or technically be activated on a hosted runner, use the local Editor route below or a self-hosted runner activated under the owner's Unity account.

## Local Editor route

Install Unity Hub and Unity **2022.3.62f1** with all Android Build Support submodules selected:

- Android Build Support
- Android SDK & NDK Tools
- OpenJDK

Open MetroRift_Unity_Android/ as the project. In Build Settings, select Android and ensure Assets/Scenes/MetroRift.unity is enabled. Then run the build method in batch mode (adjust the Editor executable path for the OS):

    Unity -batchmode -quit -projectPath "$PWD/MetroRift_Unity_Android" \
      -buildTarget Android \
      -executeMethod MetroRift.Editor.AndroidBuild.Build \
      -logFile -

The default output is MetroRift_Unity_Android/Build/Android/MetroRift.apk. A custom output path can be supplied using -customBuildPath /absolute/path/MetroRift.apk.

## Gradle / SDK / NDK notes

- Do **not** add a hand-written Gradle wrapper or generated Gradle project to source control for this project yet. Unity 2022.3 generates the Gradle project and wrapper from its Android player templates at build time.
- The Editor's Android module supplies a compatible SDK, NDK, and OpenJDK. Do not independently install a random latest Gradle/NDK version; use the versions bundled/supported by the exact Unity Editor patch.
- If the first build fails in Gradle, retain the complete Unity Editor log and generated Gradle error. Only add custom Gradle templates or pin toolchain versions after a concrete compatibility error identifies the need.
- IL2CPP is already selected in ProjectSettings, so Android NDK/IL2CPP toolchain availability is mandatory. The GameCI Android image is intended to supply these modules.

## Signing and delivery

- The workflow produces a test APK signed with Unity's default debug signing, not the original product keystore.
- Do not commit keystores or passwords. If the owner later wants a distributable release build, add GitHub secrets and a separate protected signing step.
- An APK from this workflow is not automatically installed or tested on a physical device. Check launch, scene bootstrap, touch controls, save/load, and frame rate on the owner's Android device.

## Current blockers and fallback

- The repository does not contain a Unity Editor license or any activated Editor installation. GitHub Actions cannot build until the owner supplies the UNITY_LICENSE secret.
- If hosted license activation or the GameCI image is incompatible with the owner's license entitlement, install the exact Editor plus Android modules locally and use the batch command above. A self-hosted runner with an activated Editor is another option.
- Gradle is not a missing repository file; it is generated by Unity. No Gradle wrapper should be committed merely to make the repository look build-ready.
