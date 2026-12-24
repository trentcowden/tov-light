# AGENTS.md

Tov is a minimalist, offline Bible reader (Berean Standard Bible) for the Light Phone, built on the [Light SDK](https://github.com/lightphone/light-sdk). Kotlin + Jetpack Compose + Room.

## Repo layout: only `tool/` is ours

- **`tool/`** is the Tov tool. All app work happens here.
- **`scripts/`** and **`chapters.json`** are the Bible-text pipeline (see below).
- **Everything else** (`sdk/`, `plugin/`, `lint-rules/`, `examples/`, `builder/`, `signer/`, `trust-format/`, `docs/`, `.circleci/`) is the upstream Light SDK, merged in unchanged. **Do not edit it.** Light's build server compiles only `tool/` against its own pinned copy of the SDK, so SDK edits won't be in the build Light signs. Reading it for API reference is fine. `.github/workflows/tool.yml` is ours; it replaces upstream's release workflows.

## Commands

```sh
# Unit tests (fast; run these after any change in tool/)
./gradlew :tool:testDebugUnitTest -DlightSdk.toolOnly=true

# Exactly what CI runs
./gradlew :tool:testDebugUnitTest :tool:lintDebug :tool:assembleDebug -DlightSdk.toolOnly=true

# Install on a device/emulator running the Tool Manager (see docs/sideloading/README.md)
./gradlew :tool:uploadTool -Pdevice.ip=<ip> -Pdevice.token=<hex key>
```

`-DlightSdk.toolOnly=true` skips configuring the SDK's examples and server modules, which is much faster. CI uses JDK 17.

## Code map (`tool/src/main/kotlin/com/trentcowden/tov/`)

- `BibleScreen` / `BibleViewModel`: the `@InitialScreen` reader. Draws one chapter, bottom bar with prev / title / next, saves and restores scroll position.
- `ChapterText.kt`: `chapterToParagraphs()` turns verses into display paragraphs (gutter verse numbers, hanging opening quotes).
- `SearchScreen` / `SearchField.kt` / `BibleSearch.kt`: one page for going anywhere. A search field over the list of books, which narrows as you type (fuzzy matching). Names list books, a number after the name lists chapters ("ps 23"). Scrolling hides the keyboard.
- `ChapterListScreen`: the grid of chapters in a book.
- `ChapterNav.kt`: next/previous chapter across book boundaries.
- `data/`: Room `BibleDb` (read-only, seeded from `assets/bible.bin`), shared via `BibleDbHolder`. `ReadingPositionStore` keeps the reading position in the SDK's DataStore, separate from the Bible DB.

Screens extend `LightScreen<Result, VM>` and navigate with `navigateTo({ SomeScreen(it) }) { result -> ... }`. Keep pure logic (parsing, navigation, search) in plain functions/objects so it can be unit-tested without Android; tests live in `tool/src/test/`.

## UI conventions

- Use the Light SDK's components and tokens (`LightText`, `LightTextVariant`, `LightBottomBar`, `LightScrollView`, `LightTheme`, `LightThemeTokens`, `LightIcons`), not raw Material components or hard-coded colors and sizes.
- Size spacing in Light grid units (`x.gridUnitsAsDp()`), not raw dp. Name the values as constants (`PARAGRAPH_GAP_UNITS` etc.).
- The search page places the SDK's embedded keyboard (`LightEmbeddedLp3Keyboard`) itself, so the list can follow each keystroke. Light's `editText` and `LightTextInputEditor` can't do that: they fill the screen, and open Light's keyboard app when the phone has one, which only returns the text at the end. Use `editText` for any ordinary text entry. After an SDK update, check that search still types.
- Secondary or quiet text uses `lighten = true`.
- The tool is portrait-locked, asks for no permissions (the SDK adds some of its own to every APK), and works fully offline (`tool/lighttool.toml`). Keep it that way: no network, analytics, or new permissions. Light's `TOOL_GUIDELINES.md` applies (intentional use, privacy, no ads).

## Bible text pipeline

BSB USJ download → `scripts/usj_to_chapters.py` → `chapters.json` → `scripts/build_bible_db.py` → `tool/src/main/assets/bible.bin`.

The database is named `.bin` because Light's build server rejects `.db` assets, and must stay under 5 MiB (`BibleDbAssetTest` checks both).

Any change to the text or the DB schema must:

1. Regenerate `chapters.json` if the source or the cleanup rules changed (`python3 scripts/usj_to_chapters.py path/to/bsb_usj`). Review its diff. The wording must stay verbatim BSB apart from the documented cleanups.
2. Bump `BibleDb.VERSION` in `tool/src/main/kotlin/com/trentcowden/tov/data/BibleDb.kt`.
3. Run `python3 scripts/build_bible_db.py`, which stamps `VERSION` into the DB's `user_version`.

`BibleDbAssetTest` fails if the asset and `VERSION` disagree. Column names in `build_bible_db.py` must match the `@Entity` classes (`Verse`, `Book`, `ChapterTitle`). Room checks the schema when it opens the database. Don't hand-edit `bible.bin` or `chapters.json`.

## Commits and docs

- Conventional-commit subjects (`feat:`, `fix:`, `style:`, `refactor:`, `chore:`), lowercase and imperative. Bodies are short plain prose describing the user-visible effect and why.
- When a change adds or changes a user-facing feature, update the **Features** list in `README.md`.
- Comments explain *why* (layout reasoning, Room quirks), not what. Match the existing tone.
