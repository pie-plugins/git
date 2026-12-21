# Changes

- `src/main/java/com/bwxor/piejfxsdk/controller/impl/GitFileDiffViewController.java`: Replaced the plain text setters with `setContents(...)`, which computes a line-level LCS diff and shows removed lines in red (Before side), added lines in green (After side), and blank placeholders to keep both sides aligned. Falls back to unhighlighted content for very large files.
- `src/main/resources/com/bwxor/piejfxsdk/views/git-file-diff-view.fxml`: Changed the Before/After panes from `TextArea` to `ListView` so each line can be colored.
- `src/main/java/com/bwxor/piejfxsdk/service/GitFileDiffViewService.java`: Calls `setContents(...)` instead of the removed `setOldContent`/`setNewContent` methods.
- `CHANGES.md`: This file.
