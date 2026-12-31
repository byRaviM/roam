# Your data

## The file

Everything you enter is in one file, `travels.json`. A Roam backup is a copy of it.

```json
{
  "version": 1,
  "visits": [
    { "id": "5f0c", "country": "JP", "date": { "year": 2024, "month": 4 }, "note": "" }
  ],
  "regions": ["JP-13", "JP-26"],
  "plans": [
    { "id": "9a41", "country": "IS", "date": { "year": 2027, "month": 3, "day": 14 }, "note": "" }
  ]
}
```

- A date has a year, a year and month, or all three. `null` means no date.
- A country counts as visited once it has a visit or a ticked region.
- Entries the app doesn't know, such as a country that no longer exists, are skipped when reading.
- A change that older versions can't read must raise `version`. Older apps then refuse the file and ask for an update.

## Where copies go

| Copy | When | Who can turn it off |
|---|---|---|
| The backup file you pick | About 1.5 seconds after each change | You, under the cloud button |
| Android's own backup to your Google account | When Android decides, if it is on for your phone | You, in the phone's settings |

Nothing else leaves the phone. The app has no internet permission.

## Import from AdventureLog

Roam reads the zip from **Settings > Backup & Restore > Download Backup** on the AdventureLog website. It takes the `visited_regions` list and adds those regions. It doesn't read locations, trips, photos or dates.

Region ids are built the same way as on an AdventureLog v0.14 server, such as `FR-IDF`, so they match one to one. Roam tells you how many it found and how many it didn't recognise.

## The world

| Data | Source | Licence | In the app |
|---|---|---|---|
| 250 countries and territories, 5,348 regions | [Countries States Cities Database](https://github.com/dr5hn/countries-states-cities-database) v5.2.0 | ODbL 1.0 | `assets/world.json`, made by `tools/build_data.py` |
| Country map, 4096 by 2048 | [Natural Earth](https://www.naturalearthdata.com), through [AdventureLog-Client](https://github.com/DesarrolloAntonio/AdventureLog-Client) | Public domain, code MIT | `assets/earth.dat`, gzip |

The 250 follow the ISO country codes, so territories such as Greenland count separately. A country without regions gets one region that stands for all of it.

To update the list, download `countries.json` and `states.json` from a release of the database and run `python tools/build_data.py countries.json states.json`. Then check that no region id disappeared, because a ticked region with an unknown id is dropped.
