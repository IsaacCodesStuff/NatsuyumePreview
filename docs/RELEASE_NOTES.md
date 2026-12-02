# Natsuyume Android — Dec-5 Preview Release Notes

## Overview

The **Dec-5 Preview** is an experimental, anniversary alpha release of **Natsuyume** for Android. It showcases the current state of the music library scanner, audio playback engine, and Compose-based user interface. This build is intended for early preview and feedback; it is not a stable release.

---

## Included Functionality

- **Music library browsing:** Browse discovered **Albums** and **Artists** from the Home screen.
- **Album and Artist details:** View track lists and metadata for individual albums and artists, and tap any track to start playback.
- **Playback interface:** Control playback from the persistent **MiniPlayer** and the full-screen **Now Playing** view (Play/Pause, Next, Previous, and seek bar).
- **Embedded artwork integration:** Displays embedded album and track artwork extracted from audio files.
- **Active Queue integration:** View the current playback queue from **Quick Access > Queues** on the Home screen.
- **SAF-based music folder selection:** Select a music folder on Internal Storage or a mounted SD card via **Settings (gear icon) > Developer Diagnostics > Select Music Folder**, with runtime audio/storage permission handling and manual rescanning.
- **Shared-element transitions and Now Playing navigation:** Smooth shared-element transitions between library cards, detail screens, the MiniPlayer, and the Now Playing screen.

---

## Fixes

- **Now Playing system Back navigation:** Fixed an issue where pressing the system Back button or using the Back gesture on the Now Playing screen did not properly dismiss the screen.

---

## Known Issues and Unfinished Features

- **Home carousel Play buttons are not functional:** Tapping the Play button on Home screen carousel cards does not start playback.
- **Now Playing queue button is not wired up:** Tapping the Queue icon in the Now Playing header currently does nothing; use **Quick Access > Queues** on the Home screen instead.
- **Playlist data remains placeholder content:** The Playlists section on the Home screen displays hardcoded sample data.
- **Queue management is not implemented:** Reordering, removing, or managing tracks within the Queue screen is not yet available.
- **Secondary navigation and toolbar actions remain placeholders:**
  - **See all** arrow buttons on Home sections do not open full-list views.
  - **Library**, **Favorites**, and **Settings** cards in **Quick Access** are not yet wired up.
- **Artist and Playlist custom artwork:** Custom artwork for Artists and Playlists is not yet implemented.

---

## Preview Disclaimer

This **Dec-5 Preview** is an unfinished alpha build. You may encounter incomplete features, placeholder UI elements, or unexpected behavior. It is not recommended as a primary daily-driver music player at this stage.
