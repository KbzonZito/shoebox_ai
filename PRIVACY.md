# Privacy policy

[Español](PRIVACY.es.md) · Last updated: 2026-12-29

Shoebox AI sends what you turn on to Anthropic, with your own API key. The author of the app receives nothing: there is no server in between, no account, no ads and no analytics.

## What it sends, by function

| Function | What leaves the phone | When |
|---|---|---|
| Title and summary, sort, receipts, events | The text of the screenshot, the app it came from and when it was taken. For sorting, also the names of your categories | With each new screenshot, and with the old ones only if you ask |
| Ask the box | Your question and the text of up to 14 screenshots | When you ask |
| Describe pictures | The image, made smaller, with the app and the date | With each new screenshot that has hardly any text |
| Translate, tidy up as a note | The text of that screenshot, the app and the date | When you tap it |
| Suggest collections | Titles, apps and dates of up to 200 screenshots | When you tap it |

Screenshots can have what other people wrote to you. Consider that before turning a function on.

## What it never sends

The vault, the apps left out in Shoebox, and screenshots marked "Don't use AI". Shoebox applies this before anything reaches this app.

Card numbers, accounts, passwords and codes are covered on the phone first. That filter recognizes patterns and can fail. In images it covers only what the phone could read as text.

## Where it goes

To Anthropic's API (`api.anthropic.com`), under [the terms of your own API account](https://www.anthropic.com/legal/commercial-terms). Anthropic decides how long it keeps what it receives. The answers to old screenshots, read together, stay available there for up to 29 days.

## What stays on the phone

Your key, encrypted with Android's Keystore. What you turned on, your limit and what you have spent. The last 100 requests, which you can clear. Nothing of this goes in Android's backup or to a new phone. Uninstalling the app deletes it all.

## Contact

[Open an issue](https://github.com/KbzonZito/shoebox_ai/issues). It is public: don't include private information, and never your key.
