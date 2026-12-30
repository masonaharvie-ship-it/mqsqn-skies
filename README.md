# MQSQN'S SKIES 0.2.0 (not yet compiled)

Minecraft 1.21.11, Fabric Loader, Fabric API, Java 21. Open the menu with Right Shift.

## Build
Put these files (including the hidden .github folder) at the root of a new GitHub repo.
Actions runs the build; download the artifact `mqsqn-skies-jar`. Locally: `gradlew build` with JDK 21.

## In this build
- 21 procedural shader skies plus vanilla, favorites, random, per-sky sliders
- 40 particle effects, several at once, master and per-effect controls
- 15 menu accent themes, saved settings, separate tabs

## Not in yet
- 59 of the 80 sky presets
- Saved combinations, custom theme editor, randomize particles
- Sky color picker; particle brightness, glow, color, direction, spawn distance, lifetime
- Quality/performance modes, preview quality
- Page transition animations, fullscreen button

## Notes
- No sky in the Nether. Shader packs (Iris) may override or hide the effects.
- Several particle effects share a shape or motion and differ in the combination.
