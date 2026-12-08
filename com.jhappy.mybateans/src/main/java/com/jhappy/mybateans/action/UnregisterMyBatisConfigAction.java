package com.jhappy.mybateans.action;

import com.jhappy.mybateans.MyBatisConfigWatcher;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import org.netbeans.api.project.FileOwnerQuery;
import org.netbeans.api.project.Project;
import org.openide.awt.ActionID;
import org.openide.awt.ActionReference;
import org.openide.awt.ActionReferences;
import org.openide.awt.ActionRegistration;
import org.openide.filesystems.FileObject;
import org.openide.loaders.DataObject;
import org.openide.util.NbBundle;

@ActionID(
        category = "Edit",
        id = "com.jhappy.mybateans.actions.UnregisterMyBatisConfigAction"
)
@ActionRegistration(
        iconBase = "com/jhappy/mybateans/images/icon.png",
        displayName = "#CTL_UnregisterMyBatisConfigAction"
)
@ActionReferences({
    @ActionReference(path = "Loaders/text/xml/Actions", position = 1275),
    @ActionReference(path = "Editors/text/xml/Popup", position = 9701)
})
public final class UnregisterMyBatisConfigAction implements ActionListener {

    private final DataObject context;

    public UnregisterMyBatisConfigAction(DataObject context) {
        this.context = context;
    }

    @Override
    public void actionPerformed(ActionEvent ev) {
        if (context == null) {
            return;
        }
        FileObject fo = context.getPrimaryFile();
        if (fo == null || !fo.isData()) {
            return;
        }
        Project project = FileOwnerQuery.getOwner(fo);
        if (project == null) {
            return;
        }
        MyBatisConfigWatcher.unregisterMyBatisConfigXml(project, fo);
    }
}