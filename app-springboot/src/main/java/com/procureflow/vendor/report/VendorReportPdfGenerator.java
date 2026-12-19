package com.procureflow.vendor.report;

import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Font;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.procureflow.vendor.VendorPerformanceEntry;
import com.procureflow.vendor.VendorPerformanceReport;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;

/** Renders a VendorPerformanceReport as a PDF for the /report/pdf demo endpoint. */
@Component
public class VendorReportPdfGenerator {

    public byte[] generate(VendorPerformanceReport report) {
        Document document = new Document();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            PdfWriter.getInstance(document, out);
            document.open();

            Font titleFont = new Font(Font.HELVETICA, 16, Font.BOLD);
            document.add(new Paragraph("Vendor Performance Report", titleFont));
            document.add(new Paragraph("Period: " + report.from() + " to " + report.to()));
            document.add(Chunk.NEWLINE);

            if (report.noActivity()) {
                document.add(new Paragraph("No vendor activity in this period."));
            } else {
                PdfPTable table = new PdfPTable(6);
                table.setWidthPercentage(100);
                addHeaderCell(table, "Vendor");
                addHeaderCell(table, "Avg Rating");
                addHeaderCell(table, "Rated Orders");
                addHeaderCell(table, "Deliveries");
                addHeaderCell(table, "On-Time %");
                addHeaderCell(table, "Mismatches");

                for (VendorPerformanceEntry entry : report.entries()) {
                    table.addCell(entry.vendorName());
                    table.addCell(String.format("%.1f", entry.averageRating()));
                    table.addCell(String.valueOf(entry.ratedOrderCount()));
                    table.addCell(String.valueOf(entry.deliveryCount()));
                    table.addCell(String.format("%.0f%%", entry.onTimeDeliveryRate() * 100));
                    table.addCell(String.valueOf(entry.mismatchCount()));
                }
                document.add(table);
            }

            document.close();
        } catch (DocumentException e) {
            throw new IllegalStateException("Failed to generate vendor report PDF", e);
        }
        return out.toByteArray();
    }

    private void addHeaderCell(PdfPTable table, String text) {
        PdfPCell cell = new PdfPCell(new Paragraph(text));
        table.addCell(cell);
    }
}
