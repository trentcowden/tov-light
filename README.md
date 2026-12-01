# Tov for Light Phone

A minimalist Bible reader for the Light Phone, based on my iOS app Tov. Built with the [Light SDK](https://github.com/lightphone/light-sdk).

## Features

- Berean Standard Bible, fully offline, no permissions
- Clean layout: no indents, verse numbers and opening quotes hang in the margin
- Psalm titles shown above verse 1
- Prev / next chapter buttons in the bottom bar
- Tap the title to go anywhere: type a reference like "ps 23" or "1co13", or browse by book
- Remembers your chapter and scroll position

## Screenshots

<img width="1080" height="1240" alt="Screenshot_20260718_174412" src="https://github.com/user-attachments/assets/e58c6598-7b43-4132-8124-5db1b517ff16" />
<img width="1080" height="1240" alt="Screenshot_20260718_174425" src="https://github.com/user-attachments/assets/87df02f7-99a3-4e88-acbc-ecaf6737d99d" />
<img width="1080" height="1240" alt="Screenshot_20260718_174434" src="https://github.com/user-attachments/assets/2567da70-8aca-48cc-8762-869e2918841a" />
<img width="1080" height="1240" alt="Screenshot_20260718_174447" src="https://github.com/user-attachments/assets/0f5f58cb-9691-40c3-8cd9-9faf54832dc0" />

## Bible text

The Holy Bible, Berean Standard Bible, BSB is produced in cooperation with Bible Hub, Discovery Bible, OpenBible.com, and the Berean Bible Translation Committee. This text of God's Word has been dedicated to the public domain.

Text is from the BSB's USJ download (March 8, 2026; [terms](https://berean.bible/terms.htm)). Section headings, cross references, and footnotes are left out, and a few export quirks are cleaned up (see [`scripts/usj_to_chapters.py`](scripts/usj_to_chapters.py)). The wording is otherwise verbatim.

## Development

The tool lives in [`tool/`](tool). Everything else is the upstream Light SDK, unchanged. Don't edit it: Light's build server only compiles `tool/` against its own copy of the SDK.

```sh
./gradlew :tool:testDebugUnitTest -DlightSdk.toolOnly=true
```

### Updating the Bible text

1. Download the BSB in USJ format from [berean.bible](https://berean.bible/downloads.htm), unzip it outside the repo, and run `python3 scripts/usj_to_chapters.py path/to/bsb_usj`. Review the `chapters.json` diff.
2. Bump `VERSION` in [`BibleDb.kt`](tool/src/main/kotlin/com/trentcowden/tov/data/BibleDb.kt).
3. Run `python3 scripts/build_bible_db.py` to rebuild `tool/src/main/assets/bible.db`.

Existing installs replace their database on next launch. Reading position is stored separately and survives.
