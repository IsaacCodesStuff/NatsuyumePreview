# Natsuyume Android — User Guide (Dec-5 Preview)

## 1. Welcome to Natsuyume

Natsuyume is an experimental Android music player. This **Dec-5 Preview** is an early alpha build intended to share our progress on library browsing, audio playback, and the user interface.

Because this is an unfinished Preview:
- Some buttons, menus, and screens are placeholders and do not yet perform actions.
- You may encounter occasional visual glitches or unexpected behavior.
- Features and layouts are subject to change in future releases.

---

## 2. Installation

### System Requirements
- **Android version:** Android 12 (API level 31) or higher.
- **Device architecture:** 64-bit ARM (`arm64-v8a`) devices. Devices using 32-bit ARM or x86/x86_64 processors are not supported by this build.

### Installing from GitHub Releases
1. Download the `.apk` file from the **Natsuyume Dec-5 Preview** GitHub Release page on your Android device.
2. Open the downloaded APK file from your browser's downloads list or your device's Files app.
3. If prompted by Android that your browser or file manager is not allowed to install unknown apps, tap **Settings**, enable **Allow from this source**, and return to the installer.
4. Tap **Install** to complete installation.

### Installation Notes
- Because this Preview is distributed outside the Google Play Store, Android may display a standard security warning for unknown apps or Play Protect.
- No other special setup is required before launching the app.

---

## 3. Setting Up Your Music Library

Natsuyume does not scan your entire device automatically. Instead, you choose a specific music folder for the app to scan.

### Where to Find the Folder Picker
1. Open **Natsuyume**.
2. On the Home screen, tap the **Settings (gear)** icon in the top-right corner next to **Natsuyume (Preview)**.
3. This opens the **Developer Diagnostics** screen, where folder selection and scanning controls are located.

### Selecting Your Music Folder
1. In **Developer Diagnostics**, tap **Select Music Folder**.
2. Android's system folder picker will open.
3. Navigate to your music folder on **Internal Storage** (or a mounted **SD card**, if your device has one) and tap **Use this folder** (or **Allow**).
4. If you have not granted audio permission yet, Android will prompt you to allow Natsuyume to access audio files on your device:
   - On **Android 13 and newer**, Android requests **Music and audio** permission.
   - On **Android 12**, Android requests **Storage** permission.
5. Once permission is granted, Natsuyume automatically scans the selected folder and populates your library.

### Rescanning a Folder
If you add or remove music files in your selected folder, open **Developer Diagnostics** (via the Settings icon on the Home screen) and tap **Rescan Folder**.

### Unsupported Folder Providers
Natsuyume only supports folders on **Internal Storage** or a mounted **SD card**. If you select a folder from an unsupported provider (such as a cloud storage app or the system Downloads provider), Natsuyume will display an error message and will not scan the folder. Please choose a folder directly under Internal Storage or your SD card instead.

---

## 4. Using the Application

### Home Screen and Library Browsing
The Home screen displays:
- **Quick Access:** Cards for **Queues**, **Library**, **Favorites**, and **Settings**. Currently, only **Queues** opens a screen; the other Quick Access cards are placeholders.
- **Albums:** A horizontal carousel of albums discovered in your scanned music folder. Tap an album card to open its detail screen.
- **Artists:** A horizontal carousel of artists from your library. Tap an artist card to open their detail screen.
- **Playlists:** A horizontal carousel of sample playlists (placeholder data).

### Album and Artist Detail Screens
- Tapping an **Album** or **Artist** opens a detail screen showing the artwork, title/name, track count, and track list.
- Tap any track in the list to start playing it.

### MiniPlayer
- When a track is loaded or playing, a **MiniPlayer** bar appears at the bottom of the screen showing the current track's artwork, title, artist, and a Play/Pause button.
- Tap the MiniPlayer to open the full **Now Playing** screen.

### Now Playing Screen
The **Now Playing** screen provides:
- Embedded track/album artwork.
- Track title and artist information.
- **Playback controls:** Play/Pause, Next, Previous, and a seek bar to scrub through the track.
- **System Back navigation:** Pressing the system Back button or using the back gesture closes the Now Playing screen and returns you to the previous screen.

### Active Playback Queue
- You can open the **Queue** screen by tapping **Queues** in the **Quick Access** section on the Home screen.
- The Queue screen displays the tracks currently in your active playback queue and lets you tap a track to jump to it.

### Embedded Artwork
- Natsuyume reads embedded album and track artwork directly from your audio files when available.

---

## 5. Known Limitations

This is an unfinished alpha Preview. Please keep the following limitations in mind:

- **Playlist content is placeholder data:** The Playlists section on the Home screen displays sample playlists rather than user-created or saved playlists.
- **Queue management is not implemented:** You cannot reorder tracks in the queue, remove tracks from the queue, or clear the queue from the Queue screen.
- **Placeholder buttons and actions:**
  - The **Play** buttons on Home screen carousel cards do not start playback.
  - The **Queue** button on the **Now Playing** screen is not wired up.
  - The **See all** arrow buttons next to section headers (Albums, Artists, Playlists) do not open full-list views.
  - **Library**, **Favorites**, and **Settings** cards in Quick Access do not perform actions.
- **Artist and Playlist custom artwork:** Custom artwork for Artists and Playlists is not yet implemented.

---

## 6. Troubleshooting

### My library is empty after opening the app
- Natsuyume requires you to select a music folder first. Tap the **Settings (gear)** icon in the top-right corner of the Home screen, tap **Select Music Folder**, and choose a folder containing your audio files.

### Android says permission is missing or scanning does not start
- Make sure you granted **Music and audio** (Android 13+) or **Storage** (Android 12) permission when prompted.
- If you previously denied permission, open your device's **Settings > Apps > Natsuyume > Permissions**, enable audio/storage access, and return to the app.

### "Unsupported folder provider" error when picking a folder
- Use the system folder picker to navigate directly to **Internal Storage** or your **SD card** rather than selecting from **Recent**, **Downloads**, or a cloud storage provider.

### Album or track artwork is not appearing
- Natsuyume displays artwork embedded inside your audio files. Tracks without embedded artwork will not show custom cover art.
- Artist and Playlist custom artwork is not yet supported in this Preview.

### Playback or queue controls do not respond as expected
- Some buttons in this Preview (such as the Home carousel Play buttons and the Now Playing Queue button) are not yet wired up.
- To open the Queue, use the **Queues** card in **Quick Access** on the Home screen.
- To play a track, open an Album or Artist detail screen and tap a track directly.
