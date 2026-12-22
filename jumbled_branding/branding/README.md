# Jumbled production branding assets

These assets were extracted from the supplied Jumbled brand identity sheets.
The original source sheets are not modified.

## Included assets

- `jumbled-wordmark-light.png` — complete primary wordmark and tagline, transparent background; use on light surfaces.
- `jumbled-wordmark-dark.png` — complete dark-mode wordmark and tagline; its deep-slate background is intentionally preserved.
- `jumbled-mark.png` — standalone J mark extracted from the approved primary wordmark.
- `jumbled-app-icon-light.png` — light rounded-square application icon.
- `jumbled-app-icon-dark.png` — dark rounded-square application icon.
- `jumbled-app-icon-256.png` — 256px light application icon for JavaFX stage/window use.
- `jumbled-app-icon.ico` — multi-resolution Windows icon.

## Brand colours

- Cobalt Blue: `#1E40AF`
- Electric Blue: `#3B82F6`
- Soft Periwinkle: `#818CF8`
- Amber Spark: `#F59E0B`
- Deep Slate: `#0F172A`

Gradient: Cobalt Blue → Electric Blue → Soft Periwinkle.

## Typography

The brand board specifies:
- Plus Jakarta Sans Bold / ExtraBold for headings.
- Inter Regular / Medium (and optionally SemiBold) for general UI.

The font binaries are not included in this package. Download the families from their official Google Fonts pages:

- Plus Jakarta Sans: https://fonts.google.com/specimen/Plus+Jakarta+Sans
- Inter: https://fonts.google.com/specimen/Inter

Download the family ZIPs, extract the required static TTF weights, and bundle them locally in the JavaFX resources. Include each font family's SIL Open Font License (OFL 1.1) file alongside the font files.

Do not depend on fonts being installed on the Windows machine. Verify that JavaFX can load each font before applying it in CSS.

## Integration notes

Suggested resource location:

`src/main/resources/com/example/jumbleddesktop/branding/`

Keep the original `jumbled_branding` source folder unchanged. Copy only the required production assets into the application's resources.

The dark wordmark is a rectangular image with a deep-slate background; use it only on a matching dark surface. The light wordmark has transparency and is intended for light surfaces.
