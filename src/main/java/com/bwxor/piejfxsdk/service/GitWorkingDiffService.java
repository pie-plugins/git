package com.bwxor.piejfxsdk.service;

import com.bwxor.piejfxsdk.state.RepositoryState;
import com.bwxor.piejfxsdk.state.ServiceState;
import org.eclipse.jgit.dircache.DirCacheIterator;
import org.eclipse.jgit.lib.ObjectId;
import org.eclipse.jgit.lib.ObjectReader;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.revwalk.RevCommit;
import org.eclipse.jgit.revwalk.RevWalk;
import org.eclipse.jgit.treewalk.AbstractTreeIterator;
import org.eclipse.jgit.treewalk.CanonicalTreeParser;
import org.eclipse.jgit.treewalk.TreeWalk;
import org.eclipse.jgit.treewalk.filter.PathFilter;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * Builds a diff between the latest commit (HEAD) and a file from the staging area or the working tree.
 */
public class GitWorkingDiffService {

    /**
     * @param item   a staging/unstaged list entry such as "✱ src/Foo.java"
     * @param staged true for the staging area list (compares the index), false for the unstaged list
     *               (compares the file on disk)
     */
    public void showDiffAgainstHead(String item, boolean staged) {
        ServiceState serviceState = ServiceState.instance;
        RepositoryState repositoryState = RepositoryState.instance;

        if (repositoryState.getRepo() == null) {
            serviceState.getNotificationService().showNotificationOk("No repository is open.");
            return;
        }

        String path = item.substring(2);

        try {
            Repository repo = repositoryState.getRepo().getRepository();

            String oldLabel;
            String oldContent = "";
            String newLabel;
            String newContent = "";

            try (RevWalk revWalk = new RevWalk(repo);
                 ObjectReader reader = repo.newObjectReader()) {

                ObjectId headId = repo.resolve("HEAD");
                if (headId == null) {
                    oldLabel = "Before (no commits)";
                } else {
                    RevCommit head = revWalk.parseCommit(headId);
                    oldLabel = "Before (" + head.abbreviate(7).name() + ")";
                    byte[] bytes = readBlob(repo, reader, new CanonicalTreeParser(null, reader, head.getTree()), path);
                    if (bytes != null) {
                        oldContent = new String(bytes, StandardCharsets.UTF_8);
                    }
                }

                if (staged) {
                    newLabel = "After (staged)";
                    byte[] bytes = readBlob(repo, reader, new DirCacheIterator(repo.readDirCache()), path);
                    if (bytes != null) {
                        newContent = new String(bytes, StandardCharsets.UTF_8);
                    }
                } else {
                    newLabel = "After (working tree)";
                    File file = new File(repo.getWorkTree(), path);
                    if (file.isFile()) {
                        newContent = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
                    }
                }
            }

            serviceState.getGitFileDiffViewService()
                    .showFileDiffWindow(path, oldLabel, oldContent, newLabel, newContent);

        } catch (Exception e) {
            serviceState.getNotificationService().showNotificationOk("Could not load file diff.");
            e.printStackTrace();
        }
    }

    /**
     * Returns the blob content of the exact file path in the given tree (commit tree or index),
     * or null if the path is not present in that tree.
     */
    private byte[] readBlob(Repository repo, ObjectReader reader, AbstractTreeIterator tree, String path)
            throws IOException {
        try (TreeWalk treeWalk = new TreeWalk(reader)) {
            treeWalk.addTree(tree);
            treeWalk.setRecursive(true);
            treeWalk.setFilter(PathFilter.create(path));
            if (!treeWalk.next()) {
                return null;
            }
            return repo.open(treeWalk.getObjectId(0)).getBytes();
        }
    }
}
