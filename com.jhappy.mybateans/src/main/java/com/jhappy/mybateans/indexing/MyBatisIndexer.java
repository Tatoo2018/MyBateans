package com.jhappy.mybateans.indexing;

import com.jhappy.mybateans.MyBatisConfigWatcher;
import com.jhappy.mybateans.util.xml.parser.AttributeData;
import com.jhappy.mybateans.util.xml.parser.XmlData;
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

    private void indexMapper(FileObject fo, Indexable indexable, IndexingSupport support) {
        support.removeDocuments(indexable);

        if (!isRegisteredMapperXml(fo)) {
            clearHints(fo);
            return;
        }

        XmlData mapperRoot = XmlData.parseFullXml(fo);
        if (mapperRoot == null) {
            return;
        }

        Map<String, String> headerData = getMapperTagData(mapperRoot);
        updateNamespaceHint(fo, headerData);

        List<XmlData> sqlNodes = getSqlTagData(mapperRoot);
        List<String[]> mapperConfs = Collections.singletonList(
                new String[]{"id", INDEX_KEY_MAPPER_ID}
        );
        saveIndex(sqlNodes, support, indexable, mapperConfs, headerData);
    }

    private void updateNamespaceHint(FileObject fo, Map<String, String> headerData) {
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

            String namespace = (headerData != null) ? headerData.get(INDEX_KEY_MAPPER_NAMESPACE) : null;
            String offsetStr = (headerData != null) ? headerData.get(INDEX_KEY_MAPPER_NAMESPACE_OFFSET) : null;
            int namespaceOffset = parseOffset(offsetStr);

            if (namespace != null && !namespace.isBlank() && !existsJavaType(fo, namespace)) {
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

    private void indexConfig(FileObject fo, Indexable indexable, IndexingSupport support) {
        support.removeDocuments(indexable);

        XmlData xmldata = XmlData.parseFullXml(fo);
        if (xmldata == null) {
            return;
        }

        List<XmlData> typeAliasList = xmldata.select("configuration", "typeAliases", "typeAlias");
        List<String[]> confs1 = List.of(
                new String[]{"alias", "typeAlias"},
                new String[]{"type", "typeAlias_fqn"}
        );
        saveIndex(typeAliasList, support, indexable, confs1, null);

        List<XmlData> packageList = xmldata.select("configuration", "typeAliases", "package");
        List<String[]> confs2 = Collections.singletonList(
                new String[]{"name", "typeAlias_package"}
        );
        saveIndex(packageList, support, indexable, confs2, null);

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

            IndexDocument doc = support.createDocument(indexable);
            doc.addPair("mapper_entry_kind", spec.kind, true, true);
            doc.addPair("mapper_entry_value", spec.value, true, true);
            doc.addPair("mapper_entry_offset", String.valueOf(spec.offset), true, true);
            doc.addPair(spec.specificKey, spec.value, true, true);
            doc.addPair(spec.specificKey + "_offset", String.valueOf(spec.offset), true, true);
            support.addDocument(doc);

        }
    }

    private void indexSpringConfig(Indexable indexable, IndexingSupport support) {

        support.removeDocuments(indexable);
        IndexDocument docspring = support.createDocument(indexable);
        docspring.addPair("springConfig", "true", true, true);
        support.addDocument(docspring);

    }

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

    public void saveIndex(
            List<XmlData> packageList,
            IndexingSupport support,
            Indexable indexable,
            List<String[]> confs,
            Map<String, String> headerData
    ) {
        if (packageList == null) {
            return;
        }
        for (XmlData data : packageList) {
            Map<String, AttributeData> attrs = data.getAttributes();
            if (attrs == null) {
                continue;
            }

            IndexDocument docconfig = support.createDocument(indexable);

            if (headerData != null) {
                for (Map.Entry<String, String> h : headerData.entrySet()) {
                    docconfig.addPair(h.getKey(), h.getValue(), true, true);
                }
            }

            for (String[] conf : confs) {
                String attrName = conf[0];
                String indexKeyForAttrValue = conf[1];
                String indexKeyForAttrValueOffset = indexKeyForAttrValue + "_offset";

                AttributeData aliasdata = attrs.get(attrName);
                if (aliasdata != null) {
                    docconfig.addPair(indexKeyForAttrValue, aliasdata.getValue(), true, true);
                    docconfig.addPair(indexKeyForAttrValueOffset, String.valueOf(aliasdata.getValueoffset()), true, true);
                }
            }

            support.addDocument(docconfig);

        }
    }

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

    public static boolean isRegisteredMapperXml(FileObject fo) {
        if (!isMapperXml(fo)) {
            return false;
        }
        Project project = FileOwnerQuery.getOwner(fo);
        if (project == null) {
            return false;
        }
        Set<FileObject> registeredConfigs = MyBatisConfigWatcher.getRegisteredConfigs(project);
        if (registeredConfigs == null || registeredConfigs.isEmpty()) {
            return false;
        }
        for (FileObject configFo : registeredConfigs) {
            if (configFo != null && configFo.isValid() && isMapperReferencedByConfig(fo, configFo)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isMapperReferencedByConfig(FileObject mapperFo, FileObject configFo) {
        XmlData configRoot = XmlData.parseFullXml(configFo);
        if (configRoot == null) {
            return false;
        }

        String normalizedMapperPath = normalizePath(mapperFo.getPath());
        String cpRelativePath = resolveClasspathRelativePath(mapperFo);

        List<XmlData> entries = new ArrayList<>();
        entries.addAll(configRoot.select("configuration", "mappers", "mapper"));
        entries.addAll(configRoot.select("configuration", "mappers", "package"));

        for (XmlData entry : entries) {
            Map<String, AttributeData> attrs = entry.getAttributes();
            if (attrs == null) {
                continue;
            }
            EntrySpec spec = extractMapperEntrySpec(attrs);
            if (spec == null) {
                continue;
            }

            switch (spec.kind) {
                case "resource" -> {
                    String target = normalizePath(spec.value.startsWith("/") ? spec.value.substring(1) : spec.value);
                    if (target.equals(cpRelativePath) || normalizedMapperPath.endsWith("/" + target)) {
                        return true;
                    }
                }
                case "url" -> {
                    String target = normalizePath(spec.value);
                    String fileUrl = "";
                    fileUrl = normalizePath(mapperFo.toURL().toExternalForm());

                    if (target.equals(fileUrl) || normalizedMapperPath.equals(target) || normalizedMapperPath.endsWith("/" + target)) {
                        return true;
                    }
                }
                case "class" -> {
                    String expectedSuffix = "/" + spec.value.replace('.', '/') + ".xml";
                    if (normalizedMapperPath.endsWith(expectedSuffix)) {
                        return true;
                    }
                }
                case "package" -> {
                    String pkgPrefix = "/" + spec.value.replace('.', '/') + "/";
                    if (normalizedMapperPath.contains(pkgPrefix)) {
                        return true;
                    }
                }
                default -> {
                }
            }
        }
        return false;
    }

    private static String resolveClasspathRelativePath(FileObject fo) {
        ClassPath cp = ClassPath.getClassPath(fo, ClassPath.SOURCE);
        if (cp != null) {
            String rel = cp.getResourceName(fo, '/', false);
            if (rel != null) {
                return normalizePath(rel);
            }
        }
        return normalizePath(fo.getPath());
    }

    private static String normalizePath(String path) {
        return path == null ? "" : path.replace('\\', '/');
    }

    public static boolean isConfigXml(FileObject fo) {
        if (fo == null || !fo.isValid() || !fo.isData() || !"xml".equalsIgnoreCase(fo.getExt())) {
            return false;
        }
        try {
            return hasRootElement(fo, "configuration");
        } catch (Exception ex) {
            Exceptions.printStackTrace(ex);
        }
        return false;
    }

    public static boolean isSpringConfigXml(FileObject fo) throws Exception {
        return hasRootElement(fo, "beans");
    }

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
