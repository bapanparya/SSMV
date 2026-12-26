# SSMV Native Android App

Native Kotlin + Jetpack Compose Android app for Sukumar Sengupta Mahavidyalaya, Keshpur.

- Website: https://ssmkeshpur.ac.in
- Application ID: `in.ac.ssmkeshpur.app`
- Minimum Android: 8.0 (API 26)
- Outputs: debug APK and release Android App Bundle (AAB)

## Repository integration

This package is designed to be added to the existing `bapanporia/SSMV_Fresh` repository without deleting its Flutter starter files:
- Copy `native-android/` into the repository root.
- Copy `.github/workflows/main.yml` over the existing `.github/workflows/main.yml` workflow file (the workflow in this package builds the native project).
- Commit and push to `main`.

The existing Flutter files at repository root are left untouched. The GitHub Actions workflow runs only when `native-android/**` or the workflow changes.

## Features in this starter

- Native Jetpack Compose home screen and bottom navigation.
- Native notice feed using the WordPress REST API endpoint:
  `https://ssmkeshpur.ac.in/wp-json/wp/v2/posts?per_page=25&_fields=id,date,link,title,excerpt`
- Student, staff and alumni portal shortcuts.
- Official website pages opened inside an in-app WebView.
- APK and AAB build workflow.

## Build from GitHub

After pushing, open **Actions → Build SSMV Native Android App**. Download the `SSMV-Native-Android-Build` artifact from a successful run. It contains the debug APK and release AAB.

## Google Play signing

A Play Console release needs a signed AAB. Configure these repository secrets:
- `SIGNING_KEYSTORE_BASE64`
- `KEYSTORE_PASSWORD`
- `KEY_ALIAS`
- `KEY_PASSWORD`

Without signing secrets the AAB will be unsigned and is only a build output, not ready for Play Console upload. Never publish or share the keystore or passwords. Create and back up your own upload keystore securely.

## Before public release

Replace the default Android launcher icon with the approved college emblem, test the app on physical Android devices, verify the WordPress REST API and all portal links, and review privacy/data-safety disclosures. The app does not collect or store portal passwords.
