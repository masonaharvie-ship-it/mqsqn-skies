# MQSQN'S SKIES 0.4.0

Minecraft 1.21.11, Fabric Loader, Fabric API, Java 21. Open the menu with Right Shift.

## Build
Put these files (including the hidden .github folder) at the root of a new GitHub repo.
Actions runs the build; download the artifact `mqsqn-skies-jar`. Locally: `gradlew build` with JDK 21.

## In this build
- 97 procedural shader skies plus vanilla, favorites, random, per-sky sliders
- 40 particle effects, several at once, master and per-effect controls
- 15 menu accent themes, saved settings, separate tabs

- 0.4.0: 35 new skies (the older versions of 17 names are kept as "Classic"), horizon cutoff and
  hemisphere edges fixed. Shaders were checked outside Minecraft; still to be checked in game.

## Not in yet
- The rest of the 130+ sky target and many of the original 80 names
- Saved combinations, custom theme editor, randomize particles
- Sky color picker; particle brightness, glow, color, direction, spawn distance, lifetime
- Quality/performance modes, preview quality
- Page transition animations, fullscreen button

## Notes
- No sky in the Nether. Shader packs (Iris) may override or hide the effects.
- Several particle effects share a shape or motion and differ in the combination.

## 0.6.0 (not yet built or tested in game)
- Menu redesign, 36 menu-only themes with particles, favorites, search, seasonal option
- Menu animations and six UI sounds with their own toggles and volume
- Payment sound only: on/off, sound, minimum (K/M/B), volume, test
- Not included: blur slider, custom sound files

## 0.7.0
- Image-based theme art, layered animated logo, sprite particles, icons, low swoosh sounds
- Blur slider not included
