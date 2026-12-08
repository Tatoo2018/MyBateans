package com.jhappy.mybateans.validators;

import com.jhappy.mybateans.indexing.IndexUtil;
import com.jhappy.mybateans.indexing.MappersConfig;
import com.jhappy.mybateans.indexing.MyBatisIndexer;
import com.jhappy.mybateans.indexing.MyBatisMapperData;
import com.jhappy.mybateans.util.NbUtil;
import com.jhappy.mybateans.util.xml.parser.AttributeData;
import com.jhappy.mybateans.util.xml.parser.XmlData;
import java.io.File;
import java.net.URI;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.event.ChangeListener;
import org.netbeans.api.java.classpath.ClassPath;
import org.netbeans.api.project.FileOwnerQuery;
import org.netbeans.api.project.Project;
import org.netbeans.modules.parsing.api.Snapshot;
import org.netbeans.modules.parsing.api.Task;
import org.netbeans.modules.parsing.spi.Parser;
import org.netbeans.modules.parsing.spi.SourceModificationEvent;
import org.openide.filesystems.FileObject;
import org.openide.filesystems.FileUtil;

/**
 *
 * @author th
 */
public class MyBatisParser extends Parser {

    private Parser.Result lastResult;

    @Override
    public void parse(Snapshot snapshot, Task task, SourceModificationEvent event) {
        if (snapshot == null || snapshot.getSource() == null) {
            return;
        }

        FileObject fo = snapshot.getSource().getFileObject();
        if (fo == null) {
            return;
        }

        lastResult = null;

        if (MyBatisIndexer.isConfigXml(fo)) {
            XmlData xmldata = XmlData.parseFullXml(fo);
            if (xmldata == null) {
                return;
            }

            List<AttributeData> packages = new ArrayList<>();
            List<AttributeData> typeAliases = new ArrayList<>();

            List<XmlData> packageList = xmldata.select("configuration", "typeAliases", "package");
            List<XmlData> mappersPackageList = xmldata.select("configuration", "mappers", "package");

            for (XmlData data : packageList) {
                AttributeData attr = data.getAttributes().get("name");
                if (attr != null) {
                    packages.add(attr);
                }
            }

            for (XmlData data : mappersPackageList) {
                AttributeData attr = data.getAttributes().get("name");
                if (attr != null) {
                    packages.add(attr);
                }
            }

            List<XmlData> typeAliaslist = xmldata.select("configuration", "typeAliases", "typeAlias");
            for (XmlData data : typeAliaslist) {
                AttributeData attr = data.getAttributes().get("type");
                if (attr != null) {
                    typeAliases.add(attr);
                }
            }

            lastResult = new MyBatisConfigXmlParserResult(snapshot, packages, typeAliases);

        } else if (shouldParseMapperXml(fo) && MyBatisIndexer.isMapperXml(fo)) {
            XmlData mapperRoot = XmlData.parseFullXml(fo);
            if (mapperRoot == null) {
                return;
            }

            Map<String, String> mapperTagData = getMapperTagData(mapperRoot);
            if (mapperTagData == null) {
                return;
            }

            String mapperNamespace = mapperTagData.get("namespace");
            String mapperNamespaceOffsetStr = mapperTagData.get("namespace_offset");

            if (mapperNamespace != null) {
                
                int mapperNamespaceOffset = (mapperNamespaceOffsetStr != null)? Integer.parseInt(mapperNamespaceOffsetStr) : -1;
               
                List<XmlData> sqlTagList = MyBatisIndexer.getSqlTagData(mapperRoot);

                MyBatisMapperData mybatisData = new MyBatisMapperData(mapperNamespace, mapperNamespaceOffset, sqlTagList);

                lastResult = new MyBatisMapperXmlParseResult(snapshot, mybatisData);
            }
        }
    }

    /**
     *
     * @param mapperRoot
     * @return
     */
    private static Map<String, String> getMapperTagData(XmlData mapperRoot) {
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
                    headerData.put("namespace", namespaceData.getValue());
                    headerData.put("namespace_offset", String.valueOf(namespaceData.getValueoffset()));
                    return headerData;
                }
            }
        }
        return null;
    }

    /**
     * isMapperXml(fo) 直後に呼ばれ、この mapper.xml をパースすべきか判定する。
     */
    protected boolean shouldParseMapperXml(FileObject mapperFo) {

        Project project = NbUtil.getProject(mapperFo);
        if (project == null) {
            return false;
        }

        List<FileObject> roots = NbUtil.getRootsForSearch(project);
        if (roots == null || roots.isEmpty()) {
            return false;
        }

        MappersConfig mapperConfig = IndexUtil.getMappers(project);

        if (matchesMapperFile(mapperFo, mapperConfig)) {
            return true;
        }

        return false;
    }

    /**
     *
     * @param mapperFo
     * @param mappersConfig
     * @return
     */
    public static boolean matchesMapperFile(FileObject mapperFo, MappersConfig mappersConfig) {
        if (mapperFo == null || !mapperFo.isValid() || mappersConfig == null) {
            return false;
        }
        for (MappersConfig.MapperEntry entry : mappersConfig.getEntries()) {
            if (matchesMapperEntry(mapperFo, entry)) {
                return true;
            }
        }
        return false;
    }

    /**
     *
     * @param mapperFo
     * @param entry
     * @return
     */
    private static boolean matchesMapperEntry(FileObject mapperFo, MappersConfig.MapperEntry entry) {
        if (mapperFo == null || !mapperFo.isValid() || entry == null || entry.getKind() == null) {
            return false;
        }
        String value = entry.getValue();
        if (value == null || value.isBlank()) {
            return false;
        }

        return switch (entry.getKind()) {
            case RESOURCE ->
                mapperFo.equals(findResourceFileObject(mapperFo, value));
            case URL ->
                mapperFo.equals(resolveUrlFileObject(value));
            case PACKAGE ->
                matchesPackageFolder(mapperFo, value);
            case CLASS ->
                matchesMapperClass(mapperFo, value);
        };
    }

    /**
     *
     * @param contextFo
     * @param resourcePath
     * @return
     */
    private static FileObject findResourceFileObject(FileObject contextFo, String resourcePath) {
        String normalized = resourcePath.startsWith("/") ? resourcePath.substring(1) : resourcePath;

        ClassPath srcCp = ClassPath.getClassPath(contextFo, ClassPath.SOURCE);
        if (srcCp != null) {
            FileObject found = srcCp.findResource(normalized);
            if (found != null) {
                return found;
            }
        }

        ClassPath compileCp = ClassPath.getClassPath(contextFo, ClassPath.COMPILE);
        if (compileCp != null) {
            FileObject found = compileCp.findResource(normalized);
            if (found != null) {
                return found;
            }
        }

        Project project = FileOwnerQuery.getOwner(contextFo);
        if (project != null) {
            for (FileObject root : NbUtil.getRootsForSearch(project)) {
                FileObject found = root.getFileObject(normalized);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    /**
     *
     * @param urlStr
     * @return
     */
    private static FileObject resolveUrlFileObject(String urlStr) {
        try {
            URI uri = URI.create(urlStr);
            if ("file".equalsIgnoreCase(uri.getScheme())) {
                File file = FileUtil.normalizeFile(new File(uri));
                return FileUtil.toFileObject(file);
            }
        } catch (IllegalArgumentException ex) {
            // 不正なURL文字列は無視
        }
        return null;
    }

    /**
     *
     * @param mapperFo
     * @param pkgName
     * @return
     */
    private static boolean matchesPackageFolder(FileObject mapperFo, String pkgName) {
        ClassPath srcCp = ClassPath.getClassPath(mapperFo, ClassPath.SOURCE);
        if (srcCp != null && mapperFo.getParent() != null) {
            String rel = srcCp.getResourceName(mapperFo.getParent(), '.', false);
            if (rel != null && (pkgName.equals(rel) || rel.startsWith(pkgName + "."))) {
                return true;
            }
        }
        return false;
    }

    /**
     *
     * @param mapperFo
     * @param classFqn
     * @return
     */
    public static boolean matchesMapperClass(FileObject mapperFo, String classFqn) {
        String xmlPath = classFqn.replace('.', '/') + ".xml";
        FileObject expectedXml = findResourceFileObject(mapperFo, xmlPath);
        if (mapperFo.equals(expectedXml)) {
            return true;
        }
        // クラス名と異なるファイル名（例: UserMapper.java に対して UserSqlMapper.xml 等）を許容したい場合は
        // 同一パッケージ内かどうかで判定するケースもあります
        int lastDot = classFqn.lastIndexOf('.');
        if (lastDot > 0) {
            String pkgName = classFqn.substring(0, lastDot);
            return matchesPackageFolder(mapperFo, pkgName);
        }
        return false;
    }

    @Override
    public Result getResult(Task task) {
        return lastResult;
    }

    @Override
    public void addChangeListener(ChangeListener cl) {
    }

    @Override
    public void removeChangeListener(ChangeListener cl) {
    }
}
