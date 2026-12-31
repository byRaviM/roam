# Design

Roam looks like a passport. The pages are pale security paper, what you have done is ink, and what you still plan is a dashed outline. The burgundy cover shows at the bottom of every screen, where it holds the navigation in foil.

<img src="pictures/inks-wide.webp" width="100%" alt="The palette: ink #232659, stamp blue #1F55A5, violet #6A3DA3, green #1B6C4E, slate #3D4463, red #B3233E, cover #5B1429, foil #ECCA86, paper #F8FAFB, and the print colours mint, sky and lilac. The typefaces: Marcellus, Sofia Sans, Sofia Sans Extra Condensed and Share Tech Mono.">

## Rules

- **Solid is done, dashed is still to come.** This holds for stamps, rings on the globe, empty flags and the countdown.
- **A country keeps its stamp.** Shape, ink and tilt follow from its two-letter code (`StampLook.of`), so Japan always looks like Japan.
- **Red means planned**, on the globe and its rings. It never means an error.
- **The pattern sits behind, text sits on paper.** Keep security print under 60 percent strength wherever there is text.
- **Stamps speak in capitals. Nothing else does.**
- There is one light look. A passport has no dark mode.

## Where it lives

| What | File |
|---|---|
| Colours and type styles | `ui/Theme.kt` |
| Security print, computed from sine waves | `ui/Patterns.kt` |
| Stamps | `ui/Stamps.kt` |
| Globe engraving | `GlobeFragment` in `ui/Globe.kt` |
| Widget | `widget/WidgetPicture.kt` |
| README pictures | `tools/readme/`, which ports the same drawing code to the browser |

When a colour or stamp changes in the app, change it in `tools/readme/kit.js` too and [redraw the pictures](building.md#pictures-for-the-readme).
