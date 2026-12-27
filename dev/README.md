# Emulator test scripts

PowerShell scripts that play the real app in the PICO Emulator with simulated look-and-pinch and controller input, and compare what the game says with what should have happened.

- `play-game.ps1`: a full game, from an empty island to the win
- `test-judge-path.ps1`: every special moment, in the order of the testing instructions
- `test-*.ps1`: one part each, such as the roof, the storm flick, the tree, the tutorial or a pause
- `compare-starts.ps1`, `test-starts.ps1`: start the app many times
- `emu.ps1`, `city-lib.ps1`: shared helpers

They are kept as they are used on the development PC: paths start with `C:\SpaceProgram`, the emulator is `emulator-5554`, and `C:\SpaceProgram\env.ps1` (not included) sets `ANDROID_HOME`, `JAVA_HOME`, `PICO_HOME` and the `PATH`. The screen positions assume the emulator camera described in `docs/NOTES.md`.
