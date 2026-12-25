# Tov for Light Phone

Tov is a minimalist, offline Bible reader for the Light Phone III. Read the Berean Standard Bible in a clean, simple layout, and search or browse to jump to any chapter.

Based on my iOS app Tov. Built with the [Light SDK](https://github.com/lightphone/light-sdk).

## Features

- Berean Standard Bible, fully offline
- Clean layout: no indents, verse numbers and opening quotes hang in the margin
- Psalm titles shown above verse 1
- Prev / next chapter buttons in the bottom bar
- Tap the title to go anywhere: scroll the list of books, or type to narrow it, like "ps 23" or "1co13"
- Remembers your chapter and scroll position

## Screenshots

<img src="screenshots/1-reader.png" width="240" alt="Reading Matthew 6" /> <img src="screenshots/2-search.png" width="240" alt="Typing lk 2 finds Luke 2" /> <img src="screenshots/3-psalm.png" width="240" alt="Psalm 23 with its title" /> <img src="screenshots/4-books.png" width="240" alt="Book list" />

## Installing

Side-load only for now. Tov isn't in Light's Tool Library yet.

Turn on USB debugging in Android's own settings (**Developer options → USB debugging**), not LightOS's. Then download the APK from [Releases](../../releases) and either drop it on [Light Phone Manager](https://github.com/greghare/light-phone-manager), or run:

```sh
adb install -r tov-*.apk
```

To update, install the new APK the same way. No need to uninstall first. Uninstalling deletes your reading position.

## Privacy

Everything stays on the phone. No accounts, analytics or ads. Tov never goes online and asks for no permissions, though Android lists a few that the Light SDK adds to every tool.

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
3. Run `python3 scripts/build_bible_db.py` to rebuild `tool/src/main/assets/bible.bin`.

Existing installs replace their database on next launch. Reading position is stored separately and survives.

## Credits

Unofficial; not affiliated with The Light Phone, Inc.
