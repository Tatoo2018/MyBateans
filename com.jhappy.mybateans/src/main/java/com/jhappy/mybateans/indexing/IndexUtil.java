package com.jhappy.mybateans.indexing;

import com.jhappy.mybateans.hyperlink.TargetLocation;
import com.jhappy.mybateans.indexing.MappersConfig;
import com.jhappy.mybateans.indexing.MappersConfig.EntryKind;
import com.jhappy.mybateans.indexing.MappersConfig.MapperEntry;
import com.jhappy.mybateans.util.NbUtil;
import java.io.IOException;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.checkerframework.framework.qual.TargetLocations;
import org.netbeans.api.project.Project;
import org.netbeans.modules.parsing.spi.indexing.Indexable;
import org.netbeans.modules.parsing.spi.indexing.support.IndexDocument;
import org.netbeans.modules.parsing.spi.indexing.support.IndexResult;
import org.netbeans.modules.parsing.spi.indexing.support.IndexingSupport;
import org.netbeans.modules.parsing.spi.indexing.support.QuerySupport;
import org.openide.filesystems.FileObject;
import org.openide.util.Exceptions;

public class IndexUtil {

    public static int version = 15;
    public static String INDEXER_NAME = "MyBatisIndexer15";

    private static final String KEY_TYPE_ALIAS_ALIAS = "typeAliases_typeAlias_alias";
    private static final String KEY_TYPE_ALIAS_ALIAS_OFFSET = KEY_TYPE_ALIAS_ALIAS + "_offset";
    private static final String KEY_TYPE_ALIAS_TYPE = "typeAliases_typeAlias_type";
    private static final String KEY_TYPE_ALIAS_TYPE_OFFSET = KEY_TYPE_ALIAS_TYPE + "_offset";

    private static final String KEY_TYPE_ALIAS_PACKAGE_NAME = "typeAliases_package_name";
    private static final String KEY_TYPE_ALIAS_PACKAGE_NAME_OFFSET = KEY_TYPE_ALIAS_PACKAGE_NAME + "_offset";

    public static final String INDEX_KEY_MAPPER_ID = "mapper_id";
    public static final String INDEX_KEY_MAPPER_ID_OFFSET = INDEX_KEY_MAPPER_ID + "_offset";
    public static final String INDEX_KEY_MAPPER_NAMESPACE = "mapper_namespace";
    public static final String INDEX_KEY_MAPPER_NAMESPACE_OFFSET = INDEX_KEY_MAPPER_NAMESPACE + "_offset";

    /**
     * 
     * @param support
     * @param indexable
     * @param mapperData 
     */
    public static void addMapperData(
            IndexingSupport support,
            Indexable indexable,
            MapperIndexData mapperData
    ) {
        if (support == null || indexable == null || mapperData == null) {
            return;
        }

        String namespace = mapperData.getNamespace();
        int namespaceOffset = mapperData.getNamespaceOffset();

        for (MapperIndexData.StatementEntry stmt : mapperData.getStatements()) {
            if (stmt == null || stmt.getId() == null || stmt.getId().isBlank()) {
                continue;
            }

            IndexDocument doc = support.createDocument(indexable);
            if (namespace != null && !namespace.isBlank()) {
                doc.addPair(INDEX_KEY_MAPPER_NAMESPACE, namespace, true, true);
                doc.addPair(INDEX_KEY_MAPPER_NAMESPACE_OFFSET, String.valueOf(namespaceOffset), true, true);
            }
            doc.addPair(INDEX_KEY_MAPPER_ID, stmt.getId(), true, true);
            doc.addPair(INDEX_KEY_MAPPER_ID_OFFSET, String.valueOf(stmt.getIdOffset()), true, true);
            support.addDocument(doc);
        }
    }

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

    public static void addMyBatisConfigMapperData(IndexingSupport support, Indexable indexable, String kind, String value, int offset, String specifiKey) {

        IndexDocument doc = support.createDocument(indexable);
        doc.addPair("mapper_entry_kind", kind, true, true);
        doc.addPair("mapper_entry_value", value, true, true);
        doc.addPair("mapper_entry_offset", String.valueOf(offset), true, true);
        doc.addPair(specifiKey, value, true, true);
        doc.addPair(specifiKey + "_offset", String.valueOf(offset), true, true);
        support.addDocument(doc);

    }

    public static MappersConfig getMappers(Project project) {
        MappersConfig config = new MappersConfig();
        if (project == null) {
            return config;
        }

        List<FileObject> roots = NbUtil.getRootsForSearch(project);
        if (roots == null || roots.isEmpty()) {
            return config;
        }

        try {
            QuerySupport qs = QuerySupport.forRoots(
                    INDEXER_NAME,
                    version,
                    roots.toArray(new FileObject[0])
            );

            Collection<? extends IndexResult> entries = qs.query(
                    "mapper_entry_kind",
                    "",
                    QuerySupport.Kind.PREFIX,
                    "mapper_entry_kind",
                    "mapper_entry_value",
                    "mapper_entry_offset"
            );

            for (IndexResult r : entries) {
                String kindStr = r.getValue("mapper_entry_kind");
                String value = r.getValue("mapper_entry_value");
                if (kindStr == null || kindStr.isBlank() || value == null || value.isBlank()) {
                    continue;
                }

                EntryKind kind = parseKind(kindStr);
                if (kind == null) {
                    continue;
                }

                int offset = parseOffset(r.getValue("mapper_entry_offset"));
                config.addEntry(new MapperEntry(kind, value, offset));
            }
        } catch (IOException ex) {
            Exceptions.printStackTrace(ex);
        }

        return config;
    }

    private static EntryKind parseKind(String kindStr) {
        return switch (kindStr.trim().toLowerCase(Locale.ROOT)) {
            case "resource" ->
                EntryKind.RESOURCE;
            case "url" ->
                EntryKind.URL;
            case "class" ->
                EntryKind.CLASS;
            case "package" ->
                EntryKind.PACKAGE;
            default ->
                null;
        };
    }

    private static int parseOffset(String offsetStr) {
        if (offsetStr == null || offsetStr.isBlank()) {
            return -1;
        }
        try {
            return Integer.parseInt(offsetStr.trim());
        } catch (NumberFormatException ex) {
            return -1;
        }
    }

    public static Set<String> getTypeAliasesPakages(Project project) {
        Set<String> packages = new HashSet<>();

        if (project == null) {
            return packages;
        }

        List<FileObject> roots = NbUtil.getRootsForSearch(project);

        try {
            QuerySupport qs = QuerySupport.forRoots(
                    IndexUtil.INDEXER_NAME,
                    IndexUtil.version,
                    roots.toArray(new FileObject[0])
            );

            Collection<? extends IndexResult> results
                    = qs.query("typeAliases_package_name", "", QuerySupport.Kind.PREFIX,
                            "typeAliases_package_name");

            for (IndexResult r : results) {
                String pkg = r.getValue("typeAliases_package_name");
                if (pkg != null) {
                    packages.add(pkg);
                }
            }

        } catch (IOException ex) {
            Exceptions.printStackTrace(ex);
        }

        return packages;
    }

    /**
     *
     * @param xmlfile
     * @param alias
     * @return
     */
    public static TargetLocation getAliaseOffset(Project project, String alias) {

        if (project == null) {
            return null;
        }

        List<FileObject> roots = NbUtil.getRootsForSearch(project);

        try {

            QuerySupport querySupport = QuerySupport.forRoots(IndexUtil.INDEXER_NAME, IndexUtil.version, roots.toArray(new FileObject[0]));

            //
            Collection<? extends IndexResult> results;

            results = querySupport.query("typeAliases_typeAlias_alias", alias, QuerySupport.Kind.EXACT, "typeAliases_typeAlias_alias", "typeAliases_typeAlias_alias_offset", "typeAliases_typeAlias_type");

            for (IndexResult r : results) {

                FileObject xmlFile = r.getFile();

                String offsetStr = r.getValue("typeAliases_typeAlias_alias_offset");

                String fqn = r.getValue("typeAliases_typeAlias_type");

                int offset = (offsetStr != null) ? Integer.parseInt(offsetStr) : 0;

                if (xmlFile != null) {
                    return new TargetLocation(xmlFile, offset);
                }

            }

        } catch (IOException ex) {
            Exceptions.printStackTrace(ex);
        }

        return null;
    }
}
