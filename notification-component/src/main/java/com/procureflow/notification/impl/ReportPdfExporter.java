package com.procureflow.notification.impl;

import com.procureflow.notification.MonthlyProcessReport;

// Turns a monthly report into a PDF. The PDF library is chosen by the wrapping app.
public interface ReportPdfExporter {

    // Returns the content of the PDF file.
    byte[] export(MonthlyProcessReport report);
}
