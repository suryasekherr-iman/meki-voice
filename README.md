# Meki — phone ka voice control (v2.4)

Bolkar phone chalane wala Android app. Aap "meki" (ya jo naam set karo) bolte ho, phir command.

- versionCode 6, versionName 2.4, minSdk 26, targetSdk 34
- 22 unit test (ParserTest + MixedLangTest) — build se pehle chalte hain
- Bhasha: en-IN primary (jawab Latin me), hi-IN / bn-IN switch

## Kya kar sakta hai (41 command)

App kholna · torch · back / home / recents · type · click · scroll ·
call · dial · WhatsApp message / SMS · WhatsApp chat / call · email ·
Google search · YouTube · volume up-down / mute / unmute ·
play-pause / next / previous · battery · time · date ·
WiFi / Bluetooth / data / airplane / brightness / settings panel ·
DND on-off · notification shade · lock · screenshot · alarm · timer · navigate

## Faisle

- Mixed bhasha = en-IN primary, jawab Latin me (screen ke live log me)
- Time window optional — default 24x7
- TTS default OFF
- Fuzzy matching ("opana" = "open")
- Match na ho to Google search
- Devanagari / Bengali utterance pehle Latin me badalta hai, phir match hota hai

## Android jo nahi deta

- WiFi / Bluetooth seedha on-off nahi — sirf panel khulta hai
- Google speech ka chhota beep band nahi ho sakta
- Payment / OTP / bank wale kaam nahi

## Build

