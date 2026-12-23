# Build NetControl using only an Android phone

This project includes a GitHub Actions workflow at `.github/workflows/android.yml`.
GitHub's hosted Linux runner installs JDK 17, Android SDK tooling and Gradle 8.9,
then builds the debug APK and uploads it as a downloadable workflow artifact.

## Steps

1. Sign in to GitHub in Chrome: https://github.com/ . Create an account if needed.
2. Create a **new public or private repository** named `NetControl`. Do not add a README, license or .gitignore during repository creation because this ZIP already contains project files.
3. On the repository page, use **Add file → Upload files**. Extract this ZIP on your phone first, then upload the *contents* of the `NetControl` folder, including the hidden `.github` folder and its workflow file. If the mobile upload interface hides `.github`, use GitHub's browser desktop-site mode or create `.github/workflows/android.yml` in the repository manually with the file contents from this project.
4. Commit the uploaded files to the `main` branch.
5. Open the repository's **Actions** tab. Select **Build NetControl APK** and choose **Run workflow** if the automatic push build has not started.
6. Wait for the workflow to finish successfully. Open the completed run and download **NetControl-debug-apk** under Artifacts.
7. Extract the downloaded artifact ZIP. It contains `app-debug.apk`. Open it on your phone and follow Android's install prompt. Only install builds from your own repository.

## Important

- This creates a **debug APK** for testing, not a signed Play Store release.
- The workflow uses Gradle 8.9 directly, so a Gradle Wrapper is not required for this cloud build.
- The app's device scan is best-effort. Actual router-side blocking, unblocking, guest Wi-Fi, QoS and configuration changes are not implemented universally; they require tested integrations for each router model/firmware.
- Do not upload router passwords, signing keys, API tokens or other secrets into the repository.
- Before using the app on a real network, review permissions and test on a router you own or are authorised to administer.