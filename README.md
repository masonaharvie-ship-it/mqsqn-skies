# MQSQN'S SKIES 1.0.0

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

## 0.8.0 Spotify sky lyrics (not yet built or tested in game)
- Menu > Spotify Lyrics > Sky lyrics: ON, then play a song in the Spotify desktop app. Works on Free.
- Windows uses the built-in media session list (read by a hidden PowerShell that the mod starts and stops);
  macOS asks Spotify through AppleScript (allow the permission prompt). Linux and the web player are not supported.
- Lyrics: lrclib.net, no key. It times whole lines only, so per-word timing and karaoke are estimates.
- 32 modes, presets, English profanity censor.

## 0.9.0 (not yet tested in game)
- Fixed: Windows detection lost the song after the first read ($p and $P are one variable in PowerShell).
- Now Playing card (menu > Now Playing), with Diagnostics page.
- Optional official logo: put config/mqsqnskies_spotify_logo.png. Without it a music note is shown.
- "Frosted glass" is layered tint, not a real background blur.

## 1.0.0 (not yet compiled or tested in game)
- Smoother panel glow, sharp menu text, live theme preview, theme-coloured logo glow
- Music card: no drop shadow, drag to place, artwork fallback from the iTunes search (song, artist and album are sent)
- Lyrics: new playback clock, offset presets and diagnostics, 15 fixed-position modes
- TikTok button. For the official icon, add it as src/main/resources/assets/mqsqnskies/textures/gui/tiktok.png (128x128)
- Music card: scroll to resize on the placement screen, colour-matched artwork glow with its own page

## 1.1.0 (not yet compiled or tested in game)
- Music card takes its colours from the album art (on by default), and has an optional floating motion
- New Block Overlays section: 8 glowing outline styles

## 1.2.0 (not yet compiled or tested in game)
- Block overlay now outlines only the block under the crosshair, within reach, following its real shape.
  Range scanning, block lists and see-through-walls were removed.
- Emotes: 28 dances, preview, search, categories, favorites, recent, speed, loop, 8 key slots, emote wheel.
  Set the keys under Controls. Dances are client-side: other players do not see them.
- Trending dances are approximations made from written step descriptions, not copied from the videos.
  Babydoll and Raindance had the least detail and are the loosest.
- Dance sounds are simple beats, not the songs. Models have no knees or elbows, so bends are approximated.

### Adding a dance
Put a .json file in config/mqsqnskies_dances/ and restart:
{"name":"My Dance","category":"Meme","bpm":120,"bounce":1,
 "poses":{"up":"ra=170,30 la=170,30","side":"hip=2,1 lean=0,0,10"},
 "steps":"up:1 side:1 ~side:1"}
Pose keys are described at the top of Dances.java. "~name" mirrors a pose.

## Puddle Shine and Corners (not yet compiled or tested in game)
- Menu > Block Overlays > Puddle Shine: a water layer with its own toggle, stacking with any outline style.
- The ripple distorts the water pattern only, not the block texture behind it.
- New "Corners" outline style.

## Glass menu and Violet Energy (not yet compiled or tested in game)
- New sidebar, Home/Visuals preview cards, sky settings panel, Enable Stars and Enable Clouds.
- Settings > Glass menu style turns the neutral look off. No background blur.
- Block Overlays > Style > Apply Violet Energy look.

## Effects, purple Home (not yet compiled or tested in game)
- Menu > Skies > Effects: Reflection FX, Particle Overdrive, Glow Blocks, Magic Particles, Shader Depth, Ender Particles. All off by default.
- Reflections are a shader imitation, not a true mirror. Shader Depth is haze, screen tint and light halos, not a shader pack.
- Home shows your skin, name, playtime, player kills, deaths, and balance if the server's sidebar lists it.
