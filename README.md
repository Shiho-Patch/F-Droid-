# <img src="app/src/main/ic_launcher-playstore.png" alt="F-Droid Build Status" height="40"></img> F-Droid Build Status

Android App to show the F-Droid build status from https://f-droid.org/repo/status/build.json and https://f-droid.org/repo/status/running.json

<a href="https://f-droid.org/en/packages/de.storchp.fdroidbuildstatus/">
                <img alt="Get it on F-Droid" src="https://fdroid.gitlab.io/artwork/badge/get-it-on.png" height="60" align="middle">
</a>


## Features

- Shows failed and successfull builds
- Shows build error log in detail screen
- Mark apps as favourite for sorting
- Notify about new build status, optionally only of your favourite apps

## Screenshots

<div>
    <img width="25%" src="fastlane/metadata/android/en-US/images/phoneScreenshots/1-mainscreen.jpg">
    <img width="25%" src="fastlane/metadata/android/en-US/images/phoneScreenshots/2-builddetails.jpg">
    <img width="25%" src="fastlane/metadata/android/en-US/images/phoneScreenshots/3-settings.jpg">
    <img width="25%" src="fastlane/metadata/android/en-US/images/phoneScreenshots/4-about.jpg">
</div>

## Legend

![currently running build cycle](artwork/directions_run-24px.png) currently running build cycle (running.json)

![last finished build cycle](artwork/history-24px.png) last finished build cycle (build.json)

![successful build](artwork/check-24px.png) successful build

![failed build](artwork/error_outline-24px.png) failed build, incomplete build cycle (maxBuildTimeReached)

![unknown build](artwork/help_outline-24px.png) unknown build

![non-favourite app](artwork/star_border-24px.png) non-favourite app

![favourite app](artwork/star-24px.png) favourite app

![disabled app](artwork/disabled_by_default_24dp.png) disabled app

![app needs update](artwork/upgrade_24dp.png) app needs update


## Translations

This app is translated at: <a href="https://weblate.bubu1.eu/projects/f-droid_build_status/">Weblate.bubu1.eu</a>.

<a href="https://weblate.bubu1.eu/engage/f-droid_build_status/">
    <img src="https://weblate.bubu1.eu/widgets/f-droid_build_status/-/strings-xml/svg-badge.svg" alt="Translation state">
</a>

## Artwork

- Logo derived from F-Droid: https://gitlab.com/fdroid/artwork
- Icons from: https://github.com/material-components/material-components
- Acryl painting from @mondstern: https://pixelfed.social/p/mondstern/254646998685323264 (many thanks  :heart_eyes:)

## Related Projects

- fdroid-build-checker: https://github.com/johnjohndoe/fdroid-build-checker
- F-Droid Monitor: https://monitor.f-droid.org/builds
