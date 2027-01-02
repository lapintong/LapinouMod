# LapinouMod: questions and answers

[Français](FAQ.fr.md)

## Before you start

### Will it work on my Fire TV?
It works on Fire OS 7. Fire OS 8 and 14 should work, but nobody has tested them yet. It doesn't work on Fire OS 6 and older, or on Vega OS devices such as the Fire TV Stick 4K Select. Your version is under **Settings > My Fire TV > About**.

### Does it root my Fire TV or remove anything?
No. It adds a home page and removes nothing. You can turn it off at any time, and the Fire TV works as Amazon made it.

### What do I need to install it?
A computer with Windows, macOS or Linux, on the same home network as the Fire TV, and about 10 minutes.

### Is it free?
Yes, and its code is open, under the MIT license.

## Using it

### How do I change the app that opens at startup?
Choose the **Startup app** tile, or hold the centre button on an app. Choose **None** to start on the clean home page.

### How do I hide an app, or bring it back?
Hold the centre button on the app to hide it. **Hidden apps** brings it back.

### How do I get back to Amazon's home page?
Choose the **LapinouMod** tile and turn the switch off. To turn it on again, open LapinouMod from the Fire TV's own list of apps.

### Why does the page take a few seconds to appear?
On Fire OS 7, every app has to wait after you press Home. It takes 3 to 5 seconds, and LapinouMod shows a dark screen meanwhile.

## When something doesn't work

### The installer can't reach the Fire TV. What should I check?
Wake the TV, check that ADB Debugging is on, and check the IP address. The computer and the TV must be on the same network, not a guest network.

### The Home button opens Amazon's page again. Why?
Open LapinouMod and check that the switch is on. If the page says that the accessibility service is off, run the installer again.

### How do I remove it?
Turn ADB Debugging on again and run `Uninstall.cmd`, or `sh install.sh --uninstall` on Mac and Linux. You can also uninstall it on the TV like any other app.

## Privacy

### What does it send over the internet?
Only what the weather needs. To find your area, it contacts geojs.io, which sees your public internet address. The forecast comes from Open-Meteo. If you choose a town yourself, geojs.io is no longer contacted. There are no accounts, ads or tracking.

### Why does it ask for the accessibility service?
That is how it notices that Amazon's home page has opened. It sees which app is in front. It doesn't ask to read the screen or your key presses.

### Where can I report a problem?
Open an issue on [GitHub](https://github.com/lapintong/LapinouMod/issues).
