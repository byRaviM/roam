# Handoff

Last updated: 31 December 2026. Version 1.0.0.

## State

Everything planned for the first version is built: globe, flags, regions, dated visits, wishlist, stats, countdown widget, backup, and the AdventureLog import. All 27 automated tests pass, and the release `v1.0.0` is out with a signed APK. The repository is public.

## Not tested yet

Nothing has run on a real phone. Try these there first:

- The globe: turning, pinching, tapping a country, and how smooth it is. The shader has only run in a desktop browser.
- Picking a Google Drive file for the backup, making a change, and seeing the file's time change in Drive.
- Importing a real AdventureLog zip. The tests use a small one made by hand.
- The widget on the phone's own home screen, at several sizes and across midnight.

## Decisions

| Decision | Why |
|---|---|
| A new app instead of a smaller AdventureLog client | That client needs a server and has no local storage. Only a few of its features were wanted |
| Passport with ink stamps | The owner picked it from four mockups |
| No internet permission | Backup to Drive works through Android's file picker, without a Google sign-in |
| Regions are kept | The owner wanted them, and they carry over from AdventureLog |
| Open source under MIT | The same licence as the code it reuses. The country list stays ODbL |
| Key features are written as text in the README, not only drawn | Search engines and AI agents can't read the pictures |
| "Roam" is a working name | Changing the name shown is easy at any time. The ID `com.byravim.roam` has to stay once the app holds real data |

## Next steps

1. The owner installs the app, imports the regions from AdventureLog and picks a backup file.
2. Fix what turns up on the phone.
