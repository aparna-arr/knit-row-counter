# Third-party assets

## App branding (scarf motif)

Both the app launcher icon and the in-app "no projects yet" empty-state illustration use a scarf
silhouette — an actual knitted item, deliberately not a yarn ball (which reads too close to
Ravelry's own logo, a pink/red yarn-ball circle, for an app that integrates with Ravelry's API).

- **Source**: Twemoji's "scarf" emoji (🧣, U+1F9E3) —
  https://github.com/twitter/twemoji (`assets/svg/1f9e3.svg`)
- **License**: graphics are CC BY 4.0 — full text at
  https://github.com/twitter/twemoji/blob/master/LICENSE-GRAPHICS. Twemoji's own guidance accepts
  a README/About/footer mention as sufficient attribution (this file serves that purpose).
- **Modification**: recolored from the original red/maroon (`#A0041E`/`#DD2E44`) to blue
  (`#1B4B66`/`#2E86AB`) for the fixed launcher icon; the in-app copy is used as an outline shape
  tinted at runtime to whichever of the app's 5 color themes is active (see below) rather than a
  fixed color. CC BY 4.0 permits modification.

### Launcher icon

`androidApp/src/main/res/drawable/ic_launcher_foreground.xml` — the blue-recolored scarf, on a
cream (`#FFF3E0`) adaptive-icon background (`ic_launcher_background.xml`). A native Android
launcher icon is a fixed asset baked at install time, so it can't follow the in-app theme
selection the way the empty-state illustration does — cream was picked as a neutral background the
icon reads clearly against regardless of which theme is active inside the app.

### Empty-state illustration

`composeApp/src/commonMain/composeResources/drawable/ic_scarf.xml` — the same scarf shape,
committed as an Android-format vector drawable (Compose Multiplatform's cross-platform vector
resource format) with its original two-tone path colors, but rendered via `Icon(..., tint =
MaterialTheme.colorScheme.primary)` in `ui/ProjectListScreen.kt`. `Icon`'s tint overrides every
path to one flat color, so the two source colors don't matter at render time — what matters is
that it automatically matches whichever of the 5 in-app themes (Yarn/Wool/Indigo/Forest/Mono) and
light/dark mode the user has selected. Verified on-device switching themes.

### Earlier attempts, rejected — recorded so a future session doesn't retry them

- **Yarn ball** (🧶, Noto Emoji, Apache 2.0): rejected — reads too close to Ravelry's logo.
- **Thread spool** (🧵, Noto Emoji, Apache 2.0): rejected — reads as sewing, not knitting.
- **Hand-drawn crossed knitting needles**: rejected per explicit instruction to use real,
  permissively-licensed icons rather than custom artwork.
- **Line-icon sets** (Tabler `needle-thread`, Icon Park `woolen-hat`/`sweater`/`glove`, Iconoir
  `scarf`, MingCute `scarf-line`, Phosphor/Boxicons/Lucide `beanie` — all MIT or Apache 2.0,
  verified via each project's own `LICENSE` file): rejected as "too basic" — flat monochrome
  outline style read as generic UI icons rather than app branding.
- **Fluent Emoji 3D style** (Microsoft, MIT — gloves/socks/scarf/thread/yarn-ball, all with real
  gradient shading): rejected as "too bubbly, very AI" — the glossy 3D-rendered look wasn't what
  was wanted either.
- Landed on Twemoji's flat-but-shaded illustration style (a middle ground between the two
  rejected extremes), recolored away from red.

No other bundled assets currently require attribution. UI iconography elsewhere in the app uses
Compose Multiplatform's Material Icons Extended (`org.jetbrains.compose.material:material-icons-
extended`), Apache 2.0, part of the JetBrains Compose Multiplatform distribution already used by
this project — no separate attribution needed beyond the standard dependency license.
