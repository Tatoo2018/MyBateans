package com.jhappy.mybateans.indexing;

import com.jhappy.mybateans.hyperlink.TargetLocation;
import com.jhappy.mybateans.indexing.MappersConfig.EntryKind;
import com.jhappy.mybateans.indexing.MappersConfig.MapperEntry;
import com.jhappy.mybateans.util.NbUtil;
import java.io.IOException;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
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

    //MyBatis設定xmlファイルのmappersタグの内容
    private static final String KEY_MAPPER_ENTRY_KIND = "mapper_entry_kind";
    private static final String KEY_MAPPER_ENTRY_VALUE = "mapper_entry_value";
    private static final String KEY_MAPPER_ENTRY_OFFSET = "mapper_entry_offset";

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

    /**
     *
     * @param support
     * @param indexable
     * @param config
     */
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
     * @param support
     * @param indexable
     * @param kind
     * @param value
     * @param offset
     * @param specifiKey
     */
    public static void addMyBatisConfigMapperData(IndexingSupport support, Indexable indexable, String kind, String value, int offset/**, String specifiKey*/) {

        IndexDocument doc = support.createDocument(indexable);
        doc.addPair(KEY_MAPPER_ENTRY_KIND, kind, true, true);
        doc.addPair(KEY_MAPPER_ENTRY_VALUE, value, true, true);
        doc.addPair(KEY_MAPPER_ENTRY_OFFSET, String.valueOf(offset), true, true);
     //   doc.addPair(specifiKey, value, true, true);
      //  doc.addPair(specifiKey + "_offset", String.valueOf(offset), true, true);
        support.addDocument(doc);

    }

    /**
     *
     * @param project
     * @return
     */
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
                    KEY_MAPPER_ENTRY_KIND,
                    "",
                    QuerySupport.Kind.PREFIX,
                    KEY_MAPPER_ENTRY_KIND,
                    KEY_MAPPER_ENTRY_VALUE,
                    KEY_MAPPER_ENTRY_OFFSET
            );

            for (IndexResult r : entries) {
                String kindStr = r.getValue(KEY_MAPPER_ENTRY_KIND);
                String value = r.getValue(KEY_MAPPER_ENTRY_VALUE);
                if (kindStr == null || kindStr.isBlank() || value == null || value.isBlank()) {
                    continue;
                }

                EntryKind kind = parseKind(kindStr);
                if (kind == null) {
                    continue;
                }

                int offset = parseOffset(r.getValue(KEY_MAPPER_ENTRY_OFFSET));
                config.addEntry(new MapperEntry(kind, value, offset));
            }
        } catch (IOException ex) {
            Exceptions.printStackTrace(ex);
        }

        return config;
    }

    /**
     *
     * @param kindStr
     * @return
     */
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

    /**
     *
     * @param offsetStr
     * @return
     */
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

    /**
     *
     * @param project
     * @return
     */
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
                    = qs.query(KEY_TYPE_ALIAS_PACKAGE_NAME, "", QuerySupport.Kind.PREFIX,
                            KEY_TYPE_ALIAS_PACKAGE_NAME);

            for (IndexResult r : results) {
                String pkg = r.getValue(KEY_TYPE_ALIAS_PACKAGE_NAME);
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

            results = querySupport.query(KEY_TYPE_ALIAS_ALIAS, alias, QuerySupport.Kind.EXACT, KEY_TYPE_ALIAS_ALIAS, KEY_TYPE_ALIAS_ALIAS_OFFSET, KEY_TYPE_ALIAS_TYPE);

            for (IndexResult r : results) {

                FileObject xmlFile = r.getFile();

                String offsetStr = r.getValue(KEY_TYPE_ALIAS_ALIAS_OFFSET);

                String fqn = r.getValue(KEY_TYPE_ALIAS_TYPE);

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

    /**
     *
     * @param project
     * @param namespace
     * @return
     * @throws IOException
     */
    public static Collection<? extends IndexResult> findMapperData(Project project, String namespace) throws IOException {

        List<FileObject> roots = NbUtil.getRootsForSearch(project);

        QuerySupport querySupport = QuerySupport.forRoots(IndexUtil.INDEXER_NAME, IndexUtil.version, roots.toArray(new FileObject[0]));

        Collection<? extends IndexResult> results = querySupport.query(INDEX_KEY_MAPPER_NAMESPACE, namespace, QuerySupport.Kind.EXACT);

        return results;

    }

    /**
     * namespaceが宣言されているmapper.xmlを返却。 ない場合はnul
     *
     * @param project
     * @param namespace
     * @return
     * @throws IOException
     */
    public static FileObject findMapperXmlFile(Project project, String namespace) throws IOException {

        Collection<? extends IndexResult> results = IndexUtil.findMapperData(project, namespace);

        if (0 < results.size()) {
            IndexResult[] result = new IndexResult[results.size()];
            return results.toArray(result)[0].getFile();
        }

        return null;
    }

    /**
     * className methodNameをもとに
     * それを定義しているmapper.xmlの該当箇所のlocationを返却.見つからない場合はnull
     *
     * methodNameにnullを指定すると対象xmlのnamespaceタグのlocationを返し、
     * className,methodName両者を指定すると対象のxmlの該当のidタグのlocationを返却。
     *
     * @param javaFO
     * @param namespace
     * @param id
     * @return
     * @throws IOException
     */
    public static TargetLocation findMapperLocation(Project project, String className, String methodName) throws IOException {

        Collection<? extends IndexResult> results = IndexUtil.findMapperData(project, className);

        for (IndexResult result : results) {

            FileObject xmlFile = result.getFile();

            if (methodName == null) {

                if (xmlFile != null && xmlFile.isValid()) {

                    String namespaceOffsetStr = result.getValue(INDEX_KEY_MAPPER_NAMESPACE_OFFSET);

                    int namespaceOffset = (namespaceOffsetStr != null) ? Integer.parseInt(namespaceOffsetStr) : -1;

                    return new TargetLocation(xmlFile, namespaceOffset);
                }
            } else {

                String[] ids = result.getValues(IndexUtil.INDEX_KEY_MAPPER_ID);

                for (String currentId : ids) {

                    if (methodName.equals(currentId)) {

                        String offsetStr = result.getValue(IndexUtil.INDEX_KEY_MAPPER_ID_OFFSET);
                        int offset = (offsetStr != null) ? Integer.parseInt(offsetStr) : -1;

                        if (xmlFile != null && xmlFile.isValid()) {
                            return new TargetLocation(xmlFile, offset);
                        }

                    }
                }

            }

        }
        return null;
    }

}
