# Tiny City: development notes

How the game was built, round by round, with an AI coding agent (Claude Code). In each round the agent built one small piece, tested it in the PICO Emulator with the scripts in `dev/`, had a second, independent AI agent criticise it, and fixed what held up. Problems that are still open are listed as such.

Files named `r5-...` and so on are test results and pictures kept outside this repository.

## Done
- Milestones 1 and 2. The first block test on 2026-12-26 felt good.
- Round 1 (milestone 3): domain/City.kt rules + CityTest. Critic review applied: fair food sharing, no win without homes, goal held 20 s, noise rule removed, hunger asked for first, random-player test.
  Timings at one action per 5 s: sensible player 135 s, random median 155 s. Placement layout still matters little (only parks). Retune after real play.

- Round 2 (milestone 3): Aim, Glider, Hand replace BlockMover; house, farm and ten citizens on the island. 26 unit tests. Emulator drags: 9 people, 6 roof/building, 5 after the critic's fixes, all as expected (evidence/tinycity/r2-*.txt).
  Critic fixes applied: put-back no longer rehomes, second hand and app pause handled in code (NOT tested on device), taken spots explained.
- Round 3 (milestone 3): tray of five kinds, status panel (content/Hud.kt), win. Island starts empty; the clock starts with the first building. 34 unit tests.
  Full game by script (dev/play-game.ps1): won in 129 s, then again in 131 s after the placement change (25 of 26 drags worked first time; one pinch was not picked up). Earlier runs stopped on script mistakes and on the short-move limit below. Evidence: evidence/tinycity/r3-*.
  Critic's four MUST FIX items done: messages now match the state, empty tray looks empty. The critic did not review the fixes or the placement change.
  Island is now placed from the head: 0.60 m ahead, 0.42 m below the eyes.
- Round 4 (milestone 3): an object floats over each person showing their top need (WishIcons.kt); houses have a raised back so all four people can be pinched; "stayed put, move further" message. Full game by script: see evidence/tinycity/r4-full-game-2.txt. Pinching each marker on a full roof: 8 of 8 right.
  Critic fixes applied: marker is part of the person's grab box, step is part of aiming, hunger advice, recentre moves the island (domain/Placement.kt). Recentre is NOT tested: the emulator has no recentre command.
- Round 5 (milestone 5, early prototype): storm flick. domain/Storm.kt (throw = fastest movement in the last 0.3 s, 0.5 m/s of cloud speed), content/Cloud.kt, City.stormy stops happiness growing and pauses the countdown. First storm 45 s in, then 45 s after each throw. Everyone hops after a throw and after a win. 50 unit tests.
  Emulator: 10 of 10 flicks right and 6 of 6 tray pinches behind the storm (r5-flicks-2.txt); full game won in 140 s with two storms (r5-full-game-2.txt, 27 of 28 worked first time). The cloud was then lowered 2 cm and rechecked with dev/quick-storm.ps1 only.
  Critic fixes applied: cloud no longer covers the tray, no throws from taps, hitches or towards the face, storms stop after the win, lost tracking counts as a release (not testable here).
- Round 6 (milestone 5, early prototype): roof lift. A house with four residents becomes a doll's house (content/HouseView.kt, domain/Roof.kt): lid = roof + front wall, stays open 8 s, pops open for 4 s when the house fills and when everyone cheers. While shut, people are pulled out by their markers. 61 unit tests.
  Emulator: full game won in 146 s, 27 of 27 moves first time (r6-full-game-2.txt); roof checks 10 of 11 (r6-roof-2.txt), the miss was the script aiming at Esme behind Cleo.
  Short-move problem fixed: MIN_MOVE is 2 cm, and people pulled out by marker need a 0.3 s hold instead of a distance, because markers line up with whatever is behind the house.
  Critic fixes applied: raised front wall can be pinched, wider markers, roof stays put while its house is carried, lost tracking counts as letting go of the roof.
- Round 7 (milestone 6, early): first-minute tutorial. domain/Tutorial.kt works out the lesson from the city (house, move in, farm, job, goal line for 10 s, first storm), content/Arrow.kt is the pink arrow, the panel's advice line says the same. Storms start 25 s after the basics, or 90 s after the first building at the latest; the tutorial gives up after 180 s. Happiness starts at 15. Empty houses keep their roofs shut. 70 unit tests.
  Emulator: a script that only follows the arrow learns everything in 55 s and throws the storm (r7-tutorial-3.txt). Full games won in 145 s and 142 s, 26 of 27 moves first time in each; both misses pinched a roof, probably because the win makes roofs pop open while the script is still pinching. After the last full game only the height of the "drop here" arrow and one line of text changed (checked with the tutorial script).
  Critic fixes applied: "pinch and hold" is taught, empty tray text, nobody hidden is pointed at, storms for people who never farm.
- Round 8 (milestone 5): sounds. tools/make_sounds.py generates 12 wavs (no licenses), domain/Cue.kt picks the sound, content/Sounds.kt plays it from its place on the island; rain loops while a storm is overhead. 72 unit tests.
  Emulator: every sound plays about 0.1 s after the action (r8-sounds-4.txt, r8-game-sounds.txt); full game won in 160 s, 26 of 26 moves first time (r8-full-game-2.txt).
  Critic fixes applied: rain really loops (AudioResourceConfig loopEnable; setLoop before play did not work), quieter rain, thud whenever a roof lands, house shapes shared (HouseModel), so placing the first house no longer freezes for 0.4 s (now 40 ms).
- Round 9 (polish): play again. After the win (once the 5 s cheer ends), on a full island, or 4 minutes after the first building, a gold star (domain/Star.kt, content/StarView.kt) grows in to the right of the island, with an arrow and a chime. Lifted 8 cm or more and let go, it starts a new island; otherwise it sinks back. Confetti at the win (content/Confetti.kt). 77 unit tests.
  Emulator: full games won in 146 s and 144 s, 26 of 27 moves first time in each (r9-full-game.txt, r9-full-game-2.txt); second island played on after a real win; three restarts in a row with a full house and storms, no crash (r9-star-3.txt, dev/test-star.ps1, 113 s).
  Critic fixes applied: losing hand tracking while holding the star no longer wipes the city (NOT tested on device), later and clearer star, restart without winning, better full-island text, landed confetti lies still, cloud shrinks away too. The critic did not review these fixes. The 4-minute star is untested.
- Round 10 (milestone 3): five couples in matching shirts. Dropping one person brings the partner along: to a home when they have none or shared the old one, to work only when they have no job (City.companion). The partner hops while the player aims. Roofs no longer pop open when everyone cheers, only when a house fills. 81 unit tests.
  Emulator: full game won in 101 s and, after the critic's fixes, 97 s, 18 moves instead of 27, all first time in both (r10-full-game.txt, r10-full-game-2.txt). Before the fixes: roof checks 10 of 11 (Esme behind Cleo again), tutorial all OK, three restarts OK.
  Critic fixes applied: a quick player could win without a storm, so storms start at most 70 s after the first building; the couple rule is explained; workers change jobs alone; a partner at work stays there when the couple moves house. The critic did not review these fixes.
  Unit test for random players is now relative: median at least 1.1 x a sensible player's 110 s (was a fixed 150 s; the ratio was 1.15 before and is 1.14 now).
- Round 11 (milestone 5): tree shake and a hunger event, the second event. domain/Tree.kt counts turns of the hand (3 cm swings), content/TreeView.kt is the tree on the left edge (TreeView.AT) and the flying fruit. City.startFamine: once per game, 5 s into the goal countdown and after 8 s of clear sky, all food is gone; happiness and countdown wait until everyone has eaten (40 s at most; two farmers alone need 25 s). Three new sounds. 90 unit tests.
  Emulator: full games won in 104 s and, after the critic's fixes, 103 s, 19 of 19 moves first time in both, with storm and hunger (r11-full-game*.txt); new sounds play (r11-sounds.txt); plain pulls and an unneeded shake behave (r11-tree.txt, dev/test-tree.ps1); small shakes count (r11-tree-4.txt). Tutorial all OK before the fixes.
  Critic fixes applied: small shakes around the pinch count, 8 s between storm and hunger both ways, empty-tree message, slower regrowth (15 s), "Countdown paused" in the title. The critic did not review these fixes.
## Facts learned
- Test helpers: dev/emu.ps1 (Restart-City, Invoke-CityDrag, Save-CityShot). Tap the start point before an eye_hand drag, or it grabs the previous target.
- The screenshot tool silently refuses to overwrite a file. Log.d is hidden in this emulator; use Log.i.
- GazePinch dragAmount is enlarged by an amount that varies with distance. Use inputDevicePose movement x depth / ARM_M (0.49).
- The emulator camera keeps its position between launches; do not assume the default view.
- play-game.ps1 assumes the emulator camera looks 38.7 degrees down and faces the island. The camera distance can change between launches.
- In PowerShell, type number parameters ([int], [double]) or -2 arrives as text.
- Test storms: setprop log.tag.TinyCityStorms DEBUG before launch makes them come every 3 s.
- Raise the storm point in dev scripts if Storm.HOME changes (now y 0.29). dev/city-lib.ps1 is cut from play-game.ps1; dev/test-roof.ps1 checks roofs.
- Emulator drags can hold at most 2000 ms at the end; for a picture mid-drag use slow steps (see dev/test-tutorial.ps1).
- Audio files shorter than about 0.8 s never progress in the emulator's player: pad them with silence. stop() before play() doubles the start delay. dev/play-game-sounds.ps1 = full game plus sound log.
- The SDK closes a shared mesh or material together with its last user, and using it again crashes. Call toGlobal() on anything shared, close() it at the end (see HouseModel).
- setprop log.tag.TinyCityStar DEBUG before launch shows the star after the first building. dev/play-twice.ps1 = win, star, second island.
- OPEN PROBLEM: the game sometimes fails to start in the emulator. Seen 3 times (round 11 twice, round 12 once with the release build) in very roughly 250 starts. In the two failures with a full log (crash and stuck) it happens inside PICO's launch(), while the spatial_client library loads, before any scene code; "SpatialClient: Create" never appears. The hang from round 11 fits this but its log is incomplete. Startup files are the same as in PICO's starter app. dev/compare-starts.ps1: 0 of 60 failures for both apps, so whose fault it is stays unproven. (An earlier 45-each comparison used a check that could miss stuck starts; ignore it.) Needs many starts on a real headset. Testing instructions should say: if nothing appears after 10 seconds, close the app and open it again. Logs: r11-start-crash.txt, r11-start-hang.txt, start-fail-001122.txt.
- setprop log.tag.TinyCityHunger DEBUG before launch starts the hunger event after the first person moves in.
## Later
- Island does not turn to face the user if they start facing sideways.
- Balance: easy, three houses, a farm and a shop win with 12 drags; park and power are not needed. Median random play takes 145 s, sensible play 100 s.
- Critic's list: cell jitter on release (hysteresis), direct pinch should hold at the fingers and ignore Poke, people are small gaze targets, roof places shuffle when someone leaves, show that a worker also has a home, move the pinch scale into domain/ with a test, say that raising the hand means further away.
- Way to remove a building, or cap the count (an island full of parks is a dead end).
- Milestones 4 to 7 as in the plan.
- Storm: tune the 0.5 m/s with a real hand; two hands on the cloud share one position and would make it jump; direct touch needs a faster hand than look-and-pinch.
- Filling and emptying a house, and hidden grab boxes, have no unit test (the choices live in IslandScene/HouseView). Residents inside an open house: the back two are behind the front two; their markers still work.
- Pushing an open roof back down says "Lift the roof higher". A house that has just filled still pops open for 4 s.
- Tutorial: also pulse the target; the roof lift and the needs icons are only explained in words. tipFor and hiding the arrow while a roof is held have no unit test.
- Sounds: check pause and resume (muting), and volume on a real headset. Two quick pinches of the same kind are only tested through roofs landing together.

- Star: the panel mentions it about 5 s before it appears; two hands on it share one position; startOver has no unit test; setGrabBoxes may leak one small shape per change.
- Confetti: 48 pieces, measure the cost on a headset.

- Two hands on the tree share one position and could fake swings (same cause as cloud and star): accept only the hand that grabbed.
- No test covers a restart with fruit in the air.

## Round 12: the version judges would install (2026-12-27)
- Release build works after a fresh install: full game won in 103 s, and on the final release file 105 s, 19 of 19 moves first time both times (r12-release-game.txt, r12-release-game-2.txt). 91 unit tests pass.
- New icon in two layers (dev/make-icon.ps1, art/icon), passed PICO's checks; not yet seen in the launcher. Name shown is "Tiny City". Template sample model, preview screen and unused text removed. Test switches work only in debug builds.
- Pause: nothing moves and no clock runs while away; a long gap counts as at most 0.5 s. Checked with another app on top for 13 s (dev/test-pause.ps1, r12-back.png). The Home key does not pause it in the emulator.
- On return, the island comes along if the head is more than 0.7 m from where it was placed. Only the rule is unit tested; the move itself is not tested. Finger pokes no longer pick things up; not testable in the emulator.

## Round 13: day and night (2026-12-27)
- A sun, then a moon with stars, cross behind the island: 45 s of day, 25 s of night, starting in the morning with the first building. The island gets dark (sun lamp down, room light on each shape down to 0.4). Looks only, no rule changes. domain/Daylight.kt, content/SkyView.kt.
- Windows of full houses are dark at night, and amber once someone runs the power station; the text says so when someone is hired there.
- Critic's findings fixed: a new island started at night stayed dark; shadows flipped sides at sunset; "The sun is back" shown at night; wasted dimming work.
- Dimming is spread over frames: at worst 8 ms in one frame in the emulator (it was 36 ms). Measure on a headset; the log line "slowest dim" shows it.
- Checked in the emulator: dusk, night, lit windows, morning (dev/test-night.ps1, r13d-sheet.png), night restart (dev/test-night-star.ps1, r13e-sheet.png), full game 101 s, 19 of 19 moves first time (r13-game.txt); three restarts and the tutorial before the critic's fixes. 95 unit tests pass.
- Known: from the emulator's viewpoint the sun and moon leave the top of the picture mid-way, so aim the camera a little higher for the video.

## Round 14: buildings you can recognise, far fewer shapes to draw (2026-12-27)
- Farm (barn, silo, hay), shop (striped awning, bag sign), park (trees, pond, bench), power station (bolt, chimney, bulb) and a house in the colours of the finished one. All built in code, easy to replace with models: content/ToyShapes.kt says how things look, ToyShape.kt joins solids into one mesh, Toys.kt holds the shared meshes and the one palette picture.
- People, tree, island, wish icons, night stars, gold star, cloud and rain are merged the same way. People under a shut roof are not drawn.
- domain/Solid.kt: what can be pinched follows the visible shape (park low in front, roof pieces included), and pointing uses the same boxes.
- Shapes drawn at once in the emulator, without text panels: 32 at the start, up to 47 in a full game, 84 for the 4.5 s of confetti. PICO advises about 30 draw calls in a Stage. Shapes are not the same as draw calls; the true number needs a headset. Debug builds log "most shapes".
- Critic's findings fixed: roof pieces could not be pinched, park blocked the house behind it, floor in the same plane as the walls, unmerged stars and cloud, missing tests, dead code. NOT done: its idea to hide the room of a shut house (the room also holds the visible side and back walls). The critic did not review the fixes.
- Emulator, final build: full game 19 of 19 moves first time (r14c-play-game.txt), night (r14c-night-sheet.png), three restarts, new pinch checks 3 of 3 (dev/test-shapes.ps1). 101 unit tests. Partner hop passed one small change earlier (only the height of the park's tree box changed after it), the tree test before the critic's fixes; tutorial and pause tests not rerun.
- (Solved in round 15) roof checks 10 of 11. With the roof off, the controller aimed at Esme (back row) still picks Cleo in front, also when aimed at the icon over Esme's head. Pulling Esme out by the marker with the roof shut works. Maybe the controller's line starts lower than the eye; not checked.

## Round 15: faces in an open house, lighter confetti, submission drafts (2026-12-27)
- Back row with the roof off: the front person's pinch box includes the icon over the head, which covered the face behind. Icons now hide while the roof is off, and the back two stand on a 1 cm step (HouseView.STEP; do not raise it, heads clear the shut roof by about 0.3 mm). dev/test-back-row.ps1: 6 of 6, both inputs. Roof checks now 11 of 11.
- Confetti: 16 pieces of three bits instead of 48, comes down flat. Most shapes at once 52 (was 84).
- dev/test-judge-path.ps1 follows TESTING.md step by step. Release build (test key), app uninstalled first: every moment seen in 195 s, 16 moves, 0 failed (r15-judge.txt, r15-judge-sheet.png). Useful as a shot list for the video.
- Critic's findings fixed: no 3-minute route, wrong timings, overstated lines, sinking confetti, missing icon on someone taken from an open house (this last one not tested by itself). The critic did not review the fixes.
- Emulator: full game 19 of 19 (r15-play-game.txt), pause and tree OK, flicks 16 of 16 (r15-flicks.txt). The first three and the roof test ran before the confetti and icon fixes. 101 unit tests.
- OPEN: one storm throw of 18 this round did not count (r15-tutorial-2.txt), cause unknown; the same test passed on the next run.
- dev/apk/TinyCity-release-testkey.apk is this round's code except one debug-only log label. Test key only, not for submitting.

## Round 16: a throw that did not count (2026-12-27)
- Seen once in 18 throws. The game measured the cloud only once per frame, so when a frame was slow, the whole swipe arrived after the last measurement and counted as no movement.
- Reproduced by making frames 120 ms longer while the cloud is held (dev/test-throws.ps1 -Slow; debug builds only): 7 of 7 throws failed. That this also caused the one failure seen earlier is likely, not proven.
- Fixed: the place where the cloud is let go is measured too, with the real time. With slow frames, 4 of 4 throws then counted and 1 of 1 slow move still did not. At normal speed: flicks 16 of 16, full game 19 of 19. 105 unit tests pass.
- Known: a move just under the throwing speed could count as a throw when frames are slow. Not reviewed by the critic.
