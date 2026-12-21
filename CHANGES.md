# Changes

- `src/main/resources/com/bwxor/piejfxsdk/styles/git-diff.css` (new): Styles for `diff-added`, `diff-removed` and `diff-blank` rows using translucent tints so they work on both light and dark themes, with separate selected-row rules that keep text readable.
- `src/main/resources/com/bwxor/piejfxsdk/styles/git-diff.css`: Lowered the tint alpha (added/removed 0.22 → 0.15, blank 0.10 → 0.06) so the row colours are more transparent.
- `src/main/java/com/bwxor/piejfxsdk/service/GitFileDiffViewService.java`: Loads `styles/git-diff.css` into the diff window scene after the theme stylesheets.
