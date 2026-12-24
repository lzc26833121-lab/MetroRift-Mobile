# Native driving patch (v1.2 → feat/native-driving)

Apply from repo root:

```bash
cd MetroRift_Native_Android
patch -p0 < patches/native_driving.patch
# or from repo root:
patch -p1 < MetroRift_Native_Android/patches/native_driving.patch
```

Paths inside the patch are absolute-artifact style; if `patch` fails, use:

```bash
diff -u src/com/metrorift/mobile/MainActivity.java MainActivity_driving.java
```

Or copy the reviewed `MainActivity_driving.java` over `src/com/metrorift/mobile/MainActivity.java` when available from CI artifact.

**Do not merge a branch that only has a placeholder MainActivity.** Lead should apply this patch onto main's MainActivity before merge, or Grok will re-push the full file when tool payload allows.
