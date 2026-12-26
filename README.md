# Climentrium

Run Minecraft Java servers from your own PC on Windows or Linux, without port forwarding.

## Features
- Paper, Purpur, Fabric and Vanilla servers
- Home screen with status, players online and disk use
- Console, file manager, player controls and server options
- Modrinth plugin browser (Paper and Purpur)
- Public address through playit.gg (Paper and Purpur)
- Bedrock support with Geyser and Floodgate (Paper and Purpur)
- World backups, automatic if you like, and server duplication

## Install
**Java is required.** Minecraft 26.x needs Java 25 ([adoptium.net](https://adoptium.net)).

- **Windows:** run `Climentrium-Setup.exe`. It is unsigned: choose *More info*, then *Run anyway*.
- **Ubuntu, Debian, Mint:** `sudo apt install ./climentrium_0.2.0_amd64.deb`
- **Other Linux (x86-64):** extract `Climentrium-linux-x64.tar.gz` and run `./climentrium`

## Quick start
1. Click **New server**, choose a type and version, and accept the Minecraft EULA.
2. On **Overview**, click **Go public with playit**.
3. Open the link in the popup and approve it. Your address then appears on the overview.

Bedrock over playit needs playit Premium.

## Build from source
Download Electron 38.2.0 for your system, unpack it, and copy `main.js`, `preload.js`, `index.html`, `package.json`, `icon.png` and `icon.ico` into `resources/app`. On Windows, `installer.nsi` builds the installer from a folder named `dist` (`makensis installer.nsi`).

Climentrium is not affiliated with Mojang, Microsoft or playit.gg.
