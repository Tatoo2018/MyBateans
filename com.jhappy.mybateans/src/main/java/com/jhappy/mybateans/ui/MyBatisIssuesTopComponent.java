package com.jhappy.mybateans.ui;

import com.jhappy.mybateans.MyBatisIssueManager;
import com.jhappy.mybateans.validators.ValidationIssue;
import java.awt.BorderLayout;
import java.awt.EventQueue;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import javax.swing.text.StyledDocument;
import org.openide.awt.ActionID;
import org.openide.awt.ActionReference;
import org.openide.cookies.EditorCookie;
import org.openide.cookies.LineCookie;
import org.openide.filesystems.FileObject;
import org.openide.filesystems.FileUtil;
import org.openide.loaders.DataObject;
import org.openide.text.Line;
import org.openide.text.NbDocument;
import org.openide.util.Exceptions;
import org.openide.util.NbBundle;
import org.openide.windows.TopComponent;

@TopComponent.Description(
        preferredID = "MyBatisIssuesTopComponent",
        persistenceType = TopComponent.PERSISTENCE_ALWAYS
)
@TopComponent.Registration(
        mode = "output",
        openAtStartup = false
)
@ActionID(
        category = "Window",
        id = "com.jhappy.mybateans.ui.MyBatisIssuesTopComponent"
)
@ActionReference(
        path = "Menu/Window",
        position = 900
)
@NbBundle.Messages({
    "CTL_MyBatisIssuesTopComponent=MyBatis Issues",
    "HINT_MyBatisIssuesTopComponent=MyBatis validation errors"
})
@TopComponent.OpenActionRegistration(
        displayName = "#CTL_MyBatisIssuesTopComponent",
        preferredID = "MyBatisIssuesTopComponent"
)
public final class MyBatisIssuesTopComponent extends TopComponent {

    private final DefaultTableModel tableModel;
    private final JTable table;
    private final List<MyBatisIssueManager.IssueEntry> currentEntries = new ArrayList<>();

    public MyBatisIssuesTopComponent() {
        setName(Bundle.CTL_MyBatisIssuesTopComponent());
        setToolTipText(Bundle.HINT_MyBatisIssuesTopComponent());
        setLayout(new BorderLayout());

        tableModel = new DefaultTableModel(
                new Object[]{"Severity", "File", "Offset", "Length", "Message"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);

        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && e.getButton() == MouseEvent.BUTTON1) {
                    jumpToSelectedRow();
                }
            }
        });

        table.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    e.consume();
                    jumpToSelectedRow();
                }
            }
        });

        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    public void setIssueEntries(List<MyBatisIssueManager.IssueEntry> entries) {
        Runnable updateTask = () -> {
            currentEntries.clear();
            tableModel.setRowCount(0);

            if (entries == null || entries.isEmpty()) {
                return;
            }

            currentEntries.addAll(entries);
            for (MyBatisIssueManager.IssueEntry entry : entries) {
                ValidationIssue issue = entry.issue();
                tableModel.addRow(new Object[]{
                    issue.severity(),
                    entry.fileName(),
                    issue.offset(),
                    issue.length(),
                    issue.message()
                });
            }
        };

        if (EventQueue.isDispatchThread()) {
            updateTask.run();
        } else {
            EventQueue.invokeLater(updateTask);
        }
    }

    private void jumpToSelectedRow() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        if (modelRow < 0 || modelRow >= currentEntries.size()) {
            return;
        }

        openIssueEntry(currentEntries.get(modelRow));
    }

    private void openIssueEntry(MyBatisIssueManager.IssueEntry entry) {
        ValidationIssue issue = entry.issue();
        FileObject target = resolveFileObject(entry, issue);
        if (target == null || !target.isValid()) {
            return;
        }

        try {
            DataObject dobj = DataObject.find(target);
            EditorCookie ec = dobj.getLookup().lookup(EditorCookie.class);
            if (ec == null) {
                return;
            }
            ec.open();
            StyledDocument doc = ec.openDocument();

            LineCookie lc = dobj.getLookup().lookup(LineCookie.class);
            if (lc != null && doc != null && issue.offset() >= 0) {
                int maxOffset = Math.max(0, doc.getLength() - 1);
                int safeOffset = Math.min(issue.offset(), maxOffset);
                int lineIndex = NbDocument.findLineNumber(doc, safeOffset);
                int colIndex = Math.max(0, NbDocument.findLineColumn(doc, safeOffset));

                Line.Set lineSet = lc.getLineSet();
                int lineCount = lineSet.getLines().size();
                if (lineCount > 0) {
                    int clampedLine = Math.min(Math.max(0, lineIndex), lineCount - 1);
                    Line line = lineSet.getCurrent(clampedLine);
                    if (line != null) {
                        line.show(Line.ShowOpenType.OPEN, Line.ShowVisibilityType.FOCUS, colIndex);
                    }
                }
            }
        } catch (IOException ex) {
            Exceptions.printStackTrace(ex);
        }
    }

    private FileObject resolveFileObject(MyBatisIssueManager.IssueEntry entry, ValidationIssue issue) {
        if (issue.file() != null && issue.file().isValid()) {
            return issue.file();
        }
        if (entry.fileObject() != null && entry.fileObject().isValid()) {
            return entry.fileObject();
        }
        if (entry.filePath() != null && !entry.filePath().isEmpty()) {
            return FileUtil.toFileObject(new java.io.File(entry.filePath()));
        }
        return null;
    }
}