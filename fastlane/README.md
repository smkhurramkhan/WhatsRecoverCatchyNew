fastlane documentation
----

# Installation

Make sure you have the latest version of the Xcode command line tools installed:

```sh
xcode-select --install
```

For _fastlane_ installation instructions, see [Installing _fastlane_](https://docs.fastlane.tools/#installing-fastlane)

# Available Actions

## Android

### android validate_listing

```sh
[bundle exec] fastlane android validate_listing
```

Check every locale JSON: same keys as en-US, Play limits (30/80/4000), no trademarks

Usage: fastlane android validate_listing [locales:de-DE,fr-FR]

### android build_listing

```sh
[bundle exec] fastlane android build_listing
```

Write title/short/full description txt files, render the feature graphic + 6 screenshots per locale, and copy them to the tablet folders

Usage: fastlane android build_listing [locales:de-DE,fr-FR] [text_only:true]

### android tablet_screenshots

```sh
[bundle exec] fastlane android tablet_screenshots
```

Copy each locale's phone screenshots into the 7-inch and 10-inch tablet folders

1080x1920 (9:16) meets Play's tablet rules. To use dedicated tablet art, put it in those folders and skip this lane

### android check_listing

```sh
[bundle exec] fastlane android check_listing
```

Dry run: send everything to Google Play for validation without publishing

### android upload_listing

```sh
[bundle exec] fastlane android upload_listing
```

Upload store listing text + feature graphic + phone, 7-inch and 10-inch tablet screenshots

Uploads in batches (each batch is saved to Play on its own) and retries network errors

Usage: fastlane android upload_listing [locales:de-DE,fr-FR] [batch_size:10] [text_only:true] [validate_only:true]

### android release_listing

```sh
[bundle exec] fastlane android release_listing
```

Build everything, then upload

----

This README.md is auto-generated and will be re-generated every time [_fastlane_](https://fastlane.tools) is run.

More information about _fastlane_ can be found on [fastlane.tools](https://fastlane.tools).

The documentation of _fastlane_ can be found on [docs.fastlane.tools](https://docs.fastlane.tools).
