# Writing your own widget

The launcher shows two kinds of widgets:

1. **Android widgets** of any installed app (hold an empty spot, *Widgets here*, *Android widget*).
2. **Built-in widgets**, written in Java in this repository.

The launcher deliberately does not download or run code. To add a widget of your own, fork the
repository and build your version, so that you can read everything that will run on your phone.

## A built-in widget in three steps

1. Add its name to `Layout.WIDGETS` (`src/dev/intuitile/launcher/Layout.java`).
2. Add a `case` for that name in `Main.widget()` that returns its `View`. Use the `button()` and
   `text()` helpers and `theme.widgetBox()` so that it follows the user's theme and font.
3. Run `./build.sh install`, hold an empty spot and tick it under *Widgets here*.

For a widget that updates, start in `Main.onStart` and stop in `Main.onStop`, as `Sliders` does:
nothing should run while the launcher is hidden.

## Before you run someone else's fork

The launcher can see which apps send notifications, knows the approximate location if allowed, and
can reach the internet. A widget inside it has the same reach. Read the changes, above all
`AndroidManifest.xml` (new permissions) and any network address.

## Configuration files

*Settings, Backup* exports a plain text file. Importing accepts only known settings with checked
values (see `Backup.allowed`); it cannot add code. A shared file does replace your layout,
colours, pinned apps and wallpaper, so look at the summary before you accept it.
