# Google Play release – Cannon Ball Tower Tumble

Package: `com.vishwajit.cannontumble` (permanent after the first upload)

## 1. AdMob

1. In AdMob, add an Android app with the package above. Create four units: **Banner**, **Interstitial**, **Rewarded** and **App open**.
2. Put the ids in `~/.gradle/gradle.properties`, never in this repo. The unprefixed `ADMOB_*` keys belong to Ludo.
   ```
   CANNON_ADMOB_APP_ID=ca-app-pub-XXXXXXXXXXXXXXXX~XXXXXXXXXX
   CANNON_ADMOB_BANNER_ID=ca-app-pub-XXXXXXXXXXXXXXXX/XXXXXXXXXX
   CANNON_ADMOB_INTERSTITIAL_ID=ca-app-pub-XXXXXXXXXXXXXXXX/XXXXXXXXXX
   CANNON_ADMOB_REWARDED_ID=ca-app-pub-XXXXXXXXXXXXXXXX/XXXXXXXXXX
   CANNON_ADMOB_APP_OPEN_ID=ca-app-pub-XXXXXXXXXXXXXXXX/XXXXXXXXXX
   ```
   Without them a release uses Google's test ads and the build prints a warning. Debug builds always use test ads.
3. Under **Privacy & messaging**, publish a GDPR message for this app. Until one is published AdMob reports a misconfiguration and the release shows no ads to anyone.
4. Set the developer website in the Play listing to `https://vihagames.github.io`, which serves `app-ads.txt`.

## 2. Signing

Run `tools/signed_bundle.sh`. The first run creates the upload key in `~/.cannonball-signing`; back up that whole folder. Every run builds the signed bundle.

## 3. Build and upload

Raise `versionCode` in `app/build.gradle.kts` for every upload after the first, then run `tools/signed_bundle.sh`. Upload `app/build/outputs/bundle/release/app-release.aab`, starting with internal testing.

## 4. Play Console answers

- **Contains ads:** Yes. **In-app purchases:** No. **Category:** Game, Casual.
- **Privacy policy:** `https://vihagames.github.io/cannon-ball-privacy.html`. Update that page whenever `PRIVACY.md` changes.
- **Target audience:** 13 and over. Including younger children brings in the Families policy and its ad rules.
- **Advertising ID:** Yes, for advertising.
- **Data safety:** encrypted in transit. Check against Google's current AdMob and Firebase data disclosures.
  - AdMob, collected and shared, for advertising: device or other IDs, approximate location, app interactions, diagnostics.
  - Firebase, collected, for analytics: app interactions, approximate location, crash logs, diagnostics, device or other IDs.

## Listing text

**Developer name:** VihaGames

**Name** (max 30): `Cannon Ball Tower Tumble`

**Short description** (max 80): `Aim the cannon, topple 1000 block towers and splash every piece into the lagoon.`

**Full description** (max 4000):

```
Load the cannon, line up your shot and bring the whole tower down.

Cannon Ball Tower Tumble is a physics puzzle set in a sunny lagoon. Every block tumbles, slides and splashes for real, so the right hit on the right support can clear a tower in a couple of shots.

EASY TO PLAY
- Tap a block to fire, or hold and drag to aim
- Clear every block from the platform before you run out of shots
- Miss? Try again straight away

1000 LEVELS
- Start with 100. Clear them to open 500 more, then the final 400
- Every 10th level is a hand-built animal tower, from a giraffe to a crowned lion
- Turning towers spin through a full circle: wait for your angle, hold, then fire
- Replay any level you have unlocked

SPECIAL BLOCKS
- Glass shatters the panes around it
- Steel needs two hits, or one bomb
- Blast blocks set off a chain reaction
- Ice slides, springs launch the stack above, and gold gives you a shot back

BOOSTERS
- Bomb: one ball, a much bigger blast
- Triple: three shots across a row
- Both recharge as you play

NO ACCOUNT NEEDED
Play offline with no sign-up. The game is free and shows ads: banners on the menus, never during play, and a full-screen ad after every two completed levels and when you come back after a break. You can also choose to watch one for extra shots, a booster or to skip a level.
```

## Graphics

- **App icon** (512x512): `store/icon-512.png`
- **Feature graphic** (1024x500): `store/feature-graphic.png`
- **Phone screenshots** (1080x1920): `store/screenshots/1-crash.png` to `6-levels.png`, in file order

Real captures are in `store/raw`. Rebuild everything with `python3 tools/gen_store_assets.py`.
