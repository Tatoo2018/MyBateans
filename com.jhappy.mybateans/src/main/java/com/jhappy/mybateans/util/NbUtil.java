package com.jhappy.mybateans.util;

import java.util.ArrayList;
import java.util.List;
import org.netbeans.api.java.project.JavaProjectConstants;
import org.netbeans.api.project.ProjectUtils;
import org.netbeans.api.project.SourceGroup;
import org.netbeans.api.project.Sources;
import org.openide.filesystems.FileObject;
import java.util.Collection;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.netbeans.api.project.Project;
import org.openide.util.Lookup;

/**
 *
 * @author th
 */
public class NbUtil {
    
    private static final Logger LOG = Logger.getLogger(NbUtil.class.getName());
    
    

    public static void dumpProjectInfo(Project project) {
        if (project == null) {
            LOG.info("[MyBatisDebug] Project is null");
            return;
        }

        StringBuilder sb = new StringBuilder();
        sb.append("[MyBatisDebug] Project class=").append(project.getClass().getName());
        sb.append(", dir=").append(project.getProjectDirectory().getPath());
        sb.append("\n  Lookup items:");

        Collection<?> items = project.getLookup().lookupAll(Object.class);
        for (Object item : items) {
            if (item != null) {
                sb.append("\n    - ").append(item.getClass().getName());
            }
        }

        // 必要に応じて Lookup.Template で全エントリを詳細確認する
        Lookup.Result<Object> result = project.getLookup().lookupResult(Object.class);
        sb.append("\n  Lookup.Result count=").append(result.allItems().size());

        LOG.log(Level.INFO, sb.toString());
    }

    public static List<FileObject> getRootsForSearch(Project project) {
        Sources sources = ProjectUtils.getSources(project);
        List<FileObject> roots = new ArrayList<>();
        // Java
        for (SourceGroup g : sources.getSourceGroups(JavaProjectConstants.SOURCES_TYPE_JAVA)) {
            roots.add(g.getRootFolder());
        }
        // Resources（Maven）
        for (SourceGroup g : sources.getSourceGroups("resources")) {
            roots.add(g.getRootFolder());
        }
        // Generic（保険）
        for (SourceGroup g : sources.getSourceGroups(Sources.TYPE_GENERIC)) {
            roots.add(g.getRootFolder());
        }
        return roots;
    }

 
}
