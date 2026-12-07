# Hide Tabs for TuxGuitar 1.6.6

Keep a guitar part on screen while the backing tracks play. Hide Tabs adds a
**Score** checkbox to each track in the bottom track table, next to **S–M**.
Clear a checkbox to hide that track's notation and tablature. Use TuxGuitar's
**Multitrack** mode to display several checked tracks together.

The checkboxes affect only the editor view. Playback still follows the track's
volume, Solo, and Mute settings. Visibility is kept separately for each open
song and resets when the song is reopened. Track names are displayed on one
line in the table so that imported line breaks do not enlarge the rows.

## Build

The plugin was tested with TuxGuitar 1.6.6 on Linux. Building requires JDK 17
or later and the JARs from an installed copy of TuxGuitar 1.6.6.

```bash
./build.sh
```

The script uses `/opt/tuxguitar/lib` by default. If TuxGuitar is installed
elsewhere, pass the path to its `lib` directory.

```bash
TUXGUITAR_LIB_DIR=/path/to/tuxguitar/lib ./build.sh
```

The build produces `build/tuxguitar-hide-tabs.jar`.

## Install on Linux

Copy the built JAR into TuxGuitar's per-user plugin directory.

```bash
mkdir -p ~/.config/tuxguitar/cache/plugins
cp build/tuxguitar-hide-tabs.jar ~/.config/tuxguitar/cache/plugins/
```

Quit TuxGuitar completely and reopen it. The plugin appears as **Hide Tabs**
in the plugin list. To uninstall it, remove the JAR from the plugin directory
and restart TuxGuitar.
