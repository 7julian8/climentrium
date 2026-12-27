# Climentrium

Run Minecraft Java servers from your own PC (Windows or Linux), with an Android remote.

## Features
- 4-step setup wizard with RAM and storage recommendations for your PC
- Paper, Purpur, Fabric, Vanilla or your own server jar (type is detected)
- A separate port for every server, local IP on each overview
- Public address through playit.gg (Paper, Purpur and Bukkit-based jars)
- Server groups, start all, player list refreshed every minute
- Console, files, plugin browser, player controls, options, backups
- Bedrock support with Geyser and Floodgate
- Phone remote: status, start and stop from your own Wi-Fi

## Install
Java is required on the PC (Minecraft 26.x needs Java 25: [adoptium.net](https://adoptium.net)).

| System | File | How |
|---|---|---|
| Windows | `Climentrium-Setup.exe` | Run it. Unsigned: *More info*, *Run anyway* |
| Ubuntu / Debian | `climentrium_amd64.deb` | `sudo apt install ./climentrium_amd64.deb` |
| Other Linux x86-64 | `Climentrium-linux-x64.tar.gz` | Extract, run `./climentrium` |
| Android 7+ | `Climentrium-Remote.apk` | Allow installing from your browser, then open the file |

## Phone remote
The Android app is a remote control; servers run on your PC. Click **Phone remote** on the home screen, type the shown address into the app, then the code. The connection is not encrypted, so use it only on a network you trust. Your firewall may ask to allow Climentrium.

## Good to know
- The storage budget is a warning, not a hard limit.
- Bedrock over playit needs playit Premium.
- Extra Bedrock servers use UDP 19133, 19134 and so on.

## Build
Desktop: copy `main.js`, `preload.js`, `index.html`, `remote.html`, `package.json`, `icon.png`, `icon.ico` into `resources/app` of Electron 38.2.0. Windows installer: `makensis installer.nsi`. Android sources are in `android/`; sign with your own key.

Not affiliated with Mojang, Microsoft or playit.gg.
