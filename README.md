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

## 0.5.0: Payment alerts (not yet built or tested in game)
- "Payments" tab: thresholds (K/M/B), tiers, sounds, popup options, test buttons
- Matches only server lines of the exact form `name paid you $amount`
- Custom sounds: .ogg files in config/mqsqnskies-sounds
- Skin faces come from Mojang's API, with a letter fallback
- Not included yet: popup blur, animation style choice, menu redesign, 30 themes, menu sounds
