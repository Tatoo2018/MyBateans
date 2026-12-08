package com.jhappy.mybateans.util;

import com.jhappy.mybateans.indexing.TypeAliasesConfig;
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
import org.netbeans.api.java.classpath.ClassPath;
import org.netbeans.api.project.FileOwnerQuery;
import org.netbeans.api.project.Project;
import org.netbeans.modules.parsing.spi.indexing.Indexable;
import org.netbeans.modules.parsing.spi.indexing.support.IndexDocument;
import org.netbeans.modules.parsing.spi.indexing.support.IndexingSupport;
import org.openide.util.Lookup;

/**
 * NetBeans関連のユーティリティ
 *
 * @author th
 */
public class NbUtil {

    /**
     *
     */
    private static final Logger LOG = Logger.getLogger(NbUtil.class.getName());

    private static final String KEY_TYPE_ALIAS_ALIAS = "typeAliases_typeAlias_alias";
    private static final String KEY_TYPE_ALIAS_ALIAS_OFFSET = KEY_TYPE_ALIAS_ALIAS + "_offset";
    private static final String KEY_TYPE_ALIAS_TYPE = "typeAliases_typeAlias_type";
    private static final String KEY_TYPE_ALIAS_TYPE_OFFSET = KEY_TYPE_ALIAS_TYPE + "_offset";

    private static final String KEY_TYPE_ALIAS_PACKAGE_NAME = "typeAliases_package_name";
    private static final String KEY_TYPE_ALIAS_PACKAGE_NAME_OFFSET = KEY_TYPE_ALIAS_PACKAGE_NAME + "_offset";

    public static void addTypeAliases(
            IndexingSupport support,
            Indexable indexable,
            TypeAliasesConfig config
    ) {
        if (support == null || indexable == null || config == null) {
            return;
        }

        for (TypeAliasesConfig.AliasEntry entry : config.getAliases()) {
            if (entry == null) {
                continue;
            }
            boolean hasAlias = entry.getAlias() != null && !entry.getAlias().isBlank();
            boolean hasType = entry.getType() != null && !entry.getType().isBlank();
            if (!hasAlias && !hasType) {
                continue;
            }

            IndexDocument doc = support.createDocument(indexable);
            if (hasAlias) {
                doc.addPair(KEY_TYPE_ALIAS_ALIAS, entry.getAlias(), true, true);
                doc.addPair(KEY_TYPE_ALIAS_ALIAS_OFFSET, String.valueOf(entry.getAliasOffset()), true, true);
            }
            if (hasType) {
                doc.addPair(KEY_TYPE_ALIAS_TYPE, entry.getType(), true, true);
                doc.addPair(KEY_TYPE_ALIAS_TYPE_OFFSET, String.valueOf(entry.getTypeOffset()), true, true);
            }
            support.addDocument(doc);
        }

        for (TypeAliasesConfig.PackageEntry pkg : config.getPackages()) {
            if (pkg == null || pkg.getName() == null || pkg.getName().isBlank()) {
                continue;
            }

            IndexDocument doc = support.createDocument(indexable);
            doc.addPair(KEY_TYPE_ALIAS_PACKAGE_NAME, pkg.getName(), true, true);
            doc.addPair(KEY_TYPE_ALIAS_PACKAGE_NAME_OFFSET, String.valueOf(pkg.getNameOffset()), true, true);
            support.addDocument(doc);
        }
    }

    /**
     *
     * @param project
     */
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

        Lookup.Result<Object> result = project.getLookup().lookupResult(Object.class);
        sb.append("\n  Lookup.Result count=").append(result.allItems().size());

        LOG.log(Level.INFO, sb.toString());
    }

    /**
     * fileObjectが所属するProjectを取得
     *
     * @param fileObject
     * @return
     */
    public static Project getProject(FileObject fileObject) {
        Project project = FileOwnerQuery.getOwner(fileObject);
        return project;
    }

    /**
     * src/main/java/ src/main/test src/resources などのルートを取得します。 mavenの構成を想定
     *
     * @param project
     * @return
     */
    public static List<FileObject> getRootsForSearch(Project project) {

        Sources sources = ProjectUtils.getSources(project);

        List<FileObject> rootList = new ArrayList<>();

        //Java ex) src/main/java, src/main/test 
        for (SourceGroup g : sources.getSourceGroups(JavaProjectConstants.SOURCES_TYPE_JAVA)) {
            FileObject root = g.getRootFolder();
            String path = root.getPath();
            rootList.add(root);
        }

        // Resources（Maven）　　ex) src/main/resources
        for (SourceGroup g : sources.getSourceGroups("resources")) {
            FileObject root = g.getRootFolder();
            String path = root.getPath();
            rootList.add(root);
        }

        // Generic
        ///プロジェクトルートが取得され、ビルド成果物のtargetなどもすべてふくまれるので除外
//        for (SourceGroup g : sources.getSourceGroups(Sources.TYPE_GENERIC)) {
//            roots.add(g.getRootFolder());
//        }
        
        return rootList;
    }

    /**
     * 
     * @param fo
     * @param fqn
     * @return 
     */
    public static boolean existsJavaType(FileObject fo, String fqn) {
        if (fo == null || fqn == null || fqn.isBlank()) {
            return false;
        }
        try {
            ClassPath cp = ClassPath.getClassPath(fo, ClassPath.SOURCE);
            if (cp == null) {
                return false;
            }

            String relPath = fqn.replace('.', '/') + ".java";
            if (cp.findResource(relPath) != null) {
                return true;
            }

            ClassPath compileCp = ClassPath.getClassPath(fo, ClassPath.COMPILE);
            if (compileCp != null) {
                return compileCp.findResource(fqn.replace('.', '/') + ".class") != null;
            }
        } catch (Exception ignored) {
        }
        return false;
    }

}
