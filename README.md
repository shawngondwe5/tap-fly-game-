# Windspire

Windspire is a native Android 2D airplane adventure built with Kotlin, Jetpack Compose, and a custom Canvas game renderer.

## Game

Hold the screen to climb; release to glide. Fly through floating islands, ancient highlands, enchanted forests, and the Sky Kingdom. Collect stars, avoid obstacles, and beat your best distance.

## Project structure

- `game/engine` — flight simulation, scoring, collisions, world generation
- `game/render` — Canvas rendering for the airplane, world, and obstacles
- `game/ui` — game screen, HUD, menus, pause, and settings
- `game/audio` — engine, ambience, and sound effects
- `game/storage` — local preferences and records
- `ui/theme` — colors, shapes, and typography

## Build

Open the project in Android Studio and run the `app` configuration. The Gradle wrapper is included.

## Controls

- Touch and hold: climb
- Release: descend/glide
- Tap the pause control to pause
- Keyboard (Chromebook): Space, Up, or W to climb; P or Escape to pause

The game is locked to portrait orientation and adapts its virtual playfield to the phone's screen size.

## Visual direction

The art direction is original painterly fantasy adventure: vivid turquoise skies, floating landforms, lush foliage, atmospheric depth, and cinematic waterfalls. The supplied Vindsval Grundbok image is a style reference only; its artwork, logo, and characters must not be copied.

## Fonts and icons

The interface uses Fredoka for display headings, Nunito for supporting text, and AndroidX Compose Material vector icons. Font notices are in `licenses/OFL.txt`; the Material Icons dependency notice is in `licenses/Apache-2.0.txt`.

## Asset rights

Read [ASSET_CREDITS.md](ASSET_CREDITS.md) before distributing the app. Existing raster artwork has incomplete provenance in the repository and is explicitly marked as unverified. Commercial release must wait until those assets are documented as original/licensed or replaced with cleared artwork.

## Development

Work on feature branches and keep `main` stable. Run unit tests and a debug build before merging visual or gameplay changes.
