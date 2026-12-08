package com.jhappy.mybateans.hyperlink;

import com.jhappy.mybateans.indexing.IndexUtil;
import com.jhappy.mybateans.indexing.MyBatisIndexer;
import com.jhappy.mybateans.util.NbUtil;
import com.sun.source.util.TreePath;
import java.io.IOException;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import javax.swing.text.Document;
import javax.swing.text.StyledDocument;
import org.netbeans.api.editor.mimelookup.MimeRegistration;
import org.netbeans.api.java.source.JavaSource;
import org.netbeans.api.project.FileOwnerQuery;
import org.netbeans.api.project.Project;
import org.netbeans.lib.editor.hyperlink.spi.HyperlinkProviderExt;
import org.netbeans.lib.editor.hyperlink.spi.HyperlinkType;
import org.netbeans.modules.parsing.spi.indexing.support.IndexResult;
import org.netbeans.modules.parsing.spi.indexing.support.QuerySupport;
import org.openide.cookies.EditorCookie;
import org.openide.cookies.LineCookie;
import org.openide.filesystems.FileObject;
import org.openide.loaders.DataObject;
import org.openide.text.Line;
import org.openide.text.NbDocument;
import org.openide.util.Exceptions;

@MimeRegistration(
        mimeType = "text/x-java",
        service = HyperlinkProviderExt.class,
        position = 10
)
public class MyBatisMapperHyperlinkProvider implements HyperlinkProviderExt {

    private static final Logger LOG = Logger.getLogger(MyBatisMapperHyperlinkProvider.class.getName());

    private String targetNamespace;
    private String targetId;

    @Override
    public boolean isHyperlinkPoint(Document doc, int offset, HyperlinkType ht) {

        JavaSource js = JavaSource.forDocument(doc);
        if (js == null) {
            return false;
        }

        final String[] namespaceHolder = new String[1];
        final String[] idHolder = new String[1];

        try {
            js.runUserActionTask(cc -> {
                cc.toPhase(JavaSource.Phase.RESOLVED);
                TreePath path = cc.getTreeUtilities().pathFor(offset);
                var el = cc.getTrees().getElement(path);

                if (el instanceof ExecutableElement method) {
                    TypeElement clazz = (TypeElement) method.getEnclosingElement();
                    namespaceHolder[0] = clazz.getQualifiedName().toString();
                    idHolder[0] = method.getSimpleName().toString();
                } else if (el instanceof TypeElement clazz) {
                    namespaceHolder[0] = clazz.getQualifiedName().toString();
                    idHolder[0] = null;
                }
            }, true);
        } catch (IOException e) {
            return false;
        }

        if (namespaceHolder[0] == null) {
            return false;
        }

        try {
            DataObject dobj = (DataObject) doc.getProperty(Document.StreamDescriptionProperty);
            if (dobj == null) {
                return false;
            }

            FileObject javaFO = dobj.getPrimaryFile();

            Project project = FileOwnerQuery.getOwner(javaFO);
            if (project == null) {
                return false;
            }

            TargetLocation loc = IndexUtil.findMapperLocation(project, namespaceHolder[0], idHolder[0]);

            if (loc != null) {
                targetNamespace = namespaceHolder[0];
                targetId = idHolder[0];
                return true;
            }

        } catch (IOException ex) {
            return false;
        }

        return false;
    }

    @Override
    public int[] getHyperlinkSpan(Document doc, int offset, HyperlinkType ht) {

        return new int[]{offset, offset};
    }

    @Override
    public void performClickAction(Document doc, int i, HyperlinkType ht) {

        if (targetNamespace == null && targetId == null) {
            return;
        }

        DataObject dobj = (DataObject) doc.getProperty(Document.StreamDescriptionProperty);
        if (dobj == null) {
            return;
        }

        try {

            FileObject javaFO = dobj.getPrimaryFile();

            Project project = FileOwnerQuery.getOwner(javaFO);
            if (project == null) {
                return;
            }

            TargetLocation location = IndexUtil.findMapperLocation(project, targetNamespace, targetId);

            if (location != null && location.file != null && location.file.isValid()) {
                LOG.log(Level.INFO,
                        "Jumping to MyBatis Mapper XML: {0} (namespace={1}, id={2}, offset={3})",
                        new Object[]{location.file.getPath(), targetNamespace, targetId, location.offset});

                DataObject xmlDobj = DataObject.find(location.file);
                if (xmlDobj == null || !xmlDobj.isValid()) {
                    return;
                }

                EditorCookie ec = xmlDobj.getLookup().lookup(EditorCookie.class);
                if (ec != null) {
                    ec.open();

                    if (location.offset >= 0) {
                        LineCookie lc = xmlDobj.getLookup().lookup(LineCookie.class);
                        StyledDocument docxml = ec.openDocument();
                        if (lc != null && docxml != null) {
                            int maxOffset = Math.max(0, docxml.getLength() - 1);
                            int safeOffset = Math.min(location.offset, maxOffset);
                            int lineNum = NbDocument.findLineNumber(docxml, safeOffset);
                            int colNum = Math.max(0, NbDocument.findLineColumn(docxml, safeOffset));

                            Line line = lc.getLineSet().getCurrent(lineNum);
                            if (line != null) {
                                line.show(Line.ShowOpenType.OPEN, Line.ShowVisibilityType.FOCUS, colNum);
                            }
                        }
                    }
                }
            }

        } catch (IOException ex) {
            Exceptions.printStackTrace(ex);
        }
    }



    @Override
    public Set<HyperlinkType> getSupportedHyperlinkTypes() {
        return EnumSet.of(HyperlinkType.GO_TO_DECLARATION);
    }

    @Override
    public String getTooltipText(Document dcmnt, int i, HyperlinkType ht) {
        return "Go to MyBatis Mapper XML";
    }

}
