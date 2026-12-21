package com.bwxor.piejfxsdk.factory;

import com.bwxor.piejfxsdk.service.GitWorkingDiffService;
import com.bwxor.piejfxsdk.state.ServiceState;
import com.bwxor.piejfxsdk.state.UIState;
import javafx.beans.binding.Bindings;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;

public class ListViewContextMenuFactory {
    public static ContextMenu createStagedListViewContextMenu() {
        ServiceState serviceState = ServiceState.instance;
        UIState uiState = UIState.instance;

        var contextMenu = new ContextMenu();

        var stageMenuItem = new MenuItem("Remove from staging area");
        stageMenuItem.setOnAction(_ -> {
            var selectedItems = uiState.getStagedListView().getSelectionModel().getSelectedItems();

            if (!selectedItems.isEmpty()) {
                selectedItems.forEach(
                        f -> serviceState.getGitService().removeFileFromStagingArea((String)f)
                );
            }
        });
        contextMenu.getItems().add(stageMenuItem);

        var diffMenuItem = new MenuItem("Show Diff");
        diffMenuItem.setOnAction(_ -> {
            var selectedItem = uiState.getStagedListView().getSelectionModel().getSelectedItem();
            if (selectedItem != null) {
                new GitWorkingDiffService().showDiffAgainstHead((String) selectedItem, true);
            }
        });
        diffMenuItem.disableProperty().bind(
                Bindings.size(uiState.getStagedListView().getSelectionModel().getSelectedItems()).isNotEqualTo(1)
        );
        contextMenu.getItems().add(diffMenuItem);

        var rollbackMenuItem = new MenuItem("Rollback");
        rollbackMenuItem.setOnAction(_ -> {
            var selectedItems = uiState.getStagedListView().getSelectionModel().getSelectedItems();

            if (!selectedItems.isEmpty()) {
                serviceState.getGitService().rollbackFromStaged(selectedItems);
            }
        });
        contextMenu.getItems().add(rollbackMenuItem);

        return contextMenu;
    }

    public static ContextMenu createUnstagedListViewContextMenu() {
        ServiceState serviceState = ServiceState.instance;
        UIState uiState = UIState.instance;

        var contextMenu = new ContextMenu();

        var unstageMenuItem = new MenuItem("Add to staging area");
        unstageMenuItem.setOnAction(_ -> {
            var selectedItems = uiState.getUnstagedListView().getSelectionModel().getSelectedItems();

            if (!selectedItems.isEmpty()) {
                selectedItems.forEach(
                        f -> serviceState.getGitService().addFileToStagingArea((String)f)
                );
            }
        });
        contextMenu.getItems().add(unstageMenuItem);

        var diffMenuItem = new MenuItem("Show Diff");
        diffMenuItem.setOnAction(_ -> {
            var selectedItem = uiState.getUnstagedListView().getSelectionModel().getSelectedItem();
            if (selectedItem != null) {
                new GitWorkingDiffService().showDiffAgainstHead((String) selectedItem, false);
            }
        });
        diffMenuItem.disableProperty().bind(
                Bindings.size(uiState.getUnstagedListView().getSelectionModel().getSelectedItems()).isNotEqualTo(1)
        );
        contextMenu.getItems().add(diffMenuItem);

        var rollbackMenuItem = new MenuItem("Rollback");
        rollbackMenuItem.setOnAction(_ -> {
            var selectedItems = uiState.getUnstagedListView().getSelectionModel().getSelectedItems();

            if (!selectedItems.isEmpty()) {
                serviceState.getGitService().rollbackFromUnstaged(selectedItems);
            }
        });
        contextMenu.getItems().add(rollbackMenuItem);

        return contextMenu;
    }
}
