package com.jhappy.mybateans.indexing;

import com.jhappy.mybateans.MyBatisConfigWatcher;
import com.jhappy.mybateans.util.NbUtil;
import com.jhappy.mybateans.util.xml.parser.AttributeData;
import com.jhappy.mybateans.util.xml.parser.XmlData;
import com.jhappy.mybateans.validators.MyBatisParser;
import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.swing.text.Document;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamReader;
import org.netbeans.api.java.classpath.ClassPath;
import org.netbeans.api.java.source.JavaSource;
import org.netbeans.api.lexer.TokenHierarchy;
import org.netbeans.api.lexer.TokenSequence;
import org.netbeans.api.project.FileOwnerQuery;
import org.netbeans.api.project.Project;
import org.netbeans.api.xml.lexer.XMLTokenId;
import org.netbeans.modules.parsing.spi.indexing.Context;
import org.netbeans.modules.parsing.spi.indexing.CustomIndexer;
import org.netbeans.modules.parsing.spi.indexing.Indexable;
import org.netbeans.modules.parsing.spi.indexing.support.IndexDocument;
import org.netbeans.modules.parsing.spi.indexing.support.IndexingSupport;
import org.netbeans.spi.editor.hints.ErrorDescription;
import org.netbeans.spi.editor.hints.ErrorDescriptionFactory;
import org.netbeans.spi.editor.hints.HintsController;
import org.netbeans.spi.editor.hints.Severity;
import org.openide.cookies.EditorCookie;
import org.openide.filesystems.FileObject;
import org.openide.loaders.DataObject;
import org.openide.util.Exceptions;

/**
 *
 * @author th
 */
public class MyBatisIndexer extends CustomIndexer {

    private static final Set<String> SQL_TAGS = new HashSet<>(
            Arrays.asList("select", "insert", "update", "delete", "resultMap", "sql")
    );

    public static final String INDEX_KEY_MAPPER_ID = "mapper_id";
    public static final String INDEX_KEY_MAPPER_ID_OFFSET = INDEX_KEY_MAPPER_ID + "_offset";
    public static final String INDEX_KEY_MAPPER_NAMESPACE = "mapper_namespace";
    public static final String INDEX_KEY_MAPPER_NAMESPACE_OFFSET = INDEX_KEY_MAPPER_NAMESPACE + "_offset";

    private record EntrySpec(String kind, String value, int offset, String specificKey) {}

    @Override
    protected void index(Iterable<? extends Indexable> indexables, Context context) {
        IndexingSupport support;
        try {
            support = IndexingSupport.getInstance(context);
        } catch (Exception ex) {
            Exceptions.printStackTrace(ex);
            return;
        }

        FileObject root = context.getRoot();
        if (root == null) {
            return;
        }

        for (Indexable indexable : indexables) {
            FileObject fo = root.getFileObject(indexable.getRelativePath());
            if (fo == null || !fo.isValid() || !fo.isData()) {
                continue;
            }

            String type = getContentType(fo);
            if (type == null) {
                continue;
            }

            switch (type) {
                case "mapper" ->
                    indexMapper(fo, indexable, support);
                case "config" ->
                    indexConfig(fo, indexable, support);
                case "springConfig" ->
                    indexSpringConfig(indexable, support);
                default -> {
                }
            }
        }
    }

    /**
     *
     * @param fo
     * @param indexable
     * @param support
     */
    private void indexMapper(FileObject fo, Indexable indexable, IndexingSupport support) {

        if (!isRegisteredMapperXml(fo)) {
            clearHints(fo);
            return;
        }

        XmlData mapperRoot = XmlData.parseFullXml(fo);
        if (mapperRoot == null) {
            return;
        }

        //mapper.xmlのインデックスを登録
        MapperIndexData mapperData = extractMapperIndexData(mapperRoot);
        updateNamespaceHint(fo, mapperData);
        support.removeDocuments(indexable);
        IndexUtil.addMapperData(support, indexable, mapperData);
    }

    /**
     *
     * @param fo
     * @param mapperData
     */
    private void updateNamespaceHint(FileObject fo, MapperIndexData mapperData) {
        try {
            DataObject dobj = DataObject.find(fo);
            EditorCookie ec = dobj.getLookup().lookup(EditorCookie.class);
            if (ec == null) {
                return;
            }
            Document doc = ec.openDocument();
            if (doc == null) {
                return;
            }

            String namespace = (mapperData != null) ? mapperData.getNamespace() : null;
            int namespaceOffset = (mapperData != null) ? mapperData.getNamespaceOffset() : -1;

            if (namespace != null && !namespace.isBlank() && !NbUtil.existsJavaType(fo, namespace)) {
                int start = Math.max(0, namespaceOffset);
                int end = Math.max(start, start + namespace.length());
                ErrorDescription err = ErrorDescriptionFactory.createErrorDescription(
                        Severity.ERROR,
                        "Namespace '" + namespace + "' not found.",
                        fo,
                        start,
                        end
                );
                HintsController.setErrors(doc, "MyBatis", List.of(err));
            } else {
                HintsController.setErrors(doc, "MyBatis", Collections.emptyList());
            }
        } catch (IOException ex) {
            Exceptions.printStackTrace(ex);
        }
    }

    /**
     *
     * @param mapperRoot
     * @return
     */
    private static MapperIndexData extractMapperIndexData(XmlData mapperRoot) {
        MapperIndexData data = new MapperIndexData();

        List<XmlData> mapperNodes = mapperRoot.select("mapper");
        if (!mapperNodes.isEmpty() && mapperNodes.get(0).getAttributes() != null) {
            AttributeData nsAttr = mapperNodes.get(0).getAttributes().get("namespace");
            if (nsAttr != null) {
                data.setNamespace(nsAttr.getValue());
                data.setNamespaceOffset(nsAttr.getValueoffset());
            }
        }

        for (String tagName : SQL_TAGS) {
            for (XmlData sqlNode : mapperRoot.select("mapper", tagName)) {
                Map<String, AttributeData> attrs = sqlNode.getAttributes();
                if (attrs == null) {
                    continue;
                }
                AttributeData idAttr = attrs.get("id");
                if (idAttr != null && notBlank(idAttr.getValue())) {
                    data.addStatement(new MapperIndexData.StatementEntry(
                            tagName,
                            idAttr.getValue(),
                            idAttr.getValueoffset()
                    ));
                }
            }
        }

        return data;
    }

    /**
     *
     * @param fo
     */
    private void clearHints(FileObject fo) {
        try {
            DataObject dobj = DataObject.find(fo);
            EditorCookie ec = dobj.getLookup().lookup(EditorCookie.class);
            if (ec != null) {
                Document doc = ec.openDocument();
                if (doc != null) {
                    HintsController.setErrors(doc, "MyBatis", Collections.emptyList());
                }
            }
        } catch (IOException ex) {
            Exceptions.printStackTrace(ex);
        }
    }

    private int parseOffset(String offsetStr) {
        if (offsetStr == null || offsetStr.isBlank()) {
            return -1;
        }
        try {
            return Integer.parseInt(offsetStr);
        } catch (NumberFormatException ex) {
            return -1;
        }
    }

    /**
     *
     * @param fo
     * @param indexable
     * @param support
     */
    private void indexConfig(FileObject fo, Indexable indexable, IndexingSupport support) {

        XmlData xmldata = XmlData.parseFullXml(fo);
        if (xmldata == null) {
            return;
        }

        support.removeDocuments(indexable);

        //typeAliases関連のインデックスに登録
        TypeAliasesConfig typeAliasesConfig = extractTypeAliasesConfig(xmldata);
        IndexUtil.addTypeAliases(support, indexable, typeAliasesConfig);

        //mappers関連をインデックスに登録
        List<XmlData> mapperEntries = new ArrayList<>();
        mapperEntries.addAll(xmldata.select("configuration", "mappers", "mapper"));
        mapperEntries.addAll(xmldata.select("configuration", "mappers", "package"));

        for (XmlData entry : mapperEntries) {
            Map<String, AttributeData> attrs = entry.getAttributes();
            if (attrs == null) {
                continue;
            }
            EntrySpec spec = extractMapperEntrySpec(attrs);
            if (spec == null) {
                continue;
            }

            String kind = spec.kind;
            String value = spec.value;
            int offset = spec.offset;
            String specifiKey = spec.specificKey;

            IndexUtil.addMyBatisConfigMapperData(support, indexable, kind, value, offset, specifiKey);

        }
    }

    /**
     * xmlからTypeAliasesタグの内容をPOJOとして取得
     *
     * @param xmldata
     * @return
     */
    private static TypeAliasesConfig extractTypeAliasesConfig(XmlData xmldata) {
        TypeAliasesConfig config = new TypeAliasesConfig();

        for (XmlData node : xmldata.select("configuration", "typeAliases", "typeAlias")) {
            Map<String, AttributeData> attrs = node.getAttributes();
            if (attrs == null) {
                continue;
            }
            AttributeData aliasAttr = attrs.get("alias");
            AttributeData typeAttr = attrs.get("type");

            TypeAliasesConfig.AliasEntry entry = new TypeAliasesConfig.AliasEntry();
            if (aliasAttr != null) {
                entry.setAlias(aliasAttr.getValue());
                entry.setAliasOffset(aliasAttr.getValueoffset());
            }
            if (typeAttr != null) {
                entry.setType(typeAttr.getValue());
                entry.setTypeOffset(typeAttr.getValueoffset());
            }
            config.addAlias(entry);
        }

        for (XmlData node : xmldata.select("configuration", "typeAliases", "package")) {
            Map<String, AttributeData> attrs = node.getAttributes();
            if (attrs == null) {
                continue;
            }
            AttributeData nameAttr = attrs.get("name");
            if (nameAttr != null) {
                config.addPackage(new TypeAliasesConfig.PackageEntry(
                        nameAttr.getValue(),
                        nameAttr.getValueoffset()
                ));
            }
        }

        return config;
    }

    /**
     * 未対応
     *
     * @param indexable
     * @param support
     */
    private void indexSpringConfig(Indexable indexable, IndexingSupport support) {

        support.removeDocuments(indexable);
        IndexDocument docspring = support.createDocument(indexable);
        docspring.addPair("springConfig", "true", true, true);
        support.addDocument(docspring);

    }

    /**
     * mapperタグの属性値をpojoとして取得
     *
     * @param attrs
     * @return
     */
    private static EntrySpec extractMapperEntrySpec(Map<String, AttributeData> attrs) {
        AttributeData resourceAttr = attrs.get("resource");
        if (resourceAttr != null && notBlank(resourceAttr.getValue())) {
            return new EntrySpec("resource", resourceAttr.getValue(), resourceAttr.getValueoffset(), "mapper_resource");
        }

        AttributeData urlAttr = attrs.get("url");
        if (urlAttr != null && notBlank(urlAttr.getValue())) {
            return new EntrySpec("url", urlAttr.getValue(), urlAttr.getValueoffset(), "mapper_url");
        }

        AttributeData classAttr = attrs.get("class");
        if (classAttr != null && notBlank(classAttr.getValue())) {
            return new EntrySpec("class", classAttr.getValue(), classAttr.getValueoffset(), "mapper_class");
        }

        AttributeData packageAttr = attrs.get("name");
        if (packageAttr != null && notBlank(packageAttr.getValue())) {
            return new EntrySpec("package", packageAttr.getValue(), packageAttr.getValueoffset(), "mapper_package");
        }

        return null;
    }

    private static boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }

    /**
     * SQLタグをPOJOとして取得
     *
     * @param mapperRoot
     * @return
     */
    public static List<XmlData> getSqlTagData(XmlData mapperRoot) {
        List<XmlData> sqlNodes = new ArrayList<>();
        if (mapperRoot == null) {
            return sqlNodes;
        }
        for (String tagName : SQL_TAGS) {
            sqlNodes.addAll(mapperRoot.select("mapper", tagName));
        }
        return sqlNodes;
    }

    /**
     *
     * @param mapperRoot
     * @return
     */
    public static Map<String, String> getMapperTagData(XmlData mapperRoot) {
        if (mapperRoot == null) {
            return null;
        }
        List<XmlData> nsAttr = mapperRoot.select("mapper");
        if (!nsAttr.isEmpty()) {
            XmlData data = nsAttr.get(0);
            Map<String, AttributeData> ns = data.getAttributes();
            if (ns != null) {
                AttributeData namespaceData = ns.get("namespace");
                if (namespaceData != null) {
                    Map<String, String> headerData = new HashMap<>();
                    headerData.put(INDEX_KEY_MAPPER_NAMESPACE, namespaceData.getValue());
                    headerData.put(INDEX_KEY_MAPPER_NAMESPACE_OFFSET, String.valueOf(namespaceData.getValueoffset()));
                    return headerData;
                }
            }
        }
        return null;
    }

    public static MyBatisMapperData parseMyBatisConfigXml(FileObject fo) {
        if (fo == null || !fo.isValid() || !isConfigXml(fo)) {
            return null;
        }
        try {
            String text = fo.asText();
            TokenHierarchy<String> th = TokenHierarchy.create(text, XMLTokenId.language());
            TokenSequence<XMLTokenId> ts = th.tokenSequence(XMLTokenId.language());
            if (ts == null) {
                return null;
            }
        } catch (Exception ex) {
            Exceptions.printStackTrace(ex);
        }
        return null;
    }

    public static boolean isMapperXml(FileObject fo) {
        if (fo == null || !fo.isValid() || !fo.isData() || !"xml".equalsIgnoreCase(fo.getExt())) {
            return false;
        }
        try {
            return hasRootElement(fo, "mapper");
        } catch (Exception ex) {
            Exceptions.printStackTrace(ex);
        }
        return false;
    }

    public static boolean isRegisteredMapperXml(FileObject mapperXml) {

        if (!isMapperXml(mapperXml)) {
            return false;
        }
        Project project = FileOwnerQuery.getOwner(mapperXml);
        if (project == null) {
            return false;
        }
        Set<FileObject> registeredConfigs = MyBatisConfigWatcher.getRegisteredConfigs(project);
        if (registeredConfigs == null || registeredConfigs.isEmpty()) {
            return false;
        }
        MappersConfig mappersConfig = IndexUtil.getMappers(project);
        for (FileObject configFo : registeredConfigs) {
            if (configFo != null && configFo.isValid() && MyBatisParser.matchesMapperFile(mapperXml, mappersConfig)) {
                return true;
            }
        }
        return false;
    }

    /**
     *
     * @param fileObject
     * @return
     */
    public static boolean isConfigXml(FileObject fileObject) {
        if (fileObject == null || !fileObject.isValid() || !fileObject.isData() || !"xml".equalsIgnoreCase(fileObject.getExt())) {
            return false;
        }
        try {
            Project project = FileOwnerQuery.getOwner(fileObject);
            if (project == null) {
                return false;
            }

            Set<FileObject> configXmls = MyBatisConfigWatcher.getRegisteredConfigs(project);
            if (configXmls == null || !configXmls.contains(fileObject)) {
                return false;
            }

            return hasRootElement(fileObject, "configuration");
        } catch (Exception ex) {
            Exceptions.printStackTrace(ex);
        }
        return false;
    }

    /**
     *
     * @param fo
     * @return
     * @throws Exception
     */
    public static boolean isSpringConfigXml(FileObject fo) throws Exception {
        return hasRootElement(fo, "beans");
    }

    /**
     *
     * @param fo
     * @param expectedRoot
     * @return
     * @throws Exception
     */
    private static boolean hasRootElement(FileObject fo, String expectedRoot) throws Exception {
        if (fo == null || !fo.isValid() || !"xml".equalsIgnoreCase(fo.getExt()) || fo.getSize() == 0) {
            return false;
        }

        XMLInputFactory factory = XMLInputFactory.newInstance();
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);

        try (InputStream is = fo.getInputStream()) {
            XMLStreamReader reader = factory.createXMLStreamReader(is);
            try {
                while (reader.hasNext()) {
                    int event = reader.next();
                    if (event == XMLStreamConstants.START_ELEMENT) {
                        return expectedRoot.equals(reader.getLocalName());
                    }
                }
            } catch (Exception ex) {
                return false;
            } finally {
                reader.close();
            }
        }
        return false;
    }

    /**
     *
     * @param fo
     * @return
     */
    public static String getContentType(FileObject fo) {
        if (fo == null || !fo.isValid() || !"xml".equalsIgnoreCase(fo.getExt())) {
            return null;
        }
        try {
            if (isMapperXml(fo)) {
                return "mapper";
            }
            if (isConfigXml(fo)) {
                return "config";
            }
            if (isSpringConfigXml(fo)) {
                return "springConfig";
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    /**
     *
     * @param fo
     * @param fqn
     * @return
     */
    public static JavaSource getJavaSource(FileObject fo, String fqn) {
        if (fo == null || fqn == null || fqn.isBlank()) {
            return null;
        }

        ClassPath cp = ClassPath.getClassPath(fo, ClassPath.SOURCE);
        if (cp == null) {
            return null;
        }

        String resourcePath = fqn.replace('.', '/') + ".java";
        FileObject javaFile = cp.findResource(resourcePath);
        return (javaFile != null) ? JavaSource.forFileObject(javaFile) : null;
    }
}
