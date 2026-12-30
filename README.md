# Shoebox AI

[Español](README.es.md)

An optional companion for [Shoebox](https://github.com/KbzonZito/screenshot_organizer), the screenshot organizer. Shoebox has no internet permission and never will. This separate app does, and it only talks to Anthropic's API, with your own key.

Without it, Shoebox works the same. With it, it can also:

- Give new screenshots a **title and a summary**, so you find them by what they are about.
- **Sort** the ones the phone isn't sure about, **read receipts** and complete **events** (you confirm each event).
- **Answer a question** with your screenshots, and show which ones it used.
- **Describe pictures** with hardly any text.
- **Translate** a screenshot, or turn its text into a clean **Markdown note**.
- **Suggest collections**: one trip, one purchase, one project.
- Read your **old screenshots** together, at half the price.

Everything is off until you turn it on, one function at a time, and each one tells you first what leaves the phone.

## Install

Android 12 or newer, with Shoebox 0.7.0 or newer.

1. Download the APK from [the latest release](https://github.com/KbzonZito/shoebox_ai/releases/latest) and open it.
2. Create an API key in the [Claude Console](https://platform.claude.com/keys/api-keys), with the scope of one workspace. The API is paid apart from a Claude subscription.
3. Paste it in Shoebox AI and turn on what you want.

It uses Claude Haiku 5.5. The app estimates what you spend and stops at a monthly limit that you choose (US$1 to start with).

## What leaves and what doesn't

- It sends **text**, not images. Only "Describe pictures" sends the image, made smaller.
- **Never**: the vault, the apps you leave out (banks and password managers, to start with) and screenshots marked "Don't use AI".
- Card numbers, accounts, passwords and codes are covered on the phone before sending. **This filter recognizes patterns and can fail.**
- **What was sent** shows the last 100 requests, word for word.
- The answers can only fill in fixed fields. They can't delete, share or open anything, and never change what you corrected.

Your key is encrypted with Android's Keystore, stays out of backups, and Shoebox never sees it. [Privacy policy](PRIVACY.md)

## Check it yourself

Its only permission is internet, and every build fails if another one appears. It answers only to an app signed with the same key as itself. GitHub signs where each APK was built:

```bash
gh attestation verify shoebox-ai-X.Y.Z.apk -R KbzonZito/shoebox_ai
```

SHA-256 of the signing certificate, the same as Shoebox:

```
D5:1E:79:75:E4:F6:4E:63:F9:59:25:EB:8D:1F:C2:D8:54:02:F0:DF:E0:17:E1:51:8F:03:40:07:94:91:CC:79
```

## Build

```bash
scripts/build-apk.sh
```

Needs JDK 21 and the Android SDK. `./gradlew assembleShrunk` builds a test version that accepts another server (`--es server http://127.0.0.1:8787` when starting it).

## License

[GPL-3.0](LICENSE). See [LICENSES.md](LICENSES.md) for what it includes. Not made or endorsed by Anthropic; Claude is its trademark.
