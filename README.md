# Retrorama

Retrorama randomizes the title screen. Every time you launch the game, and each time you leave a world or server, it picks a panorama from other Minecraft versions and plays the menu music from that same version.

![config](https://raw.githubusercontent.com/pajicadvance/retrorama/main/images/config.webp)

## Features

- Panoramas for every major update since 1.13 (Update Aquatic).
- Two legacy title screens, off by default:
  - Blurred Beta 1.8 - 1.12.2 panorama, with the old Minecraft logo
  - Alpha - Beta 1.3 dirt title screen, with the original animated falling blocks logo and alpha music
- Player-made panoramas:
  - Press the Take Panorama key (F6 by default) in a world to create a panorama. 
  - The config screen has a Player-Made tab where they can be toggled, renamed, or deleted.
  - The music that plays for each player-made panorama can be configured in a submenu.
- Automatic shuffling after leaving a world or server, after reloading resources, or on a timer.
- Matching menu music - each panorama comes with the menu tracks from its own version.
- Optional exclusive tracks mode - plays only the tracks introduced with each version and skips the C418 menu tracks that most versions share (Mutation, Moog City 2, Beginning 2, Floating Trees). Versions that only have those shared tracks still play them.
- A config screen with a preview of every panorama.
- Resource packs and mods that replace the panorama replace the current game version's panorama only. All other versions still show their own panoramas.
- Every version of the mod can show every panorama. A 1.21.1 game can show the 26.3 panorama and play 26.3 music, for example.

## Configuration

Open the config screen from Mod Menu (Fabric), the Mods list (NeoForge), or the **Retrorama** button in the bottom left corner of the Options screen.

| Option | Default | Description |
|---|---|---|
| Built-In / Player-Made | | Switch between the panoramas from Minecraft versions and the ones you captured. |
| Panorama cards | Built-in enabled, legacy and player-made disabled | Click a card to include or exclude that panorama from the shuffle. |
| Music button on player-made cards | Any track | Choose which tracks can play with that panorama. With no tracks selected, any track from the enabled panoramas can play. |
| Delete button on player-made cards | | Delete that panorama's files. |
| Matching Music | On | Play the selected version's menu music. When off, the current game's normal menu music plays. |
| Only Exclusive Tracks | Off | Skip the shared C418 menu tracks for versions that have tracks of their own. |
| Shuffle When... | | Opens the automatic shuffle options below. |
| After Playing | On | Pick a new panorama when you leave a world or server. |
| After Reloading Resources | Off | Pick a new panorama when resources are reloaded, such as when changing resource packs or pressing F3 + T. |
| On a Timer | Off, every 10 minutes | Pick a new panorama every time a set time passes, from 1 to 60 minutes.|
| Options Button | On | Show the Retrorama button on the Options screen. |
| Enable All / Disable All | | Include or exclude every panorama on the current tab. With every panorama disabled, the game's own panorama and music are used. |
| Shuffle Now | | Pick a new panorama from the enabled ones and apply it immediately. |

## Player-made panoramas

Press **F6** in a world to take a panorama. The key can be changed in Controls under **Take Panorama**. The game renders the six sides of the panorama from your position and saves them to `.minecraft/retrorama/panoramas/<date and time>`. Each folder holds `panorama_0.png` to `panorama_5.png` and a `panorama.json` with the panorama's name, which defaults to the world or server name and can be edited. You can share your panoramas with others by simply copying the panorama's folder.

## Network access and downloads

Retrorama downloads panoramas and music from other versions directly from Mojang's servers, and a list of available versions from its GitHub repository. Only images, audio and the version list are downloaded, nothing else.

The [version list](https://github.com/pajicadvance/retrorama/blob/main/src/main/resources/assets/retrorama/versions.json) contains each version's file hashes, sizes, names and track titles. A copy is bundled with the mod. At most once a day, the mod downloads the latest copy from `raw.githubusercontent.com` and stores it in `.minecraft/retrorama/versions.json`, so new versions can be added without a mod update. A downloaded list is only used if it's valid, and it can only point to Mojang's servers - entries that point anywhere else are ignored. If the download fails, the cached or bundled copy is used.

Panoramas from 1.14+ and all music are downloaded from `resources.download.minecraft.net`. The textures for version 1.13 and below do not exist on the asset server, so they are obtained from game files on `piston-data.mojang.com` and `launcher.mojang.com`. Retrorama only downloads the textures it needs and not all of the game files. Every download address is built from the SHA-1 hashes and paths in the version list.

Player-made panoramas are never uploaded anywhere.

Every file is checked against the SHA-1 hash and size from the version list. Files are stored in `.minecraft/retrorama/objects`, using the same hash-based layout as the launcher's asset folder. Preview thumbnails are stored in `.minecraft/retrorama/previews`, the stone textures for the legacy animated logo in `.minecraft/retrorama/classic`, and the blurred Beta 1.8 - 1.12.2 panorama in `.minecraft/retrorama/blurred`. Each file is downloaded once and reused on later launches. Delete those folders to clear the cache - files will be downloaded again when needed. Don't delete the `panoramas` folder unless you want to delete all your player-made panoramas.
