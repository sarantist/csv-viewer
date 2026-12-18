# CSV Viewer

[![CI](https://github.com/sarantist/csv-viewer/actions/workflows/ci.yml/badge.svg)](https://github.com/sarantist/csv-viewer/actions/workflows/ci.yml)

CSV Viewer is an Android app that downloads a CSV file, works out the type of each column and
shows the data as a table.

<img src="docs/screenshot.png" alt="The sample CSV file shown as a table" width="300">
<img src="docs/cell-dialog.png" alt="A tapped cell's full value in a dialog" width="300">

## Getting started

You can build the app from source, or install the debug build that CI produces.

### Requirements

- Android Studio Quail 4 (2026.1.4) or newer. Older versions can't open a project that uses
  AGP 9.4.1 and compileSdk 37.2.
- Android SDK Platform 37.2, from the SDK Manager. The app runs on Android 8.0 (API 26) and newer.
- JDK 21. Gradle downloads it if it is missing. To start Gradle from the command line you need
  JDK 17 or newer on `JAVA_HOME` or the `PATH`; the JDK bundled with Android Studio works.
- A phone or emulator with internet access, because the app downloads the file when it starts.

### Build and run

Open the project in Android Studio and run the `app` configuration, or use Gradle from the
command line:

| Command                     | What it does                                                 |
|-----------------------------|--------------------------------------------------------------|
| `./gradlew installDebug`    | Builds the debug app and installs it on a phone or emulator. |
| `./gradlew check`           | Runs the unit tests, ktlint, detekt and Android Lint.        |
| `./gradlew connectedCheck`  | Runs the UI tests on a phone or emulator.                    |
| `./gradlew assembleRelease` | Builds the unsigned release APK in `app/build/outputs/apk/`. |

### Configure the CSV source

The app reads one file, set by `CSV_URL` in [app/build.gradle.kts](app/build.gradle.kts). To try
another file, change `CSV_URL` to the file's HTTPS address and run the app again.

A file on an internal server works the same way, as long as the phone or emulator can reach it,
for example over a VPN. If the server's certificate comes from a company CA, add that CA for the
server's domain in the [network security config](app/src/main/res/xml/network_security_config.xml).

### Install without building

Each CI run uploads the debug APK as the artifact `csv-viewer-debug-apk`. Download it from the
run's page under the repository's Actions tab (GitHub requires a sign-in), unzip it and install
it with `adb install app-debug.apk`.

## Architecture

The app uses MVVM with a single UI state and unidirectional data flow.

<img src="docs/architecture.svg" alt="TableScreen, TableViewModel and CsvRepository in the app module, and parseCsv in the csv-parser module, with requests flowing right and results flowing back left">

- **MVVM.** `TableViewModel` owns the screen state and survives configuration changes.
- **Single UI state.** The ViewModel exposes one immutable `TableUiState` (`Loading`, `Error` or
  `Success`) as a `StateFlow`, so contradictory states, such as loading with an error, cannot be
  represented.
- **Unidirectional data flow.** State flows down to the UI, and events flow up as callbacks such
  as `onRetry` and `onCellClick`. `TableScreen` is stateless and `TableRoute` connects it to the
  ViewModel, so tests can render the screen in any state without a ViewModel. MVI would add
  little for a single screen.
- **Repository.** The ViewModel depends on the `CsvRepository` interface. Its implementation,
  `NetworkCsvRepository`, downloads, parses and types the file on the IO dispatcher. Unit tests
  replace it with a fake.
- **Dependency injection.** Hilt. The network bindings sit in their own module, so the end-to-end
  tests replace only the network.
- **Modules.** `:app` holds the app. `:csv-parser` is a pure Kotlin module with no Android or
  third-party dependencies, so it is reusable and tested on the JVM.

## How it works

### Download

The download is all or nothing: the user sees either the whole table or an error, never part of
a file.

- OkHttp streams the response straight into the parser on a background thread. The table is
  shown once the whole file has been read and typed.
- OkHttp's default timeouts apply. There is no limit on the total download time, so a large file
  on a slow connection still loads.

### Parsing

`:csv-parser` is the app's own CSV parser, designed and implemented for this project without any
third-party CSV library. It streams: `parseCsv(InputStream)` reads the file as it arrives, so the
file is never held as one large string or written to disk. It returns every value as text and
leaves the types to the app.

- It follows RFC 4180: quoted fields, `""` for a quote inside a quoted field, and commas and line
  breaks inside quotes.
- It also accepts LF and CR line endings, a missing final line break and a UTF-8 byte order mark,
  which common tools produce. Blank lines are ignored.
- The first row is the header. A row with a different number of values, or with broken quoting,
  is skipped, and the line it starts on is reported so the app can warn the user.
- A row with broken quoting is skipped only up to its first line break, so one stray quote can't
  swallow the rest of the file.
- If the header itself has broken quoting, the columns are unknown, and parsing fails with
  `CsvFormatException`.

### Column types

Other files have unknown columns, so the app infers a type for each column from all of its
values, not from a sample. A column gets the first type that every value fits:

1. **Integer.** Whole numbers written plainly, such as `42`, `-7` or `3000000000`, stored as a
   `Long` so large IDs and amounts in cents fit. Values with a leading `0` or `+`, such as `007`
   or `+31612345678`, stay text, so IDs and phone numbers keep their exact form.
2. **Date.** An ISO 8601 date (`1978-01-02`) or date and time, with a `T` or a space between them
   (`1978-01-02T14:30` or `1978-01-02 14:30`, seconds optional). If every time in a column is
   midnight, the column shows dates only, so birth dates appear without a time.
3. **Text.** Everything else.

Empty cells, including cells with only spaces, are ignored when choosing a type, and a column
with only empty cells is text. Quotes belong to the CSV format, not to the value, so `"7"` is the
number 7.

Dates in a CSV file carry no time zone, so the app reads them as `LocalDateTime` and never
converts them: `1978-01-02` is 2 January on every phone. Converting would shift a birth date by
a day in some time zones.

### Table

The table is a plain grid, so it works for any CSV file.

- The header row stays at the top, and the header and rows scroll sideways together.
- Each column is as wide as its header and the values in its first 100 rows, up to 280 dp, so a
  large file doesn't delay the first frame. Longer values end in an ellipsis.
- Tapping a non-empty cell opens a dialog with the column name and the full value. The open cell
  is part of the ViewModel's state, so the dialog stays open when the phone rotates.
- Integers are right-aligned and shown as written, without thousands separators, so IDs and years
  look as they do in the file.
- Dates follow the device's locale, such as `2 Jan 1978` in the UK or `Jan 2, 1978` in the US.
  Columns with times also show the seconds.
- Empty cells show a dimmed dash.
- Colours come from the Material 3 theme. Dark mode follows the system, with dynamic colour on
  Android 12 and later.
- For accessibility, the header cells are marked as headings, screen readers hear dates in full
  and empty cells as "Empty", a cell tap is announced as "Show full value", and cells and the
  Retry button are at least 48 dp tall.

### Errors and warnings

Problems are reported at three levels, from mildest to most serious:

- **A value that doesn't fit a type**, such as `abc`, `007` or `1.5` in a column of numbers,
  makes the whole column text, without a warning. Nothing is lost, and the app can't tell a typo
  from a column of codes, so a warning would also fire on valid files.
- **A row that breaks the CSV format** is skipped. A warning above the table gives the number of
  skipped rows and up to 10 of their line numbers.
- **A failed download**, such as an HTTP error or a dropped connection, **or an unreadable
  header** shows an error with a Retry button. One message covers every failure, because the
  user's next step is the same.

## Security considerations

The sample file contains personal data, such as names and dates of birth, so the app treats
every file as sensitive.

- **Memory only.** OkHttp has no cache, and the parser reads straight from the network, so the
  file is never written to disk. The table is not saved in the instance state either; if Android
  stops the app in the background, the file is downloaded again.
- **No logging**, so no values from the file reach logcat.
- **HTTPS only.** A network security config blocks cleartext traffic. Android does this by
  default from API 28; the config also covers API 26 and 27.
- **No backup.** `allowBackup` is `false`, and the app stores nothing on disk.
- **No screenshots in release builds.** `FLAG_SECURE` blocks screenshots and blanks the
  recent-apps preview. Debug builds leave it off, so screenshots and screen sharing work for
  development and demos.
- **No copying.** Values can't be selected or copied, so they never reach the clipboard.
- **Links stay text.** A link in a file could lead to a phishing page. Avatar URLs are text too,
  so the app makes no request to a third party for each row. A production app would serve
  avatars from its own backend.
- **R8** shrinks and obfuscates the release build.
- **No certificate pinning.** The file is hosted on GitHub, which can change its certificates at
  any time, so a pin would break the app. A production app would pin its own backend's public
  key, with a backup pin.
- **`CSV_URL` is not a secret.** Anyone can read it from the APK, so a file that must stay
  private needs authentication on the server.

## Testing and CI

The tests are split into fast JVM tests and UI tests that need a phone or emulator.

- **Unit tests** (`./gradlew check`) cover the parser, type inference, the repository against
  MockWebServer, the ViewModel's states with a fake repository, and cell formatting.
- **Compose UI tests** (`./gradlew connectedCheck`) render the stateless screen in each state,
  including an open cell, and check the accessibility points listed under Table.
- **End-to-end tests** (`./gradlew connectedCheck`) start the real app with Hilt and serve the CSV
  from MockWebServer. They check that the table appears, that Retry recovers from a server
  error, and that recreating the activity, as rotation does, keeps the table without a second
  download. The test server uses HTTPS, so the app's block on cleartext traffic stays the same
  in every build.

`./gradlew check` also runs ktlint, detekt and Android Lint. Lint treats warnings as errors in both
modules, except the checks that report newer versions of libraries, plugins or the SDK, which
would fail an unchanged build whenever something new is released.

GitHub Actions runs `./gradlew check assembleRelease assembleDebug` on every push and pull request,
and uploads the debug APK (see [Install without building](#install-without-building)). A second
job runs the UI tests on an Android emulator.

## Limitations

**Parsing**

- Only UTF-8 text and comma separators are supported. Invalid UTF-8 bytes show as `�`.
- Spaces around values are kept, as RFC 4180 requires. A quote that doesn't start a value is kept
  as plain text.
- Because blank lines are ignored, an empty value in a one-column file must be written as `""`.
- Recovery from broken quoting is a best guess. In rare cases, the lines after a stray quote can
  still form a row with wrong values.
- Line numbers count lines in the file, not rows, so a row with line breaks inside quotes is
  reported by its first line.

**Column types**

- Decimals, and numbers too big for a `Long`, stay text.
- Dates with a time zone or offset, such as `Z` or `+01:00`, stay text, because showing them
  would need a time-zone conversion.
- Other date formats, such as `02-01-1978`, stay text. Guessing would read `02-01` as February in
  one file and as January in another.
- Values are not trimmed, so ` 42` with a leading space is text.

**Table**

- The whole table is kept in memory, so the device's memory limits the file size.
- A value after the first 100 rows that is wider than its column is cut off; tapping it shows
  it in full.
- There is no zoom, sorting or search.
- Fractions of a second are not shown, and times follow the locale's 12- or 24-hour clock rather
  than the phone's setting.

## AI assistance

Built with AI-assisted tooling; all design decisions and code were reviewed by me.
