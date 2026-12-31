# Roam

A small offline Android app for visited countries, regions, plans and a countdown widget. Start with [docs/HANDOFF.md](docs/HANDOFF.md), then [docs/architecture.md](docs/architecture.md).

## Keep the docs current

The owner asked for documentation that stays up to date. A change is finished when its docs are, in the same commit or pull request:

- `docs/HANDOFF.md`: every time. Date, state, what isn't tested, decisions, next steps. Replace what is out of date.
- `README.md` and its pictures: when what the user sees changes. [How to redraw them](docs/building.md#pictures-for-the-readme).
- The feature list and questions in `README.md`: when a feature is added or removed. They are how people and agents find the app, so keep them in plain search words and true.
- `docs/architecture.md`, `docs/data.md`, `docs/design.md`, `docs/building.md`: when what they describe changes.

## Rules

- No internet permission, accounts, ads or tracking.
- Keep the application ID `com.byravim.roam` and the signing key, or the app can't update in place.
- This repository is public. Never commit the key, `signing.properties` or real travel data. Use made-up travels in tests and pictures.
- A change to the file format must still read every older `travels.json`.
- Anything reused needs a licence that allows it, and its text in `app/src/main/assets/licences.txt`.
- Follow [docs/design.md](docs/design.md) for anything visible.
- Run `./gradlew :app:testDebugUnitTest` before pushing, look at `build/pictures`, and say what was not tried on a phone.
