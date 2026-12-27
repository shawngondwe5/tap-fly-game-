# Windspire

Windspire is a native Android portrait tap-to-fly airplane game built with Kotlin and Jetpack Compose Canvas.

## Gameplay

- Hold anywhere on the playfield to climb.
- Release to descend under gravity.
- Thread the airplane through the openings between floating cliff gates.
- Every gate cleared adds to the run score.
- Hitting a cliff, the ceiling, or the ground ends the flight.
- Speed increases and openings become narrower as the run progresses.
- Best gate count is saved locally on the device.

The main objective is survival and obstacle avoidance. There is no coin-collection route or collectible grind.

## Controls

- Touch and hold: climb
- Release: descend
- Pause button or Android Back: pause
- Restart or return to the main menu from the pause/game-over screen

## Implementation

The game loop, physics, obstacle generation, collision detection, airplane drawing, world scenery, menus, and local best-score storage use native Android and Jetpack Compose APIs. No third-party game engine, analytics, advertising, or other SDK is included.

## Build

Open the project in Android Studio and run the `app` configuration. The Gradle wrapper is included.

The game is locked to portrait orientation. Its playfield scales to the device dimensions.

## Visual direction

The game uses an original fantasy-sky direction with layered mountains, drifting clouds, floating islands, cliff gates, and a hand-drawn airplane. Any external visual references are inspiration only; their artwork, logos, and characters are not copied.
