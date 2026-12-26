# Cannon Ball 3D · Tower Tumble

An Android game for Android 10 and newer. It plays offline; a connection is used only for ads and the Play review prompt. Open this directory in Android Studio and run the app module, or install the debug APK on a device.

## Home screen

Play opens the highest unlocked level. Levels lets you replay any unlocked tower without losing your progress. Settings saves sound and vibration preferences. Use Home on the pause or ordinary victory screen to return to the menu. Leaving an unfinished tower resets its layout when you play it again.

## Play

Tap a block to fire. Hold and drag to aim, then release. Drag back over the cannon before releasing to cancel. The number beside the cannonball shows shots remaining. Each level starts with 9–13 shots, including boosters.

Try hitting the lowest support under a tall stack. Clear every block from the narrow platform, including the bottom row. Shattered and detonated blocks count immediately. The meter counts cleared pieces. After the last shot, Try again and Home appear if blocks remain once the tower settles. A miss on a stationary tower allows an immediate retry.

Tap Bomb for a larger blast, or Triple for three shots across a row. Tap the same booster again to deselect it. Each booster recharges independently. Use one in game 1 and it returns in game 4, even after three losses on the same level. Each win or game ending with no shots left counts once. Restarting an unfinished game does not advance the countdown. The label under each spent booster shows when it returns. The pause menu includes restart and sound controls.

## Special blocks

A brief card appears the first time you encounter a new block or a rotating platform. Tap Got it to play. The question mark beside the progress bar opens the guide from level 5 onward.

| Level | Block | Effect |
| --- | --- | --- |
| 5 | Glass | A hit shatters touching panes. |
| 10 | Steel | Dent the plate, then hit again. A bomb bypasses the armor. |
| 15 | Blast | Detonates nearby blast blocks and shatters glass. |
| 20 | Ice | Low friction lets it slide under a light push. |
| 25 | Spring | A direct hit launches the stack above it. |
| 30 | Gold | A direct hit refunds one shot. |

## Towers and rotation

The campaign has 1000 levels, opened in stages: clearing level 100 opens the next 500 and clearing 600 opens the rest. LevelPlan shuffles ordinary towers and rotating challenges using a repeatable seed. Every fifth level has a star. Each tenth level has a hand-built animal silhouette and its own shot budget, colours and special materials. In order, the animals are giraffe, cat, penguin, rabbit, frog, panda, owl, elephant, tiger and crowned lion. Their identities are hidden in the level picker. The ten animals repeat every hundred levels. The first completed run through level 1000 leaves every level unlocked. After the last lion falls, the Go outside button exits the game. Reopening the app still allows replays.

Levels 5, 15, 25 and every tenth level after that turn through 360 degrees. One full turn takes ten seconds. Wait for a clear angle on the front or back, then hold to freeze the platform and release to fire. Turning resumes on release. Shots follow the chosen point on the rotating deck while blocks can still tumble out of the way.

The lagoon uses one static background image with ripples and island reflections. Water entry, spray and expanding rings are drawn during gameplay.

The game remembers the next unlocked level and sound preference. A fresh launch opens the home screen.

## Development

Use the included Gradle wrapper, Android Studio's bundled JDK and Android SDK 37.0.

```sh
./gradlew assembleDebug testDebugUnitTest
```

The APK is in app/build/outputs/apk/debug/. Tower.java handles JBullet rigid bodies and ray picking. GameRenderer.java and GameMesh.java render every level in OpenGL ES 3.0. The shaders in app/src/main/assets/game handle shadows, surface highlights, special block faces and animated lagoon reflections. Scene.java handles camera projection, splashes and the Canvas fallback. All levels request OpenGL ES. Only the separate battery benchmark switches renderers. GameView.java handles touch input, the animated shot, effects and progression. ShotPath.java projects one ballistic arc for aiming, flight and misses. A ray hit at the tap point applies an impulse. Blocks then move under rigid-body physics.

The lagoon is generated artwork. Text is set in [Fredoka](https://github.com/hafontia/Fredoka-One) (SIL Open Font License 1.1). The launcher icon is vector art, the audio is synthesized PCM, and the game draws the remaining objects and interface at runtime.

## Ads and Google Play

- **Banner:** on the menus, the pause card and the win card. Never during play.
- **Between levels:** from level 3, a full-screen ad after every second win, at least a minute after the last one.
- **Rewarded:** out of shots, the player can watch an ad for more or to skip the level. A spent booster can be recharged the same way. The win card offers a bomb, a triple shot and extra shots for the next level, one ad each. These offers show only while an ad is ready.
- **App open:** on returning to the game after at least 30 seconds away. Off in a release until its ad unit id is set.

Firebase Remote Config can change these without an update. Values that are missing or invalid fall back to the default.

| Parameter | Type | Default | Meaning |
|---|---|---|---|
| `banner_menu_enabled` | Boolean | true | Show the banner on menus and cards |
| `interstitial_enabled` | Boolean | true | Show the ad between levels |
| `interstitial_first_level` | Number | 3 | First level whose win can show one |
| `interstitial_every_n_levels` | Number | 2 | Wins between interstitials, at least 1 |
| `interstitial_min_gap_sec` | Number | 60 | Seconds since the last full-screen ad, at least 30 |
| `rewarded_enabled` | Boolean | true | Offer rewarded ads |
| `rewarded_extra_balls` | Number | 3 | Shots a rewarded ad gives, 1 to 10 |
| `app_open_enabled` | Boolean | true | Show the ad on return |
| `app_open_away_sec` | Number | 30 | Time away before the app-open ad, at least 10 |

Firebase needs `app/google-services.json`, which stays out of git. Without it the game builds and runs with Firebase off.

Nothing loads until Google's consent form allows it. Google Play's review prompt is requested once, after a win at level 10 or later. Setup for real ad ids, signing and upload is in [store/LISTING.md](store/LISTING.md).

## Level 7 battery comparison

Build the standalone Tower Battery Test with `./gradlew assembleBenchmark`. It uses a separate application ID and saves no progress in the game. Install the benchmark APK on an unplugged phone with wireless debugging. Launch it with the phone unlocked. For example, when the device reports a 4700 mAh battery, run

```sh
adb install -r app/build/outputs/apk/benchmark/app-benchmark.apk
adb shell am start -S -n com.vishwajit.cannontumble.benchmark/com.vishwajit.cannonballtowertumble.BatteryTrial --ei capacity 4700
```

Each renderer gets one warm-up shot, then ten 30-second rounds of six shots each. The test sets its own window brightness to 40%, keeps the display on, disables game sound and vibration, and ends if the activity pauses. Leave the phone alone for both runs. No network connection is needed for the test itself. After the results appear, retrieve the data before running another test.

```sh
adb exec-out run-as com.vishwajit.cannontumble.benchmark cat files/trial.csv > trial.csv
python3 benchmark/analyze.py trial.csv --capacity 4700
```

The on-screen estimate averages the one-second discharge current readings. The script weights readings by elapsed time. Both include the screen and background activity. Draw counts are app render calls averaged over the whole run, including idle time. A short sequential run can be sensitive to thermal state, sensor sampling, and background tasks.
