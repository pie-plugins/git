package com.bwxor.piejfxsdk.controller.impl;

import com.bwxor.piejfxsdk.controller.MovableViewController;
import javafx.beans.binding.Bindings;
import javafx.fxml.FXML;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SelectionMode;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.stage.Stage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class GitFileDiffViewController extends MovableViewController {

    private static final String FONT_STYLE = "-fx-font-family: 'Consolas', 'Menlo', monospace;";

    // Row colours come from the theme stylesheet (diff-added, diff-removed, diff-blank
    // and their :selected states), so light and dark themes can each define their own.

    // Ctrl+C on Windows/Linux, Cmd+C on macOS.
    private static final KeyCombination COPY_SHORTCUT =
            new KeyCodeCombination(KeyCode.C, KeyCombination.SHORTCUT_DOWN);

    // Above this many line pairs the LCS table gets too large; show the files without highlighting.
    private static final long MAX_DIFF_CELLS = 4_000_000L;

    enum Kind { SAME, ADDED, REMOVED, BLANK }

    record Line(Kind kind, String text) {}

    @FXML
    private Label windowTitle;

    @FXML
    private Label oldLabel;

    @FXML
    private Label newLabel;

    @FXML
    private ListView<Line> oldContent;

    @FXML
    private ListView<Line> newContent;

    public void setWindowTitle(String title) {
        this.windowTitle.setText(title);
    }

    public void setContents(String oldLabelText, String oldText, String newLabelText, String newText) {
        oldLabel.setText(oldLabelText);
        newLabel.setText(newLabelText);

        List<String> before = splitLines(oldText);
        List<String> after = splitLines(newText);

        List<Line> leftRows = new ArrayList<>();
        List<Line> rightRows = new ArrayList<>();

        if ((long) before.size() * after.size() > MAX_DIFF_CELLS) {
            before.forEach(t -> leftRows.add(new Line(Kind.SAME, t)));
            after.forEach(t -> rightRows.add(new Line(Kind.SAME, t)));
        } else {
            buildAlignedRows(before, after, leftRows, rightRows);
        }

        populate(oldContent, leftRows);
        populate(newContent, rightRows);
    }

    @FXML
    public void onKeyPressed(KeyEvent event) {
        if (event.getCode().equals(KeyCode.ESCAPE)) {
            ((Stage) closeButton.getScene().getWindow()).close();
        }
    }

    private static List<String> splitLines(String text) {
        if (text == null || text.isEmpty()) {
            return List.of();
        }
        List<String> lines = new ArrayList<>();
        for (String line : text.split("\n", -1)) {
            lines.add(line.endsWith("\r") ? line.substring(0, line.length() - 1) : line);
        }
        if (!lines.isEmpty() && lines.getLast().isEmpty()) {
            lines.removeLast();
        }
        return lines;
    }

    /**
     * Builds two row lists of identical size. Unchanged lines appear on both sides,
     * removed lines (red) only on the left, added lines (green) only on the right,
     * and blank placeholder rows keep the remaining rows aligned.
     */
    private static void buildAlignedRows(List<String> before, List<String> after,
                                         List<Line> leftRows, List<Line> rightRows) {
        int n = before.size();
        int m = after.size();

        int[][] lcs = new int[n + 1][m + 1];
        for (int i = n - 1; i >= 0; i--) {
            for (int j = m - 1; j >= 0; j--) {
                lcs[i][j] = before.get(i).equals(after.get(j))
                        ? lcs[i + 1][j + 1] + 1
                        : Math.max(lcs[i + 1][j], lcs[i][j + 1]);
            }
        }

        List<String> removedBlock = new ArrayList<>();
        List<String> addedBlock = new ArrayList<>();
        int i = 0;
        int j = 0;

        while (i < n || j < m) {
            if (i < n && j < m && before.get(i).equals(after.get(j))) {
                flushBlock(removedBlock, addedBlock, leftRows, rightRows);
                leftRows.add(new Line(Kind.SAME, before.get(i)));
                rightRows.add(new Line(Kind.SAME, after.get(j)));
                i++;
                j++;
            } else if (j >= m || (i < n && lcs[i + 1][j] >= lcs[i][j + 1])) {
                removedBlock.add(before.get(i++));
            } else {
                addedBlock.add(after.get(j++));
            }
        }
        flushBlock(removedBlock, addedBlock, leftRows, rightRows);
    }

    private static void flushBlock(List<String> removed, List<String> added,
                                   List<Line> leftRows, List<Line> rightRows) {
        int rows = Math.max(removed.size(), added.size());
        for (int k = 0; k < rows; k++) {
            if (k < removed.size()) {
                leftRows.add(new Line(Kind.REMOVED, removed.get(k)));
            } else {
                leftRows.add(new Line(Kind.BLANK, ""));
            }
            if (k < added.size()) {
                rightRows.add(new Line(Kind.ADDED, added.get(k)));
            } else {
                rightRows.add(new Line(Kind.BLANK, ""));
            }
        }
        removed.clear();
        added.clear();
    }

    private static void populate(ListView<Line> view, List<Line> rows) {
        view.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        view.setCellFactory(_ -> new DiffCell());
        view.getItems().setAll(rows);

        view.setOnKeyPressed(event -> {
            if (COPY_SHORTCUT.match(event)) {
                copySelection(view);
                event.consume();
            }
        });

        MenuItem copyItem = new MenuItem("Copy");
        copyItem.setAccelerator(COPY_SHORTCUT);
        copyItem.setOnAction(_ -> copySelection(view));
        copyItem.disableProperty().bind(Bindings.isEmpty(view.getSelectionModel().getSelectedIndices()));
        view.setContextMenu(new ContextMenu(copyItem));
    }

    /**
     * Copies the selected lines to the system clipboard in display order (top to bottom),
     * regardless of the order in which they were selected. Blank alignment placeholders are skipped.
     */
    private static void copySelection(ListView<Line> view) {
        List<Integer> indices = new ArrayList<>(view.getSelectionModel().getSelectedIndices());
        if (indices.isEmpty()) {
            return;
        }
        Collections.sort(indices);

        StringBuilder text = new StringBuilder();
        boolean first = true;
        for (int index : indices) {
            Line line = view.getItems().get(index);
            if (line.kind() == Kind.BLANK) {
                continue;
            }
            if (!first) {
                text.append(System.lineSeparator());
            }
            text.append(line.text());
            first = false;
        }

        ClipboardContent content = new ClipboardContent();
        content.putString(text.toString());
        Clipboard.getSystemClipboard().setContent(content);
    }

    /**
     * Cell that tags diff rows with a style class. Colours and the selected state
     * are defined in the theme stylesheet.
     */
    private static final class DiffCell extends ListCell<Line> {
        @Override
        protected void updateItem(Line item, boolean empty) {
            super.updateItem(item, empty);
            getStyleClass().removeAll("diff-added", "diff-removed", "diff-blank");
            setStyle(FONT_STYLE);

            if (empty || item == null) {
                setText(null);
                return;
            }

            setText(item.text().isEmpty() ? " " : item.text());
            switch (item.kind()) {
                case ADDED -> getStyleClass().add("diff-added");
                case REMOVED -> getStyleClass().add("diff-removed");
                case BLANK -> getStyleClass().add("diff-blank");
                case SAME -> { }
            }
        }
    }
}
