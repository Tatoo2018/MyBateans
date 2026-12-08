package com.jhappy.mybateans.validators;

import com.jhappy.mybateans.hyperlink.MyBatisXmlHyperlinkProvider;
import com.jhappy.mybateans.indexing.MyBatisMapperData;
import com.jhappy.mybateans.indexing.MyBatisIndexer;
import com.jhappy.mybateans.util.NbUtil;
import com.jhappy.mybateans.util.xml.parser.AttributeData;
import com.jhappy.mybateans.util.xml.parser.XmlData;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import javax.lang.model.element.Element;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;

import org.netbeans.api.java.source.JavaSource;
import org.netbeans.modules.parsing.spi.Parser;
import org.openide.filesystems.FileObject;
import org.openide.util.Exceptions;

/**
 * 
 * @author th
 */
public final class MyBatisValidator {

    public static final Set<String> DEFAULT_ALIASES = Set.of(
            "_byte", "_char", "_character", "_long", "_short",
            "_int", "_integer", "_double", "_float", "_boolean",
            "string", "byte", "char", "character", "long", "short",
            "int", "integer", "double", "float", "boolean",
            "date", "decimal", "bigdecimal", "biginteger", "object",
            "date[]", "decimal[]", "bigdecimal[]", "biginteger[]",
            "object[]", "map", "hashmap", "list", "arraylist",
            "collection", "iterator"
    );

    public static final Set<String> INCLUDE_JAVA_METHOD_ON_ID_TAG = Set.of(
            "select", "insert", "delete", "update"
    );

    public static final Set<String> INCLUDE_ID_TAG = Set.of(
            "select", "insert", "delete", "update", "sql", "resultMap"
    );

    private MyBatisValidator() {
    }

    /**
     * Parser.Result を受け取り、MyBatis の検証結果を返す。
     */
    public static List<ValidationIssue> validate(Parser.Result result) {

        if (result == null || result.getSnapshot() == null) {
            return List.of();
        }

        FileObject fo = result.getSnapshot()
                .getSource()
                .getFileObject();

        if (fo == null) {
            return List.of();
        }

        List<ValidationIssue> issues = new ArrayList<>();

        if (result instanceof MyBatisConfigXmlParserResult configResult) {

            validateConfig(fo, configResult, issues);

        } else if (result instanceof MyBatisMapperXmlParseResult mapperResult) {

            validateMapper(fo, mapperResult, issues);
        }

        return List.copyOf(issues);
    }

    /**
     * 
     * @param fo
     * @param result
     * @param issues 
     */
    private static void validateConfig(
            FileObject fo,
            MyBatisConfigXmlParserResult result,
            List<ValidationIssue> issues) {

        for (AttributeData attr : result.getTypeAliases()) {

            if (attr == null) {
                continue;
            }

            String alias = attr.getValue();

            if (!NbUtil.existsJavaType(fo, alias)) {
                addIssue(issues, fo, alias,
                        attr.getValueoffset(),
                        alias + " is not found as Alias or JavaType");
            }
        }

        for (AttributeData attr : result.getPackagelist()) {

            if (attr == null) {
                continue;
            }

            String packageName = attr.getValue();

            if (!MyBatisXmlHyperlinkProvider.isExistPackage(packageName, fo)) {
                addIssue(issues, fo, packageName,
                        attr.getValueoffset(),
                        "this package is not found");
            }
        }
    }

    /**
     * 
     * @param fo
     * @param result
     * @param issues 
     */
    private static void validateMapper(
            FileObject fo,
            MyBatisMapperXmlParseResult result,
            List<ValidationIssue> issues) {

        MyBatisMapperData mapperData = result.getMyBatisData();

        if (mapperData == null) {
            return;
        }

        String namespace = mapperData.getNamespace();

        if (namespace == null) {
            return;
        }

        if (!NbUtil.existsJavaType(fo, namespace)) {

            addIssue(
                    issues,
                    fo,
                    namespace,
                    mapperData.getNamespaceOffset(),
                    "not found"
            );

            return;
        }

        Set<String> javaMethods = getJavaMethods(fo, namespace);

        Map<String, AttributeData> ids = new HashMap<>();
        Set<String> duplicatedIds = new HashSet<>();

        for (XmlData tagData : mapperData.getTags()) {

            String tagName = tagData.getTagName();

            validateTypes(fo, tagData, issues);

            validateJavaMethod(
                    fo, namespace, tagName,
                    tagData, javaMethods, issues
            );

            validateDuplicateId(
                    fo, tagName, tagData,
                    ids, duplicatedIds, issues
            );
        }
    }

    /**
     * 
     * @param fo
     * @param tagData
     * @param issues 
     */
    private static void validateTypes(
            FileObject fo,
            XmlData tagData,
            List<ValidationIssue> issues) {

        for (String attrName : List.of(
                "resultType", "parameterType", "type")) {

            AttributeData attr = tagData.getAttributes().get(attrName);

            if (attr == null) {
                continue;
            }

            String value = attr.getValue();

            if (isInvalidAlias(value, fo)) {
                addIssue(
                        issues, fo, value,
                        attr.getValueoffset(),
                        value + " is not found as Alias or JavaType"
                );
            }
        }
    }

    private static void validateJavaMethod(
            FileObject fo,
            String namespace,
            String tagName,
            XmlData tagData,
            Set<String> javaMethods,
            List<ValidationIssue> issues) {

        if (!INCLUDE_JAVA_METHOD_ON_ID_TAG.contains(tagName)) {
            return;
        }

        AttributeData idAttr = tagData.getAttributes().get("id");

        if (idAttr == null) {
            return;
        }

        String methodName = idAttr.getValue();

        if (!javaMethods.contains(methodName)) {
            addIssue(
                    issues, fo, methodName,
                    idAttr.getValueoffset(),
                    namespace + "." + methodName + " is not found on class"
            );
        }
    }

    /**
     * 
     * @param fo
     * @param tagName
     * @param tagData
     * @param ids
     * @param duplicatedIds
     * @param issues 
     */
    private static void validateDuplicateId(
            FileObject fo,
            String tagName,
            XmlData tagData,
            Map<String, AttributeData> ids,
            Set<String> duplicatedIds,
            List<ValidationIssue> issues) {

        if (!INCLUDE_ID_TAG.contains(tagName)) {
            return;
        }

        AttributeData idAttr = tagData.getAttributes().get("id");

        if (idAttr == null) {
            return;
        }

        String id = idAttr.getValue();
        AttributeData previous = ids.get(id);

        if (previous == null) {
            ids.put(id, idAttr);
            return;
        }

        String message = "id is duplicated";

        addIssue(issues, fo, id,
                idAttr.getValueoffset(), message);

        if (duplicatedIds.add(id)) {
            addIssue(issues, fo, previous.getValue(),
                    previous.getValueoffset(), message);
        }
    }

    private static void addIssue(
            List<ValidationIssue> issues,
            FileObject fo,
            String value,
            int offset,
            String message) {

        issues.add(new ValidationIssue(
                fo,
                "ERROR",
                message,
                offset,
                value.length()
        ));
    }

    /**
     * 
     * @param value
     * @param fo
     * @return 
     */
    private static boolean isInvalidAlias(String value, FileObject fo) {

        if (DEFAULT_ALIASES.contains(value.toLowerCase(Locale.ROOT))) {
            return false;
        }

        return !MyBatisXmlHyperlinkProvider.validateAlias(fo, value);
    }

    /**
     * 
     * @param fo
     * @param fqn
     * @return 
     */
    private static Set<String> getJavaMethods(
            FileObject fo,
            String fqn) {

        Set<String> methods = new HashSet<>();

        JavaSource js = MyBatisIndexer.getJavaSource(fo, fqn);

        if (js == null) {
            return methods;
        }

        try {
            js.runUserActionTask(cc -> {

                cc.toPhase(JavaSource.Phase.ELEMENTS_RESOLVED);

                TypeElement te = cc.getElements().getTypeElement(fqn);

                if (te != null) {
                    for (Element element : te.getEnclosedElements()) {
                        if (element instanceof ExecutableElement) {
                            methods.add(element.getSimpleName().toString());
                        }
                    }
                }

            }, true);

        } catch (IOException ex) {
            Exceptions.printStackTrace(ex);
        }

        return methods;
    }
}