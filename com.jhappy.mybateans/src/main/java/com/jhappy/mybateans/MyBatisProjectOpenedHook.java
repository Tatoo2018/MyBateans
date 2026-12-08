package com.jhappy.mybateans;

import java.util.Set;
import org.netbeans.api.project.Project;
import org.netbeans.spi.project.ProjectServiceProvider;
import org.netbeans.spi.project.ui.ProjectOpenedHook;
import org.openide.filesystems.FileObject;

@ProjectServiceProvider(
    service = ProjectOpenedHook.class,
    projectType = {
        "org-netbeans-modules-java-j2seproject",
        "org-netbeans-modules-web-project",
        "org-netbeans-modules-maven"
    }
)
public class MyBatisProjectOpenedHook extends ProjectOpenedHook {

    private final Project project;

    public MyBatisProjectOpenedHook(Project project) {
        this.project = project;
    }

    @Override
    protected void projectOpened() {

        // MyBatisプロジェクトの場合
        if (MyBatisConfigWatcher.isMyBatisProject(project)) {
            MyBatisConfigWatcher.watchProjectRoots(project);
            Set<FileObject> configs = MyBatisConfigWatcher.getRegisteredConfigs(project);
            FileObject first = configs.isEmpty() ? null : configs.iterator().next();
            MyBatisConfigWatcher.restart(project, first);
        }
    }

    @Override
    protected void projectClosed() {
        System.out.println(
            "[MyBatis] Project closed: " + project.getProjectDirectory()
        );
        MyBatisIssueManager.clearByProject(project);

        MyBatisConfigWatcher.onProjectClosed(project);
    }
}