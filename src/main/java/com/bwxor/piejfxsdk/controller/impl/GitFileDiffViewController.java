package com.bwxor.piejfxsdk.controller.impl;

import com.bwxor.piejfxsdk.controller.MovableViewController;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Stage;

import java.util.ArrayList;
import java.util.List;

public class GitFileDiffViewController extends MovableViewController {

    private static final String FONT_STYLE = "-fx-font-family: 'Consolas', 'Menlo', monospace;";
    private static final String REMOVED_STYLE = "-fx-background-color: #5c1f24; -fx-text-fill: #ffb4b4;";
    private static final String ADDED_STYLE = "-fx-background-color: #1d4a2c; -fx-text-fill: #b4ffc8;";
    private static final String BLANK_STYLE = "-fx-background-color: #2a2a2a;";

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
        view.setCellFactory(_ -> new ListCell<>() {
            @Override
            protected void updateItem(Line item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle(FONT_STYLE);
                    return;
                }
                setText(item.text().isEmpty() ? " " : item.text());
                String colour = switch (item.kind()) {
                    case ADDED -> ADDED_STYLE;
                    case REMOVED -> REMOVED_STYLE;
                    case BLANK -> BLANK_STYLE;
                    case SAME -> "";
                };
                setStyle(FONT_STYLE + colour);
            }
        });
        view.getItems().setAll(rows);
    }
}
