# Infinite Notes

Handwritten notes on a canvas that never ends, for Android. Built with Kotlin and Jetpack Compose. In development.

## Features

- **Endless canvas.** Pan and zoom with two fingers, from 10% to 1000%. The page fills the screen, with one small toolbar.
- **Pressure-sensitive ink** with a stylus. Rest your hand while you write. With finger drawing turned off in the ⋮ menu, one finger moves the page.
- **Every pen position is used,** including those Android groups together between frames, so quick handwriting stays smooth.
- **Saves by itself** when you leave a note or the app. Undo also brings back a cleared page.
- **Your files stay yours.** Each note is saved to `Documents/InfiniteNotes` as JSON, with a PDF next to it.

## Build it

Open the `infinite-notes` folder in Android Studio and press Run, or:

```bash
cd infinite-notes
./gradlew assembleDebug
```

The app is built to `infinite-notes/app/build/outputs/apk/debug/app-debug.apk`.

## Known limits

- Use Android 11 or later. The app installs on Android 7 and up, but older versions block the shared folder it saves to.

## Where things are

Everything is under `infinite-notes/app/src/main/java/com/example/infinitenotes/`.

| Path | What it does |
|---|---|
| `ui/canvas/InfiniteCanvas.kt` | Drawing, panning and zooming |
| `data/NotesRepository.kt` | Saving, loading and PDF export |
| `data/Stroke.kt` | How a stroke is stored |
| `ui/filemanager/` | The list of notes |
| `ui/main/` | The note editor |
