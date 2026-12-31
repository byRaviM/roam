<div align="center">

<picture>
  <source media="(prefers-reduced-motion: reduce) and (max-width: 700px)" srcset="docs/pictures/hero-narrow.webp">
  <source media="(prefers-reduced-motion: reduce)" srcset="docs/pictures/hero-wide.webp">
  <source media="(max-width: 700px)" srcset="docs/pictures/hero-narrow-moving.webp">
  <img src="docs/pictures/hero-wide-moving.webp" width="100%" alt="A burgundy passport opens on an engraved globe. Stamps for France, Japan and Morocco land on the pages, with a dashed one for Iceland in 2027. Roam: a passport for everywhere you have been, kept on your phone. 250 countries, 5,348 regions, no internet access, Android 8 and newer.">
</picture>

<a href="#install"><img src="docs/pictures/tab-install.webp" width="170" alt="Install"></a>
<a href="#how-it-works"><img src="docs/pictures/tab-how.webp" width="170" alt="How it works"></a>
<a href="#docs"><img src="docs/pictures/tab-docs.webp" width="170" alt="Docs"></a>
<a href="#build-it-yourself"><img src="docs/pictures/tab-build.webp" width="170" alt="Build it"></a>

</div>

# Roam: an offline visited countries tracker for Android

Roam is a free and open source Android app that keeps track of the countries and regions you have visited, and the trips you still want to make. Think of a scratch map in the form of a passport: countries fill with ink on a 3D globe, every visit leaves a stamp, and a home screen widget counts the days to your next trip. It works without an account, a server or a connection.

- **Visited countries map:** a globe you can turn, zoom and tap, with visited and planned countries marked
- **Flag collection:** 250 countries and territories, sorted by continent, with search
- **Travel log:** a stamp for each visit, with a month and year, a year only, or no date
- **Regions:** 5,348 states, provinces and other regions to tick off
- **Travel wishlist:** plans with an exact day, a month, a year, or just someday
- **Trip countdown widget:** the days until your next trip, on the home screen
- **Travel statistics:** countries per year and per continent
- **Private by design:** no internet permission, no account, no ads, no tracking
- **Backup:** kept up to date in a file you pick, for example in Google Drive
- **AdventureLog import:** brings your visited regions over

## What's inside

<picture>
  <source media="(max-width: 700px)" srcset="docs/pictures/screens-1-narrow.webp">
  <img src="docs/pictures/screens-1-wide.webp" width="100%" alt="Three screens. Globe: visited countries filled with ink and planned ones ringed in red. Flags: all 250 countries by continent, with a stamp around the collected ones. Country: Japan with stamps for April 2024 and 2017, and a checklist of 47 regions.">
</picture>
<br><br>
<picture>
  <source media="(max-width: 700px)" srcset="docs/pictures/screens-2-narrow.webp">
  <img src="docs/pictures/screens-2-wide.webp" width="100%" alt="Plans: a wishlist with Iceland in 73 days, Vietnam, Peru and New Zealand. Stats: countries per year and per continent. Backup: automatic backup, restore and import. Below them, the countdown widget in two sizes.">
</picture>

<sub>The travels in these pictures are made up. The screens come from the app's own code, run in its tests.</sub>

## How it works

<picture>
  <source media="(max-width: 700px)" srcset="docs/pictures/trip-narrow.webp">
  <img src="docs/pictures/trip-wide.webp" width="100%" alt="A trip in four steps. Wish for it: add a country with no date. Give it a date: a year, a month or a day. Watch it get closer: the widget counts down. Stamp it: once the date has passed, Roam asks if you went.">
</picture>
<br><br>
<picture>
  <source media="(max-width: 700px)" srcset="docs/pictures/data-narrow.webp">
  <img src="docs/pictures/data-wide.webp" width="100%" alt="Your travels are one file, travels.json. In come a regions import from AdventureLog, or a Roam backup. Out goes a copy to a backup file you pick, again after every change. The widget reads the same file. Roam has no internet permission.">
</picture>
<br><br>
<picture>
  <source media="(max-width: 700px)" srcset="docs/pictures/globe-narrow.webp">
  <img src="docs/pictures/globe-wide.webp" width="100%" alt="The globe in four steps. A map where each pixel holds a country number, the same map in your colours, that map engraved on a ball, and dashed rings around planned countries.">
</picture>

## Install

1. On your phone, open the [latest release](../../releases/latest) and download the `.apk` file.
2. Open it. Android asks once whether your browser may install apps. Allow it, then tap **Install**.
3. In Roam, tap the cloud button on the globe and choose where the backup file goes, for example Google Drive.
4. Hold an empty spot on your home screen, choose **Widgets**, and drag **Roam** out.

> [!TIP]
> **Coming from AdventureLog?** On your AdventureLog website, open **Settings**, then **Backup & Restore**, and tap **Download Backup**. In Roam, tap the cloud button, then **Import AdventureLog backup**, and choose that zip. Your visited regions are added to what is already there. Visit dates are not in Roam's import, so add those by tapping a country.

> [!NOTE]
> Version 1.0.0 has passed its automated tests, but it is new on real phones. [What still needs a try on a phone](docs/HANDOFF.md#not-tested-yet) is written down. Found something? [Open an issue](../../issues).

## Questions

**Does it work without internet?** Yes, always. The map, flags and regions are inside the app, and Android would not let it go online: it has no internet permission. Only the Google Drive app, if you choose to back up there, uses a connection.

**Where is my travel data?** In one small JSON file on your phone. A copy goes to the backup file you pick, and into Android's own backup if that is on. [More about your data](docs/data.md).

**Does it track my location?** No. You add countries and visits yourself.

**Is it on Google Play or F-Droid?** Not now. Install it from the [releases page](../../releases/latest).

**Is there an iPhone or web version?** No, only Android 8 and newer.

**Can it plan routes or keep a photo journal?** No. Roam keeps countries, regions, visits and plans. For a self-hosted journal with places, photos and trips, look at [AdventureLog](https://github.com/seanmorley15/AdventureLog).

## Docs

| Page | Read it for |
|---|---|
| [Architecture](docs/architecture.md) | How the code fits together, and why it is built that way |
| [Your data](docs/data.md) | The file format, backup, the AdventureLog import, and where the world map comes from |
| [Design](docs/design.md) | Colours, typefaces, stamps and security print |
| [Building and releasing](docs/building.md) | Building, testing, signing, and redrawing these pictures |
| [Handoff](docs/HANDOFF.md) | Current state, decisions and what comes next |

## Build it yourself

You need JDK 17 or newer and the Android SDK with platform 37.

```sh
git clone https://github.com/byRaviM/roam.git
cd roam
./gradlew :app:assembleDebug        # the app, in app/build/outputs/apk/debug
./gradlew :app:testDebugUnitTest    # the tests, and a picture of every screen in build/pictures
```

## Licence and credits

Roam is open source under the [MIT licence](LICENSE). It is not connected to the AdventureLog project. It builds on:

- Globe code and map raster from [AdventureLog-Client](https://github.com/DesarrolloAntonio/AdventureLog-Client) by Antonio Corrales, [MIT](LICENSE-AdventureLog-Client). The map itself is [Natural Earth](https://www.naturalearthdata.com), public domain.
- Countries and regions from the [Countries States Cities Database](https://github.com/dr5hn/countries-states-cities-database), [ODbL 1.0](https://opendatacommons.org/licenses/odbl/1-0/).
- Marcellus, Sofia Sans, Sofia Sans Extra Condensed and Share Tech Mono, SIL Open Font License 1.1.

The list of countries and regions in `app/src/main/assets/world.json` stays under the ODbL, not MIT. All licence texts are in [licences.txt](app/src/main/assets/licences.txt), and in the app under the cloud button.

<picture>
  <source media="(max-width: 700px)" srcset="docs/pictures/end-narrow.webp">
  <img src="docs/pictures/end-wide.webp" width="100%" alt="Have a good trip. There is always room for another stamp.">
</picture>
