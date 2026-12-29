package com.procureflow.notification.report;

import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Font;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.procureflow.notification.CycleTimeReport;
import com.procureflow.notification.MonthlyProcessReport;
import com.procureflow.notification.StageCycleTime;
import com.procureflow.notification.impl.ReportPdfExporter;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;

// Renders the monthly process report as a PDF with OpenPDF.
@Component
public class MonthlyReportPdfExporter implements ReportPdfExporter {

    @Override
    public byte[] export(MonthlyProcessReport report) {
        Document document = new Document();
        ByteArrayOutputStream pdfOutput = new ByteArrayOutputStream();
        try {
            PdfWriter.getInstance(document, pdfOutput);
            document.open();

            Font titleFont = new Font(Font.HELVETICA, 16, Font.BOLD);
            document.add(new Paragraph("Monthly Process Report", titleFont));
            document.add(new Paragraph("Month: " + report.month()));
            document.add(Chunk.NEWLINE);

            CycleTimeReport cycleTimes = report.cycleTimes();
            if (cycleTimes.noActivity()) {
                document.add(new Paragraph("There was no request activity in this month."));
            }
            if (!cycleTimes.stages().isEmpty()) {
                document.add(createStageTable(cycleTimes));
                document.add(new Paragraph("Bottleneck stage: " + cycleTimes.bottleneckStage()));
                document.add(new Paragraph("Average end-to-end time: "
                        + formatHours(cycleTimes.averageEndToEndHours()) + " hours"));
            }
            document.add(new Paragraph("Requests completed: " + report.requestsCompleted()));
            document.add(new Paragraph("Requests in progress: " + report.requestsInProgress()));
            document.add(new Paragraph("Alerts sent: " + report.alertsSent()));
            document.add(new Paragraph("Reminders sent: " + report.remindersSent()));

            document.close();
        } catch (DocumentException e) {
            throw new IllegalStateException("Failed to generate the monthly process report PDF", e);
        }
        return pdfOutput.toByteArray();
    }

    // Creates the table with one row for each stage.
    private PdfPTable createStageTable(CycleTimeReport cycleTimes) {
        PdfPTable stageTable = new PdfPTable(new float[]{4, 1, 1, 1, 1});
        stageTable.setWidthPercentage(100);
        stageTable.addCell("Stage");
        stageTable.addCell("Requests");
        stageTable.addCell("Avg hours");
        stageTable.addCell("Min hours");
        stageTable.addCell("Max hours");
        for (StageCycleTime stage : cycleTimes.stages()) {
            stageTable.addCell(stage.stageName());
            stageTable.addCell(String.valueOf(stage.requestCount()));
            stageTable.addCell(formatHours(stage.averageHours()));
            stageTable.addCell(formatHours(stage.minHours()));
            stageTable.addCell(formatHours(stage.maxHours()));
        }
        return stageTable;
    }

    // Shows hours with one decimal place, for example 2.5.
    private String formatHours(double hours) {
        return String.format("%.1f", hours);
    }
}
