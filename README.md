# ACEngine

AndroidCEngine is an Android 10+ (API 29+) XML-driven launcher/visual customization engine with a built-in IDE based on the Sora Editor code-editor library.

## Current project structure

```text
AndroidCEngine/
├── app/                 # Compose IDE, XML parser, validator, preview and launcher host
├── editor/              # Sora Editor library source
├── language-textmate/   # TextMate syntax highlighting support
└── .github/workflows/   # GitHub Actions Android build
```

## Build

The project uses JDK 17 and the Gradle wrapper:

```bash
./gradlew :app:assembleDebug
```

GitHub Actions builds the debug APK on pushes, pull requests, and manual workflow dispatch. Download the `AndroidCEngine-debug` artifact from the workflow run.

## User projects

Projects contain a `manifest.json`, `src/` XML files, and optional asset folders such as `assets/`, `fonts/`, and `icons/`. The manifest receives a UUID v4 automatically when a project is created. XML files can be split with `<Import src="widgets.xml" />`.

## Runtime safety

- Run validates the project before rendering the in-app preview.
- Preview does not change the device launcher or wallpaper.
- Activating a launcher project validates it before changing the active-project pointer.
- If a stored launcher project fails validation, the HOME activity displays a safe fallback instead of rendering the invalid project.
- AGSL is Android 13+ (API 33+). Android 10–12 devices can preview non-AGSL content; shader projects display a compatibility warning before Run.

## Rendering status

The preview currently renders the core layout primitives (`Screen`, `Text`, `Label`, `Clock`, `Button`, `Row`, `Column`, `Widget`, `Folder`, and `Page`), local wallpaper images, text opacity, AGSL shader backgrounds on API 33+, and sensor-driven parallax when the XML declares `Gyroscope` or `Accelerometer`.

This is an evolving runtime: launcher-specific widgets, notification replacement, lock-screen replacement, app drawer filtering, dynamic multi-page wallpaper transitions, backdrop blur, and full Android system controls still require dedicated platform implementations. Android does not allow ordinary apps to replace protected system lock-screen/notification UI in the same way a custom launcher replaces the HOME screen.

## Sora Editor

The app uses the Sora Editor library already included in this repository, with TextMate XML grammar and a Sora-style editor toolbar. Sora Editor is licensed under LGPL-2.1-or-later; see `LICENSE` and the editor module notices.
