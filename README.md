# Tiny City

A tiny living island floats in your room, and you look after it with your hands. Lift a roof to see who is home. Shake a tree to feed the hungry. And when a storm rolls in, grab the cloud and throw it away.

Made for the PICO Space Program hackathon with the native PICO Spatial SDK, in Kotlin, without a game engine.

![The island at night after a win, with confetti and lit windows](docs/night.png)

## Play
Look at something, pinch and keep pinching to hold it, move your hand, then let go. A controller works too. A pink arrow shows the first steps. Reach 50 happiness and hold it for 20 seconds to win.

## Build
Needs the PICO Spatial SDK 6.3.4 tools, JDK 21 and the Android SDK (API 35).

```
./gradlew testDebugUnitTest assembleDebug
```

The app is in `app/build/outputs/apk/debug`. It has only been tested in the PICO Emulator so far.

## How it is organised
- `app/src/main/java/com/example/tinycity/domain`: the rules of the city in plain Kotlin, with unit tests
- `app/src/main/java/com/example/tinycity/content`: what you see, hear and touch
- `tools`: the script that generates the sounds
- `dev`: scripts that play and test the app in the emulator
- `docs/NOTES.md`: how it was built with an AI agent, round by round

Built with the help of Claude Code.
