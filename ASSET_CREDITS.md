# Asset provenance and usage register

This file is a release gate: every shipped visual asset must have a documented source and a licence that permits commercial use, modification, and redistribution inside Windspire.

## Current bundled raster assets

| File | Current use | Provenance | Release status |
|---|---|---|---|
| `app/src/main/res/drawable/img_world_paradise.jpg` | Floating Paradise background | Not recorded in repository | **Unverified — do not ship commercially until cleared or replaced** |
| `app/src/main/res/drawable/img_world_highlands.jpg` | Ancient Highlands background | Not recorded in repository | **Unverified — do not ship commercially until cleared or replaced** |
| `app/src/main/res/drawable/img_world_forest.jpg` | Enchanted Forest background | Not recorded in repository | **Unverified — do not ship commercially until cleared or replaced** |
| `app/src/main/res/drawable/img_world_sky_kingdom.jpg` | Sky Kingdom background | Not recorded in repository | **Unverified — do not ship commercially until cleared or replaced** |
| `public/assets/aistudio/*.png` | AI Studio-exported project assets; usage must be checked | Not recorded per-file | **Unverified — do not ship commercially until cleared or removed** |

The repository does not contain source URLs, creator declarations, generation records, or licence files for these raster assets. Their filenames and presence in the project are not proof of ownership or permission. Do not assume that an image is commercially reusable merely because it was produced or stored by an AI design tool.

## Original vector artwork

- `app/src/main/res/drawable/ic_launcher_foreground.xml` — original Windspire airplane launcher icon drawn as Android VectorDrawable paths; no external image asset is used.

## Approved typography

- **Fredoka** — The Fredoka Project Authors; SIL Open Font License 1.1. Local file: `app/src/main/res/font/fredoka.ttf`. Licence: [OFL](../licenses/OFL.txt).
- **Nunito** — The Nunito Project Authors; SIL Open Font License 1.1. Local file: `app/src/main/res/font/nunito.ttf`. Licence: [OFL](../licenses/OFL.txt).

Upstream licence texts:
- https://raw.githubusercontent.com/google/fonts/main/ofl/fredoka/OFL.txt
- https://raw.githubusercontent.com/google/fonts/main/ofl/nunito/OFL.txt

## Icons

The UI uses AndroidX Compose Material Icons vector assets through the Material Icons dependencies. The icon library is distributed under the Apache License 2.0; see `licenses/Apache-2.0.txt`. No downloaded icon packs or unlicensed icon images should be introduced.

## Required process for every new image

1. Prefer original artwork commissioned for Windspire or artwork generated specifically for this project with documented tool/provider terms.
2. If using a third-party asset, record its exact source URL, creator, licence name/version, date accessed, and any attribution requirements.
3. Confirm that the licence permits commercial use, modification, and redistribution in an Android application.
4. Store the licence/attribution file in this repository.
5. Never use the Vindsval book illustration, its characters, logo, or extracted artwork. The book image is a style reference only.

## Release checklist

- [ ] Resolve provenance for all six existing AI Studio PNGs and four Android world-background JPEGs listed above.
- [ ] Replace any asset whose commercial rights cannot be demonstrated with original Windspire artwork.
- [ ] Keep the asset register current whenever artwork changes.
