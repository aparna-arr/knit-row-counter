# Third-party assets

## App launcher icon (yarn ball)

`androidApp/src/main/res/mipmap-*/ic_launcher_foreground.png` is derived from the "yarn" emoji
(U+1F9F6) in Google's **Noto Emoji** project, cropped/recolored-as-is and rasterized at Android's
standard launcher-icon densities.

- Source: https://github.com/googlefonts/noto-emoji (`svg/emoji_u1f9f6.svg`)
- License: Apache License, Version 2.0 — full text at
  https://github.com/googlefonts/noto-emoji/blob/main/svg/LICENSE
- Copyright 2013 Google, Inc. All Rights Reserved.

No other bundled assets currently require attribution. UI iconography elsewhere in the app uses
Compose Multiplatform's Material Icons Extended (`org.jetbrains.compose.material:material-icons-
extended`), Apache 2.0, part of the JetBrains Compose Multiplatform distribution already used by
this project — no separate attribution needed beyond the standard dependency license.
