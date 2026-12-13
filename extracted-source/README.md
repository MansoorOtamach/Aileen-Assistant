# Aileen Android Assistant

A lightweight, free Android assistant starter project intended for Android phones, including devices used in Afghanistan.

## Included in version 1
- Tap-to-talk speech input through Android's speech recognition service.
- Spoken replies through Android Text-to-Speech.
- Local notes stored on the phone.
- Reminders through Android notifications.
- Google search opened in the browser.
- WhatsApp share sheet / message preparation.
- Phone dialer launch; the user confirms calls.

## Important limitations
- This is a command-based assistant, not a general-purpose generative AI chatbot.
- Google search opens browser results; Aileen does not automatically read and summarize pages.
- Speech recognition and Dari/Persian voice support depend on services and language packs installed on the phone and may require internet.
- Female voice is preferred only if the phone has a locally installed female voice. Otherwise Android's default voice is used.
- WhatsApp messages are prepared for the user to review and send. Calls open the dialer; Aileen does not place calls silently.
- No paid API, API key, Google AI Studio, or subscription is required.
- Reminders and notifications need manual testing on the target phone; battery optimization may delay notifications.

## Build
The GitHub Actions workflow is provided separately in `.github/workflows/build-apk.yml`. It installs Gradle and builds `app-debug.apk` on GitHub's runner. The APK is an unsigned debug build suitable for testing.

## Install
Download `app-debug.apk` from the successful GitHub Actions run artifact, open it on Android, and allow installation from that source if Android asks.
