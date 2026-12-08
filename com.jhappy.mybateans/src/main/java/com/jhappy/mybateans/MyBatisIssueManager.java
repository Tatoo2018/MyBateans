package com.jhappy.mybateans;

import com.jhappy.mybateans.ui.MyBatisIssuesTopComponent;
import com.jhappy.mybateans.validators.ValidationIssue;
import java.awt.EventQueue;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.netbeans.api.project.FileOwnerQuery;
import org.netbeans.api.project.Project;
import org.openide.filesystems.FileObject;
import org.openide.windows.TopComponent;
import org.openide.windows.WindowManager;

public final class MyBatisIssueManager {

    private static final String ISSUES_TOP_COMPONENT_ID = "MyBatisIssuesTopComponent";

    // キーは正規化済みのファイルパス（FileObject の同一性変化に強くするため）
    private static final Map<String, FileIssues> ISSUES_BY_PATH = new LinkedHashMap<>();

    private MyBatisIssueManager() {
    }

    public record FileIssues(
            Project project,
            String filePath,
            String fileName,
            FileObject fileObject,
            List<ValidationIssue> issues
    ) {
        public FileIssues {
            issues = (issues == null) ? List.of() : List.copyOf(issues);
        }
    }

    public record IssueEntry(
            Project project,
            String filePath,
            String fileName,
            FileObject fileObject,
            ValidationIssue issue
    ) {}

    /**
- 対象ファイルの検証結果を更新する。issues が空または null の場合は一覧から削除する。
     */
    public static synchronized void update(FileObject file, List<ValidationIssue> issues) {
        if (file == null) {
            return;
        }
        String path = normalizePath(file.getPath());
        if (path == null || path.isEmpty()) {
            return;
        }

        if (issues == null || issues.isEmpty()) {
            if (ISSUES_BY_PATH.remove(path) != null) {
                notifyUiAsync();
            }
            return;
        }

        Project project = FileOwnerQuery.getOwner(file);
        FileIssues entry = new FileIssues(
                project,
                path,
                file.getNameExt(),
                file,
                issues
        );
        ISSUES_BY_PATH.put(path, entry);
        notifyUiAsync();
    }

    /**
- FileObject 指定で対象ファイルの検証結果を削除する。
     */
    public static synchronized void remove(FileObject file) {
        if (file == null) {
            return;
        }
        removeByPath(file.getPath());
    }

    /**
- ファイルパス指定で対象ファイルの検証結果を削除する。
     */
    public static synchronized void removeByPath(String path) {
        String normalized = normalizePath(path);
        if (normalized == null || normalized.isEmpty()) {
            return;
        }
        if (ISSUES_BY_PATH.remove(normalized) != null) {
            notifyUiAsync();
        }
    }

    /**
- 配下パスに一致する検証結果をまとめて削除する（ディレクトリ削除・ルート整理用）。
     */
    public static synchronized void removeUnderPrefix(String dirPath) {
        String normalized = normalizePath(dirPath);
        if (normalized == null || normalized.isEmpty()) {
            return;
        }
        String prefix = normalized.endsWith("/") ? normalized : normalized + "/";
        boolean removed = ISSUES_BY_PATH.keySet().removeIf(
                k -> k.equals(normalized) || k.startsWith(prefix)
        );
        if (removed) {
            notifyUiAsync();
        }
    }

    /**
- 指定プロジェクトに紐づく検証結果をまとめて削除する。
     */
    public static synchronized void clearByProject(Project project) {
        if (project == null || ISSUES_BY_PATH.isEmpty()) {
            return;
        }
        boolean removed = ISSUES_BY_PATH.entrySet().removeIf(
                entry -> Objects.equals(entry.getValue().project(), project)
        );
        if (removed) {
            notifyUiAsync();
        }
    }

    /**
- 全ファイル分のエラーをフラットな一覧スナップショットとして取得する。
     */
    public static synchronized List<IssueEntry> getAllIssues() {
        if (ISSUES_BY_PATH.isEmpty()) {
            return List.of();
        }
        List<IssueEntry> result = new ArrayList<>();
        for (FileIssues fi : ISSUES_BY_PATH.values()) {
            for (ValidationIssue issue : fi.issues()) {
                result.add(new IssueEntry(
                        fi.project(),
                        fi.filePath(),
                        fi.fileName(),
                        fi.fileObject(),
                        issue
                ));
            }
        }
        return Collections.unmodifiableList(result);
    }

    /**
- 保持中の全エラーをクリアする。
     */
    public static synchronized void clearAll() {
        if (!ISSUES_BY_PATH.isEmpty()) {
            ISSUES_BY_PATH.clear();
            notifyUiAsync();
        }
    }

    private static void notifyUiAsync() {
        final List<IssueEntry> snapshot = getAllIssues();
        EventQueue.invokeLater(() -> {
            TopComponent tc = WindowManager.getDefault().findTopComponent(ISSUES_TOP_COMPONENT_ID);
            if (tc instanceof MyBatisIssuesTopComponent issuesTc) {
                issuesTc.setIssueEntries(snapshot);
            }
        });
    }

    private static String normalizePath(String rawPath) {
        if (rawPath == null) {
            return null;
        }
        return rawPath.replace('\\', '/');
    }
}