# Browser Bro

An Android browser that looks and feels like Chrome, with an AI copilot that
can read and drive the page.

## UI (0.0.2)

The interface mirrors Chrome for Android, dark theme:

- Toolbar: home · rounded omnibox pill · new tab `+` · square tab counter · ⋮
- New Tab Page: Google wordmark, search pill, "Google offered in: বাংলা",
  **Trending searches**, footer with Dark theme / Settings / Privacy / Terms
- Omnibox editing: full-screen dark surface, URL pre-selected, suggestions
  from bookmarks and history
- Tab switcher grid, History and Bookmarks screens
- Overflow menu: New tab, New Incognito tab, History, Bookmarks, Bookmark this
  page, Share, Reload, Desktop site, Clear browsing data, Settings, Ask Browser Bro

Palette: `#202124` page · `#292A2D` toolbar · `#303134` omnibox ·
`#E8EAED` primary text · `#9AA0A6` secondary text · `#8AB4F8` accent.

## Build

```bash
./gradlew :app:assembleRelease
```

Release APKs are produced per ABI plus one universal APK in
`app/build/outputs/apk/release/`.

## CI / Releases

`.github/workflows/build-apk.yml` builds on every push to `arena/**` or `main`
and uploads the APKs as workflow artifacts.

To publish a GitHub Release, run the workflow manually with the tag
(e.g. `v0.0.2`), or put `[release]` in the commit message of a push.
The workflow never opens pull requests.

## AI assistant

Configure a Gemini API key in **⋮ → Settings**. Every state-changing action the
assistant proposes is gated behind an Allow / Deny dialog.
