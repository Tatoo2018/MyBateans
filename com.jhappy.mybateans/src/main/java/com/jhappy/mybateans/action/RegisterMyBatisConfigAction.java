package com.jhappy.mybateans.action;

import com.jhappy.mybateans.MyBatisConfigWatcher;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import org.openide.awt.ActionID;
import org.openide.awt.ActionReference;
import org.openide.awt.ActionReferences;
import org.openide.awt.ActionRegistration;
import org.openide.filesystems.FileObject;
import org.openide.loaders.DataObject;





@ActionID(category = "Edit",id = "com.jhappy.mybateans.actions.RegisterMyBatisConfigAction")
@ActionRegistration(iconBase = "com/jhappy/mybateans/images/icon.png", displayName = "#CTL_RegisterMyBatisConfigAction")
@ActionReferences({
   @ActionReference(path = "Loaders/text/xml/Actions",position = 1274,separatorBefore = 1271),
   @ActionReference(path = "Editors/text/xml/Popup", position = 9700)
})
public final class RegisterMyBatisConfigAction implements ActionListener {

    private final DataObject context;

    public RegisterMyBatisConfigAction(DataObject context) {
        this.context = context;
    }

    @Override
    public void actionPerformed(ActionEvent ev) {
        if (context == null) {
            return;
        }
        FileObject fo = context.getPrimaryFile();
        if (fo == null || !fo.isValid() || !fo.isData()) {
            return;
        }
        if (!"xml".equalsIgnoreCase(fo.getExt())) {
            return;
        }
        MyBatisConfigWatcher.registerConfig(fo);
    }
    
    
}