# --- original Sketchware export rules ---
-repackageclasses
-ignorewarnings
-dontwarn
-dontnote

# --- safety keep rules added for R8/ProGuard protection pass ---
# Android components (Activity/Service/Receiver/Provider) declared in the
# manifest are already protected by the default AGP proguard-android-optimize
# rules, so they are not repeated here.

# Shizuku binder/AIDL classes: these talk to the Shizuku service over Binder
# using exact class/interface names and method signatures. Renaming them can
# silently break the privileged-command feature without crashing, so they are
# kept untouched. This only exempts this third-party library's own package,
# not your app's com.tzx code.
-keep class rikka.shizuku.** { *; }
-keep interface rikka.shizuku.** { *; }
-keep class moe.shizuku.** { *; }
-keep interface moe.shizuku.** { *; }

# Bundled local library (ShizukuMaster / ShizukuShell / CopyAssetTask) used
# directly by MainActivity for the privileged commands feature.
-keep class com.AndroidSketchwareMaster.** { *; }
-keep interface com.AndroidSketchwareMaster.** { *; }

# Keep enum support (standard safe rule, avoids rare R8 enum-optimization bugs)
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
