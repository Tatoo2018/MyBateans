package com.jhappy.mybateans.validators;

import java.util.ArrayList;
import java.util.List;
import javax.swing.text.Document;
import org.netbeans.modules.parsing.spi.Parser;
import org.netbeans.modules.parsing.spi.ParserResultTask;
import org.netbeans.modules.parsing.spi.Scheduler;
import org.netbeans.modules.parsing.spi.SchedulerEvent;
import org.netbeans.spi.editor.hints.ErrorDescription;
import org.netbeans.spi.editor.hints.ErrorDescriptionFactory;
import org.netbeans.spi.editor.hints.HintsController;
import org.netbeans.spi.editor.hints.Severity;

/**
 *
 * @author th
 */
public class MyBatisValidationTask extends ParserResultTask {

    @Override
    public void run(Parser.Result result, SchedulerEvent event) {

        List<ValidationIssue> issues = MyBatisValidator.validate(result);

        Document doc = result.getSnapshot()
                .getSource()
                .getDocument(false);

        if (doc == null) {
            return;
        }

        List<ErrorDescription> errors = new ArrayList<>();

        for (ValidationIssue issue : issues) {

            errors.add(ErrorDescriptionFactory.createErrorDescription(
                    Severity.ERROR,
                    issue.message(),
                    issue.file(),
                    issue.offset(),
                    issue.offset() + issue.length()
            ));
        }

        HintsController.setErrors(doc, "MyBatis", errors);
    }

    @Override
    public int getPriority() {
        return 100;
    }

    @Override
    public Class<? extends Scheduler> getSchedulerClass() {
        return Scheduler.CURSOR_SENSITIVE_TASK_SCHEDULER;
    }

    @Override
    public void cancel() {
    }

}
