<div align="center">

<img src="docs/logo.png" width="96" alt="Bloomling logo" />

# Bloomling

### A mood diary where every day grows a flower and little garden folk come to visit

[Website](https://bigdevwhale.github.io/stillcraft/apps/bloomling/) · [Download APK](https://github.com/bigdevwhale/bloomling/releases/latest/download/Bloomling.apk) · [Русский](README.ru.md) · [Changelog](CHANGELOG.md)

[![Android CI](https://github.com/bigdevwhale/bloomling/actions/workflows/android.yml/badge.svg)](https://github.com/bigdevwhale/bloomling/actions/workflows/android.yml)
![Android 9+](https://img.shields.io/badge/Android-9%2B-3C9D50?logo=android&logoColor=white)
![UI](https://img.shields.io/badge/UI-EN%20%7C%20RU-6C77B6)
[![License: MIT](https://img.shields.io/badge/license-MIT-4C7A35)](LICENSE)

</div>

Bloomling is a mood diary without little coloured squares. In the evening you tell your companion about the day: the mood, its shade, what the day had in it, a line for the diary if you like. A flower of that day grows in the beds by the path – sadness grows cacti, joy sunflowers, calm daisies. The week's flowers bring guests: little beings of berries, petals, pods and leaves, each coming for its own kind of week. No ads, no account, no streaks to lose.

<p align="center">
<img src="docs/screenshots/en/1-garden.png" width="200" alt="The garden">
<img src="docs/screenshots/en/2-talk.png" width="200" alt="Telling about the day">
<img src="docs/screenshots/en/3-postcard.png" width="200" alt="A postcard from the walk">
</p>

## How it works

- **A flower for every day.** Eight moods and twelve shades make ninety-six flowers. The beds hold the last nine days; the rest is in the calendar of the book.
- **A walk and a postcard.** After you tell about the day, your companion goes for a walk in the valley and brings a postcard in the morning: who it met, what it found and which day of your diary it remembered. A day with a diary line sends it further, where hats and garden things turn up.
- **Guests.** 300 garden folk in 15 families, each with a gift: one sits with you on sad days, another lets you rest, a third comes for days with people. They come for the kind of week you had, so one mark can't call them. Until the day is told a guest is a silhouette with a riddle. Invite it to live in the valley, or let it go.
- **Trust.** Days together and favourite treats grow trust. Each level opens a chapter of a resident's story, and a friend builds itself one of 100 little houses in the valley.
- **The week's bouquet.** Seven told evenings gather into a bouquet with the line of the week.
- **The book.** Guests you met, the calendar with the month in moods, a herbarium of days to keep, 32 badges and a chronicle of each year.
- **The shop.** Dew comes for telling about your day. It buys treats, 16 hats and 16 things for the garden, which you move anywhere with a finger. Missing days costs nothing.

<p align="center">
<img src="docs/screenshots/en/4-valley.png" width="200" alt="The valley">
<img src="docs/screenshots/en/5-calendar.png" width="200" alt="The calendar">
<img src="docs/screenshots/en/6-guests.png" width="200" alt="Guests">
</p>

Also: a home-screen widget with the mood buttons, a quiet evening reminder, a photo of the day, your own things for the day and optional cycle marks.

## Install

Download [Bloomling.apk](https://github.com/bigdevwhale/bloomling/releases/latest/download/Bloomling.apk) on a phone with Android 9 or newer, open it and allow installs from that source when Android asks.

## Privacy

Everything stays on the phone, and the app makes no network requests. See [PRIVACY.md](PRIVACY.md).

**Lingvale** is our own app, a village where the pets of all our apps live together. If it is installed, Bloomling answers it and only it, checked by its signature: it sends the residents and, for each day, the mood, shade, energy and ticked things – never your diary lines or photos.

## Building

```
./gradlew assembleDebug                  # app.bloomling.dev
./gradlew assembleDebug -Pdemo           # a year of marks and a full valley (app.bloomling.demo)
./gradlew assembleDebug -Pdemo -Pshots -Pdemolang=en   # the same, without tips or motion
tools/capture.sh en                      # screenshots into docs/screenshots/en
python tools/build_catalog.py            # residents and houses → app/src/main/assets/catalog.json
python tools/gen_art.py [sheet]          # draws art sheets with Codex
python tools/cut.py [sheet]              # cuts the sheets into drawables
python tools/hats.py                     # finds where each resident wears a hat
```

The art was drawn with Codex image generation; the residents, their stories and riddles were written for this app.

Part of [StillCraft](https://bigdevwhale.github.io/stillcraft/) – small free apps without ads.

## License

MIT
