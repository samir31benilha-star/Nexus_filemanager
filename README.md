# Nexus File Manager

Android Kotlin + Jetpack Compose project.

## Build APK with GitHub Actions
Every push to `main` starts the workflow at `.github/workflows/build-apk.yml`.

1. Open the repository's **Actions** tab.
2. Open **Build Nexus File Manager APK**.
3. Wait for the run to complete successfully.
4. Under **Artifacts**, download `nexus-file-manager-debug-apk`.
5. Extract the artifact ZIP to obtain `app-debug.apk`.

The APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

## Project status
The current tracked application sources are the files present in this repository. The archive `nexus-file-manager-github-apk-build.zip` is retained as a source bundle; it is not itself an APK.
