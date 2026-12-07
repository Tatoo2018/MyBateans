package com.jhappy.mybateans.validators;

import org.openide.filesystems.FileObject;

public record ValidationIssue(
        FileObject file,
        String severity,
        String message,
        int offset,
        int length
) {
}