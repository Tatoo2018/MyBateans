package com.jhappy.mybateans;

import com.jhappy.mybateans.indexing.MyBatisIndexer;
import com.jhappy.mybateans.util.NbUtil;
import com.jhappy.mybateans.validators.MyBatisValidator;
import com.jhappy.mybateans.validators.ValidationIssue;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.netbeans.api.project.FileOwnerQuery;
import org.netbeans.api.project.Project;
import org.netbeans.modules.parsing.api.ParserManager;
import org.netbeans.modules.parsing.api.ResultIterator;
import org.netbeans.modules.parsing.api.Source;
import org.netbeans.modules.parsing.api.UserTask;
import org.netbeans.modules.parsing.api.indexing.IndexingManager;
import org.netbeans.modules.parsing.spi.ParseException;
import org.netbeans.modules.parsing.spi.Parser;
import org.openide.filesystems.FileAttributeEvent;
import org.openide.filesystems.FileChangeAdapter;
import org.openide.filesystems.FileEvent;
import org.openide.filesystems.FileObject;
import org.openide.filesystems.FileRenameEvent;
import org.openide.filesystems.FileUtil;
import org.openide.util.Exceptions;
import org.openide.util.RequestProcessor;

public class MyBatisConfigWatcher {

    private static final RequestProcessor RP
            = new RequestProcessor(MyBatisConfigWatcher.class.getName(), 2, true);

    private static final Set<FileObject> WATCHED_ROOTS = ConcurrentHashMap.newKeySet();
    // 手動で明示登録された mybatis-config.xml 一覧（プロジェクト単位）
    private static final ConcurrentHashMap<Project, Set<FileObject>> REGISTERED_CONFIGS
            = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Project, RequestProcessor.Task> ACTIVE_TASKS
            = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<FileObject, RequestProcessor.Task> MAPPER_TASKS
            = new ConcurrentHashMap<>();

    private static final ConcurrentHashMap<Project, Set<java.io.File>> WATCHED_FILES_BY_PROJECT
            = new ConcurrentHashMap<>();

    private static final FileChangeAdapter LISTENER = new FileChangeAdapter() {
        @Override
        public void fileDataCreated(FileEvent fe) {
            onFileEvent(fe.getFile(), false);
        }

        @Override
        public void fileChanged(FileEvent fe) {
            onFileEvent(fe.getFile(), true);
        }

        @Override
        public void fileRenamed(FileRenameEvent fe) {
            FileObject file = fe.getFile();
            if (file != null && file.getParent() != null && fe.getName() != null && fe.getExt() != null) {
                String oldName = fe.getExt().isEmpty()
                        ? fe.getName()
                        : fe.getName() + "." + fe.getExt();
                String oldPath = file.getParent().getPath() + "/" + oldName;
                MyBatisIssueManager.removeByPath(oldPath);
            }
            onFileEvent(file, true);
        }

        @Override
        public void fileDeleted(FileEvent fe) {
            FileObject deleted = fe.getFile();
            cancelMapperTask(deleted);
            MyBatisIssueManager.remove(deleted);
            if (deleted != null) {
                MyBatisIssueManager.removeByPath(deleted.getPath());
            }

            Project project = (deleted != null) ? FileOwnerQuery.getOwner(deleted) : null;
            if (project != null) {
                Set<FileObject> configs = REGISTERED_CONFIGS.get(project);
                if (configs != null && configs.remove(deleted)) {
                    if (!isMyBatisProject(project)) {
                        cleanupInactiveProject(project, true);
                    } else {
                        restart(project, deleted);
                    }
                }
            }
        }

        @Override
        public void fileAttributeChanged(FileAttributeEvent fe) {
            // 属性変更のみでは再起動しない
        }
    };

    /**
     * 設定ファイルを明示登録し、対象プロジェクトの監視と走査を開始する。
     */
    public static void registerConfig(FileObject configFo) {
        if (configFo == null) {
            return;
        }
        Project project = FileOwnerQuery.getOwner(configFo);
        registerMyBatisConfigXml(project, configFo);
    }

    /**
     * MyBatisの設定xmlファイルを登録
     */
    public static void registerMyBatisConfigXml(Project project, FileObject configFo) {
        if (project == null || configFo == null) {
            return;
        }
        watchProjectRoots(project);

        Set<FileObject> configs = REGISTERED_CONFIGS.computeIfAbsent(
                project, p -> ConcurrentHashMap.newKeySet());
        configs.add(configFo);
        restart(project, configFo);
    }

    /**
     * 登録済みの設定ファイルを解除し、残りがなければ監視解除・Issue削除・再インデックスを行う。
     */
    public static void unregisterMyBatisConfigXml(Project project, FileObject configFo) {
        if (project == null || configFo == null) {
            return;
        }
        Set<FileObject> configs = REGISTERED_CONFIGS.get(project);
        if (configs != null) {
            configs.remove(configFo);
            if (configs.isEmpty()) {
                REGISTERED_CONFIGS.remove(project);
            }
        }

        if (!isMyBatisProject(project)) {
            cleanupInactiveProject(project, true);
            return;
        }

        restart(project, configFo);
    }

    /**
     * プロジェクトに紐づく手動登録をすべて解除する。
     */
    public static void clearConfigs(Project project) {
        if (project == null) {
            return;
        }
        REGISTERED_CONFIGS.remove(project);
        cleanupInactiveProject(project, true);
    }

    /**
     * MyBatisの設定xmlファイル有無によって projectがMyBatisを使っているか否かを判定
     */
    public static boolean isMyBatisProject(Project project) {
        if (project == null) {
            return false;
        }
        Set<FileObject> configs = REGISTERED_CONFIGS.get(project);
        if (configs == null || configs.isEmpty()) {
            return false;
        }
        configs.removeIf(fo -> fo == null || !fo.isValid() || !fo.isData());
        if (configs.isEmpty()) {
            REGISTERED_CONFIGS.remove(project);
            return false;
        }
        return true;
    }

    public static Set<FileObject> getRegisteredConfigs(Project project) {
        if (project == null) {
            return Set.of();
        }
        Set<FileObject> configs = REGISTERED_CONFIGS.get(project);
        if (configs == null || configs.isEmpty()) {
            return Set.of();
        }
        return Collections.unmodifiableSet(configs);
    }

    public static void watchProjectRoots(Project project) {
        if (project == null) {
            return;
        }
        List<FileObject> roots = NbUtil.getRootsForSearch(project);
        if (roots == null) {
            return;
        }

        Set<java.io.File> projectFiles = WATCHED_FILES_BY_PROJECT.computeIfAbsent(
                project, p -> ConcurrentHashMap.newKeySet());

        for (FileObject root : roots) {
            if (root != null && root.isValid()) {
                WATCHED_ROOTS.add(root);
                java.io.File rootFile = FileUtil.toFile(root);
                if (rootFile != null && projectFiles.add(rootFile)) {
                    FileUtil.addRecursiveListener(LISTENER, rootFile);
                }
            }
        }
    }

    public static void unwatchProjectRoots(Project project) {
        if (project == null) {
            return;
        }
        Set<java.io.File> projectFiles = WATCHED_FILES_BY_PROJECT.remove(project);
        if (projectFiles != null) {
            for (java.io.File rootFile : projectFiles) {
                if (rootFile != null) {
                    FileUtil.removeRecursiveListener(LISTENER, rootFile);
                }
            }
        }
        List<FileObject> roots = NbUtil.getRootsForSearch(project);
        if (roots != null) {
            WATCHED_ROOTS.removeAll(roots);
        }
    }

    /**
     * プロジェクトの検索対象ルートに対してインデックス再生成を実行する。
     */
    public static void refreshIndex(Project project) {
        if (project == null) {
            return;
        }
        List<FileObject> roots = NbUtil.getRootsForSearch(project);
        if (roots == null || roots.isEmpty()) {
            return;
        }

        for (FileObject root : roots) {
            if (root != null && root.isValid()) {
                try {
                    IndexingManager.getDefault().refreshIndexAndWait(
                            root.toURL(), null, true, false);
                } catch (Exception ex) {
                    Exceptions.printStackTrace(ex);
                }
            }
        }
    }

    /**
     * バックグラウンドスレッドでプロジェクトのインデックス再生成を実行する。
     */
    public static void requestRefreshIndex(Project project) {
        if (project == null) {
            return;
        }
        RP.post(() -> refreshIndex(project));
    }

    private static void cleanupInactiveProject(Project project, boolean refreshIndexAfter) {
        RequestProcessor.Task active = ACTIVE_TASKS.remove(project);
        if (active != null) {
            active.cancel();
        }
        unwatchProjectRoots(project);
        MyBatisIssueManager.clearByProject(project);
        if (refreshIndexAfter) {
            requestRefreshIndex(project);
        }
    }

    private static void onFileEvent(FileObject fo, boolean isModification) {
        if (fo == null || !fo.isValid() || !fo.isData()) {
            cancelMapperTask(fo);
            MyBatisIssueManager.remove(fo);
            if (fo != null) {
                MyBatisIssueManager.removeByPath(fo.getPath());
            }
            return;
        }

        if (!"xml".equalsIgnoreCase(fo.getExt())) {
            cancelMapperTask(fo);
            MyBatisIssueManager.remove(fo);
            MyBatisIssueManager.removeByPath(fo.getPath());
            return;
        }

        Project project = FileOwnerQuery.getOwner(fo);
        if (project == null) {
            return;
        }

        watchProjectRoots(project);

        // 手動登録された config 自体の変更ならプロジェクト全体を起点に再走査
        Set<FileObject> registered = REGISTERED_CONFIGS.get(project);
        boolean isRegisteredConfig = registered != null && registered.contains(fo);
        if (isRegisteredConfig && isModification) {
            restart(project, fo);
            return;
        }

        // 登録済み config がないプロジェクトは走査しない
        if (!isMyBatisProject(project)) {
            cancelMapperTask(fo);
            MyBatisIssueManager.remove(fo);
            MyBatisIssueManager.removeByPath(fo.getPath());
            return;
        }

        if (MyBatisIndexer.isRegisteredMapperXml(fo)) {
            scheduleMapperReparse(fo);
        } else {
            cancelMapperTask(fo);
            MyBatisIssueManager.remove(fo);
            MyBatisIssueManager.removeByPath(fo.getPath());
        }
    }

    /**
     * 登録済み mapper.xml 単体の再検証をデバウンスしてスケジュールする。
     */
    public static void scheduleMapperReparse(FileObject mapperFo) {
        if (mapperFo == null) {
            return;
        }
        Project project = FileOwnerQuery.getOwner(mapperFo);
        if (!mapperFo.isValid() || !isMyBatisProject(project) || !MyBatisIndexer.isRegisteredMapperXml(mapperFo)) {
            cancelMapperTask(mapperFo);
            MyBatisIssueManager.remove(mapperFo);
            MyBatisIssueManager.removeByPath(mapperFo.getPath());
            return;
        }

        RequestProcessor.Task existing = MAPPER_TASKS.get(mapperFo);
        if (existing != null) {
            existing.cancel();
        }

        RequestProcessor.Task task = RP.create(() -> {
            try {
                Project currentProject = FileOwnerQuery.getOwner(mapperFo);
                if (!mapperFo.isValid() || !isMyBatisProject(currentProject) || !MyBatisIndexer.isRegisteredMapperXml(mapperFo)) {
                    MyBatisIssueManager.remove(mapperFo);
                    MyBatisIssueManager.removeByPath(mapperFo.getPath());
                    return;
                }
                reparseMapperXml(mapperFo);
            } finally {
                MAPPER_TASKS.remove(mapperFo);
            }
        });
        MAPPER_TASKS.put(mapperFo, task);
        task.schedule(200);
    }

    private static void cancelMapperTask(FileObject fo) {
        if (fo == null) {
            return;
        }
        RequestProcessor.Task task = MAPPER_TASKS.remove(fo);
        if (task != null) {
            task.cancel();
        }
    }

    /**
     * 既存のタスクをキャンセル／リセットして、最初からやり直す（再度開始）。
     */
    public static void restart(Project project, FileObject triggeredConfig) {
        if (project == null) {
            return;
        }

        RequestProcessor.Task existing = ACTIVE_TASKS.get(project);
        if (existing != null) {
            existing.cancel();
        }

        RequestProcessor.Task newTask = RP.create(() -> run(project));
        ACTIVE_TASKS.put(project, newTask);

        // 少し待って連続保存・連続編集をまとめてから開始
        newTask.schedule(250);
    }

    private static void run(Project project) {
        if (project == null) {
            return;
        }

        if (!isMyBatisProject(project)) {
            return;
        }

        List<FileObject> roots = NbUtil.getRootsForSearch(project);
        if (roots == null || roots.isEmpty()) {
            return;
        }

        refreshIndex(project);

        // 2. プロジェクト内の XML を再評価
        Set<FileObject> xmlFiles = new HashSet<>();
        for (FileObject root : roots) {
            if (root != null && root.isValid()) {
                collectAllXml(root, xmlFiles);
            }
        }

        for (FileObject xmlFile : xmlFiles) {
            if (xmlFile != null && xmlFile.isValid() && MyBatisIndexer.isRegisteredMapperXml(xmlFile)) {
                reparseMapperXml(xmlFile);
            } else {
                cancelMapperTask(xmlFile);
                MyBatisIssueManager.remove(xmlFile);
                if (xmlFile != null) {
                    MyBatisIssueManager.removeByPath(xmlFile.getPath());
                }
            }
        }
    }

    private static void collectAllXml(FileObject root, Set<FileObject> out) {
        if (root == null || !root.isValid()) {
            return;
        }
        if (root.isData()) {
            if ("xml".equalsIgnoreCase(root.getExt())) {
                out.add(root);
            }
            return;
        }
        for (FileObject child : root.getChildren()) {
            collectAllXml(child, out);
        }
    }

    private static void reparseMapperXml(FileObject mapperFo) {
        if (mapperFo == null || !mapperFo.isValid()) {
            return;
        }
        try {
            Source source = Source.create(mapperFo);
            if (source == null) {
                return;
            }

            ParserManager.parse(
                    List.of(source),
                    new UserTask() {
                @Override
                public void run(ResultIterator resultIterator) throws Exception {
                    Parser.Result result = resultIterator.getParserResult();
                    List<ValidationIssue> issues = MyBatisValidator.validate(result);
                    MyBatisIssueManager.update(mapperFo, issues);
                }
            });
        } catch (ParseException ex) {
            Exceptions.printStackTrace(ex);
        }
    }

    public static void onProjectClosed(Project project) {
        if (project == null) {
            return;
        }
        cleanupInactiveProject(project, false);
    }
}