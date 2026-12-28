# Gushux Native Android

A native Android rewrite of Gushux. This project is intentionally separate from the existing website and existing files in this repository.

## Non-negotiable product requirement
The Android app must feel like the Gushux website: preserve its visual language, screen structure, content, interactions, and feature behavior. Implement the UI with Kotlin and Jetpack Compose. Do not embed the website, use Capacitor, or use a WebView.

## Current status
This repository begins the native rewrite. It is **not yet feature-complete and no release APK is claimed**.

## Build
Open this directory in Android Studio with a compatible Android Gradle Plugin / JDK installation. The Gradle wrapper will be added after validating the selected Gradle distribution and build environment.

## Architecture
- Kotlin + Jetpack Compose UI
- MVVM and repositories
- Room for durable offline cache and queued writes
- Supabase for existing backend/auth/realtime/storage
- WorkManager for reliable background synchronization
- Firebase Cloud Messaging for push notifications
- Android Keystore-backed credential protection

## Offline contract
The app must open without a network connection. Previously cached conversations and downloaded media remain available. New outgoing messages are stored locally and queued for retry. Remote content never downloaded to the device cannot be shown offline.

## Parity rule
Do not mark a feature complete merely because its screen exists. A feature is complete only after its interactions, backend behavior, error/loading/empty states, offline behavior where relevant, and tests are implemented.
