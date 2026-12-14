<div align="center">

<img src="docs/img/origami-icon.svg" alt="Origami icon" width="112">

# Origami

**A new way to unfold your games.**

A game launcher for Android handhelds with one or two screens, built from folded paper: tabs that unfold, game art that composes itself, and a little light octopus named DIPPO who keeps you company.

[Download Origami](https://github.com/nikalbazu24/Diptico-frontend/releases/latest) · [Report a bug](https://github.com/nikalbazu24/Diptico-frontend/issues/new?template=1-bug.yml) · [Español](README.es.md)

<a href="docs/video/origami-presentacion.mp4"><img src="docs/img/origami/presentacion.jpg" alt="Watch the Origami intro video: two sheets of paper fold into cranes and then into the Origami logo" width="760"></a>

<sub>▶ Watch the intro (11 s)</sub>

</div>

> The images below come from the interactive design sketches of the app. The app uses the same layout with your own library.

## Home

<img src="docs/img/origami/inicio.jpg" alt="Origami home: game art as an editorial stage, fold tabs on the left and recent games below" width="760">

- **Origami Fold.** Six paper tabs on the left: Home, Universes, Collections, Activity, Studio and System.
- **Origami Art Composer.** Each game builds its own stage from what it has: hero art, logo or cover. If it has none, a paper landscape with a folded crane in the colors of its console.
- **Your space.** The second fold of Home: hours this week, collections, your most played game, your library by console and the games you have never opened.

<img src="docs/img/origami/tu-espacio.jpg" alt="Your space: weekly activity, collections, most played game and unplayed games" width="760">

## Universes and collections

Each console is a universe with its own showcase. Inside, your games appear in five views: **Shelf, Gallery, Archive, Mosaic and Cinema**, with filters for favorites, unplayed and recent games.

<img src="docs/img/origami/universos.jpg" alt="Universes: one card per console" width="375"> <img src="docs/img/origami/universo-por-dentro.jpg" alt="Inside a universe: games on a shelf" width="375">

Collections open right where you are. Favorites, Most played and Not opened yet build themselves; your own collections look like paper folders.

<img src="docs/img/origami/colecciones.jpg" alt="Collections as paper folders" width="760">

## Game page

Your progress and the game's origin side by side: playtime, last session, next step, developer, publisher, year, genre, series and more from Wikidata, plus RetroAchievements and screenshots.

<img src="docs/img/origami/ficha.jpg" alt="Game page with play data in a horizontal strip" width="760">

## Activity, Studio and System

<img src="docs/img/origami/actividad.jpg" alt="Activity: this month, 12 weeks, most played, by universe and last sessions" width="375"> <img src="docs/img/origami/origami-studio.jpg" alt="Origami Studio: accent color, textures, background, fonts, effects and DIPPO" width="375">

- **Activity.** This month, a 12-week calendar, most played, time by universe and your latest sessions. On two screens, the bottom screen adds Today, Streak, Your next achievement and Your week.
- **Origami Studio.** Accent color, paper textures, background, fonts, effects, animations and DIPPO, with a live preview and a button to return to the official theme.
- **System.** Every setting, in the same paper style.

<img src="docs/img/origami/sistema.jpg" alt="System settings in paper style" width="760">

## DIPPO

Hold DIPPO (or hold Y) to open his window with the background blurred: chat, hints for the game you are playing, where you left off, recommendations, your year, collections, search, quiet mode and more.

<img src="docs/img/origami/menu-de-dippo.jpg" alt="DIPPO's menu over a blurred background" width="760">

## Origami Dual (two screens)

On a dual-screen handheld such as the AYN Thor, the top screen is the stage and the bottom screen is the control.

<img src="docs/img/origami/origami-dual.jpg" alt="Origami on two screens: stage above, controls below" width="560">

While you play on the top screen, the bottom screen becomes **In game**: the game's logo (it adapts to its shape), the session timer, your next step, achievements, DIPPO's tips, music and four quick actions: Hint, My step, Guides and More. When it dims, the quick actions stay available.

<img src="docs/img/origami/en-partida.jpg" alt="In game screen on the bottom display" width="560">

## First time

A short introduction for one or two screens: language, screens, your library, emulators, native ports, your color and controls.

<img src="docs/img/origami/introduccion.jpg" alt="Origami introduction" width="760">

## Install and update

1. Open [Releases](https://github.com/nikalbazu24/Diptico-frontend/releases/latest) on an **ARM64 device with Android 10 or newer**.
2. Download `Origami-v3.0.0.apk` and open it.
3. Origami updates over Díptico and keeps your library, settings, collections, playtime and backups. New versions are offered in **System › About**.

You need your own games, BIOS files and emulators.

## Compatibility

- ES-DE launch rules, with an emulator or RetroArch core per system or game.
- Android games, ports and PC shortcuts.
- Game Boy, Game Boy Color and Game Boy Advance with GBADuo or GBADuo ES.
- Switch and Switch 2 `.nup` files with Banana Native, Peanuts Native, Asterwake or Alpine.
- RPG Maker fan games with Navia XP.
- RetroAchievements, Discord and Google Drive backups.

## Controls

| Control | Action |
|---|---|
| D-pad | Move between tabs, stage, recent games and cards |
| A / B | Open or play / go back |
| X | Game page |
| Y / hold Y | Favorite / DIPPO's menu |
| Select | Your space |
| L1 / R1 | Jump between games or change the view |
| Start | Control center |

## Development and credits

Built with **Kotlin and Jetpack Compose**. GitHub Actions runs the tests and publishes every signed version. See the [release notes](docs/novedades-beta.md) and the [release history](https://github.com/nikalbazu24/Diptico-frontend/releases).

- Launch rules and base system catalog from [ES-DE](https://es-de.org) (MIT).
- Covers from [libretro-thumbnails](https://github.com/libretro-thumbnails) and icons from [retroarch-assets](https://github.com/libretro/retroarch-assets).
- Space Grotesk, Manrope and IBM Plex Mono under the SIL Open Font License 1.1.
- Game data from Wikipedia and Wikidata.

Made in Chile.
