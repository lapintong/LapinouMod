# LapinouMod

A clean home page for Amazon Fire TV, with no ads.

Website: [mylinuxbox.eu](https://mylinuxbox.eu/lapinoumod.html)

![The LapinouMod home page](docs/home.png)

- **Your app at startup.** Pick an app, such as Plex, Jellyfin or YouTube. It opens when the Fire TV starts and each time it wakes.
- **A clean home page.** The Home button opens a page with the time, the weather forecast, your apps and the Fire TV settings.
- **An off switch.** Turn LapinouMod off and the Fire TV works as Amazon made it. No restart is needed.

It does not root the Fire TV or remove anything from it.

## Will it work on my Fire TV?

| Software version | Works? |
| --- | --- |
| Fire OS 7 | Yes. Tested on a Fire TV Stick 4K Max (1st gen) with Fire OS 7.7.1.3. |
| Fire OS 8 and 14 | It should install, but nobody has tested it yet. Please open an issue to say how it went. |
| Fire OS 6 and older | No. |
| Vega OS ("OS 1.x" or "OS 2.x") | No. Vega does not run Android apps. The Fire TV Stick 4K Select is one of these. |

To check yours, open **Settings > My Fire TV > About** and look at the software version.

## Install

You need a computer on the same home network as the Fire TV. It takes about 10 minutes.

### 1. Prepare the Fire TV

1. Open **Settings > My Fire TV > About**.
2. Highlight the first line, which is the name of your Fire TV, and press the centre button 7 times. This unlocks Developer Options.
3. Press Back, open **Developer Options**, and turn on **ADB Debugging**. This lets a computer you approve control the Fire TV.
4. Go to **About > Network** and write down the **IP address**, for example `192.168.1.50`.

### 2. Run the installer

[Download LapinouMod.zip](https://github.com/lapintong/LapinouMod/releases/latest/download/LapinouMod.zip) from the latest release and unzip it.

**Windows:** double-click `Install.cmd`. If Windows shows a warning, choose **More info > Run anyway**. The installer offers to download Google's `adb` tool if you don't have it.

**Mac or Linux:** install `adb` first (`brew install android-platform-tools` on a Mac, `sudo apt install adb` on Debian or Ubuntu). Then open a terminal in the unzipped folder and run:

```sh
sh install.sh
```

Type the IP address when asked. The TV then shows **Allow USB debugging?** Tick **Always allow from this computer** and choose **OK**.

### 3. Choose your startup app

The TV asks which app should open when it starts. Choose one, or choose **None** to start on the clean home page.

### 4. Turn ADB Debugging off again

LapinouMod doesn't need it once installed. Turn it off in **Settings > My Fire TV > Developer Options**.

## Use it

| To do this | Do this |
| --- | --- |
| Go to the clean home page | Press **Home** |
| Change the startup app | Choose the **Startup app** tile, or hold the centre button on an app |
| Hide an app | Hold the centre button on it. **Hidden apps** brings it back. |
| Install an app | Choose **Get apps** |
| Change the weather town | Choose **Weather location** |
| Open Amazon's full settings | Choose **All settings**. Hold **Home** to come back. |
| Turn LapinouMod off | Choose the **LapinouMod** tile and turn the switch off |
| Turn it on again | Open **LapinouMod** from the Fire TV's own app list and turn the switch on |

## Good to know

- After you press Home on Fire OS 7, the page takes 3 to 5 seconds to appear. Fire OS makes every app wait after a Home press, and LapinouMod shows a dark screen meanwhile.
- After a restart, the startup app opens once Fire OS has finished loading, which takes about 35 seconds.
- Your startup app opens on every wake, even if you were using another app before.
- An Amazon software update could stop LapinouMod from working.

## Problems

**The installer can't reach the Fire TV.** Wake the TV, check that ADB Debugging is on, and check the IP address. The computer and the TV must be on the same network, not a guest network.

**The Home button opens Amazon's page.** Open LapinouMod and check that the switch is on. If the page says the accessibility service is off, run the installer again.

**The app can't be installed because of its signature.** You have a copy that someone else built. Uninstall it first, then install again.

## Uninstall

Turn ADB Debugging on again, then double-click `Uninstall.cmd`, or run `sh install.sh --uninstall`. You can also uninstall it on the TV in **Settings > Applications > Manage Installed Applications**.

## Permissions and privacy

- **Accessibility service.** This is how LapinouMod notices that Amazon's home page has opened. It sees which app is in front. It does not ask to read the screen or your key presses.
- **Change secure settings.** The installer grants this. LapinouMod only uses it to turn its own accessibility service on and off.
- **Internet.** This is only for the weather. To find your area, LapinouMod contacts [geojs.io](https://www.geojs.io), which sees your public IP address. The forecast and the town search come from [Open-Meteo](https://open-meteo.com), which gets your approximate location and the town you type. If you choose a town yourself, geojs.io is no longer contacted.

There are no accounts, ads or tracking.

## Build it yourself

You need Windows, JDK 17 or newer, and the Android SDK with build-tools and one platform.

```powershell
$env:ANDROID_HOME = 'C:\path\to\Android\Sdk'
.\build.ps1
```

The first build makes a signing key in `signing`. Keep it private, and keep it safe: updates must be signed with the same key.

To publish a new version, raise `versionCode` and `versionName` in `AndroidManifest.xml`, build, update `docs/release-notes.md`, and push to `main`. GitHub then makes the release.

## Licence

[MIT](LICENSE). Weather data by [Open-Meteo](https://open-meteo.com), whose free service is for non-commercial use.

LapinouMod is not made or supported by Amazon. Fire TV is a trademark of Amazon. You install it at your own risk.