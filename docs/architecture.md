# Architecture

Roam is one Kotlin module with Jetpack Compose. It has no database, no dependency injection and no network code. All travel data fits in memory, so the whole state is a single immutable `Travels` value.

```mermaid
%%{init: {"theme":"base","themeVariables":{"primaryColor":"#F8FAFB","primaryTextColor":"#232659","primaryBorderColor":"#8D84B8","lineColor":"#B3233E","clusterBkg":"#EFE8F9","clusterBorder":"#8D84B8","edgeLabelBackground":"#F8FAFB","titleColor":"#5B1429"}}}%%
flowchart LR
  subgraph app [In the app]
    UI["Screens<br/>ui/"] -- "update { it.copy(...) }" --> Store["Store<br/>data/Store.kt"]
    Store -- "StateFlow of Travels" --> UI
  end
  Store -- "atomic write" --> File[("travels.json")]
  Store -- "1.5 s after a change" --> Copy["Backup file you picked"]
  Store -- "onChange" --> Widget["CountdownWidget"]
  Zip["AdventureLog zip"] --> Read["readAdventureLogBackup<br/>data/Backup.kt"] --> UI
```

## Code map

Everything is under `app/src/main/kotlin/com/byravim/roam/`.

| File | Job |
|---|---|
| `data/Model.kt` | `Travels`, `Visit`, `Plan`, `LooseDate`, and all counting: next plan, continents, years, search |
| `data/Backup.kt` | Reading and writing the file format, and the AdventureLog import |
| `data/Store.kt` | The only place that touches storage. Saves, backs up, restores |
| `ui/Root.kt` | Navigation between tabs, country pages, sheets and backup |
| `ui/*Screen.kt`, `ui/Sheets.kt` | One file per screen, and the visit and plan sheets |
| `ui/Globe.kt` | Camera maths and the fragment shader |
| `ui/GlobeView.kt` | The OpenGL surface, on its own thread, and the map texture |
| `ui/Patterns.kt`, `ui/Stamps.kt`, `ui/Theme.kt` | The passport look, see [Design](design.md) |
| `widget/` | The countdown widget, drawn as one bitmap |

## Choices worth knowing

**One JSON file.** A few hundred visits are a few kilobytes. A database would add migrations and a second format for backups. Here the file on disk and the backup are the same thing.

**Nothing is lost quietly.** Saves are atomic. A file that can't be read is renamed to `travels-unreadable-<time>.json` and the app says so. A failed backup shows its error until one succeeds, and an interrupted one is retried at the next start.

**Backup through the file picker.** Android hands Roam lasting access to the single file you choose. The Google Drive app uploads it, so Roam needs neither a Google sign-in nor internet permission.

**The widget is a picture.** Android widgets support few view types and no custom fonts. Roam draws a bitmap at the widget's real size. It redraws when a trip changes, when it is resized, and shortly after midnight with an inexact alarm that needs no permission.

**The globe is one shader.** A 4096 by 2048 map holds a country number per pixel. Roam turns it into a texture with one channel each for land, visited and planned, and the shader does the ball, the engraving and the hatching. Zoom stops at 8 times, where the map's pixels would start to show. If OpenGL is missing, the app says so and Flags still lists everything.
