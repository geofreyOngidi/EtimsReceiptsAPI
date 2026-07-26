package com.taxscanner.api.service;

import com.taxscanner.api.entity.TsReceipt;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

/**
 * Deliberately mirrors the layout of the frontend's client-side jsPDF
 * fallback (see api/client.js exportReceiptsPdf / downloadReceipt in the
 * React app) column-for-column, so a report generated here looks the
 * same as the placeholder the UI already produces in mock mode.
 */
@Service
public class PdfExportService {

    private static final String[] HEADERS = {"Invoice #", "Supplier PIN", "Supplier", "Excl. Tax", "Tax", "Amount", "Date", "eTIMS"};
    private static final float[] COL_WIDTHS = {70, 80, 190, 70, 60, 70, 70, 100};
    private static final float MARGIN = 30f;
    private static final float ROW_HEIGHT = 15f;
    private static final float PAGE_W = PDRectangle.A4.getHeight(); // landscape
    private static final float PAGE_H = PDRectangle.A4.getWidth();

    public byte[] buildLedgerPdf(String pin, String filterLabel, List<TsReceipt> receipts) {
        try (PDDocument doc = new PDDocument()) {
            PDFont bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            PDFont regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);

            PageCursor cursor = newLedgerPage(doc, bold, pin, filterLabel, receipts.size());

            for (TsReceipt r : receipts) {
                if (cursor.y < MARGIN + ROW_HEIGHT) {
                    cursor.stream.close();
                    cursor = newLedgerPage(doc, bold, pin, filterLabel, receipts.size());
                }
                String[] cells = {
                    orEmpty(r.getInvoiceNumber()), orEmpty(r.getSupplierPin()), orEmpty(r.getSupplierName()),
                    money(r.getTotalExclTax()), money(r.getTaxAmount()), money(r.getInvoiceAmount()),
                    r.getInvoiceDate() == null ? "" : r.getInvoiceDate().toString(), "Pending Verification"
                };
                writeRow(cursor.stream, regular, cells, cursor.y, 6.5f);
                cursor.y -= ROW_HEIGHT;
            }
            cursor.stream.close();

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            doc.save(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("Failed to build ledger PDF", e);
        }
    }

    private static class PageCursor {
        PDPageContentStream stream;
        float y;
    }

    private PageCursor newLedgerPage(PDDocument doc, PDFont bold, String pin, String filterLabel, int count) throws IOException {
        PDPage page = new PDPage(new PDRectangle(PAGE_W, PAGE_H));
        doc.addPage(page);
        PDPageContentStream stream = new PDPageContentStream(doc, page);

        float y = PAGE_H - MARGIN;
        stream.beginText();
        stream.setFont(bold, 13);
        stream.newLineAtOffset(MARGIN, y);
        stream.showText("TaxScanner \u2014 Receipt Ledger");
        stream.endText();

        stream.beginText();
        stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 9);
        stream.newLineAtOffset(MARGIN, y - 14);
        stream.showText(pin + "  \u00B7  " + filterLabel + "  \u00B7  " + count + " receipts");
        stream.endText();

        y -= 34;
        float x = MARGIN;
        stream.beginText();
        stream.setFont(bold, 8.5f);
        for (int i = 0; i < HEADERS.length; i++) {
            if (i == 0) {
                stream.newLineAtOffset(x, y);
            } else {
                stream.newLineAtOffset(COL_WIDTHS[i - 1], 0);
            }
            stream.showText(HEADERS[i]);
        }
        stream.endText();

        y -= 4;
        stream.setLineWidth(0.6f);
        stream.moveTo(MARGIN, y);
        stream.lineTo(MARGIN + sum(COL_WIDTHS), y);
        stream.stroke();
        y -= 14;

        PageCursor cursor = new PageCursor();
        cursor.stream = stream;
        cursor.y = y;
        return cursor;
    }

    private void writeRow(PDPageContentStream stream, PDFont font, String[] cells, float y, float size) throws IOException {
        float x = MARGIN;
        stream.beginText();
        stream.setFont(font, size);
        for (int i = 0; i < cells.length; i++) {
            if (i == 0) {
                stream.newLineAtOffset(x, y);
            } else {
                stream.newLineAtOffset(COL_WIDTHS[i - 1], 0);
            }
            stream.showText(truncate(cells[i], 30));
        }
        stream.endText();
    }

    /** One-page receipt-styled PDF — mirrors the frontend's single-receipt jsPDF layout (320x480pt page). */
    public byte[] buildSingleReceiptPdf(TsReceipt r) {
        try (PDDocument doc = new PDDocument()) {
            PDPage page = new PDPage(new PDRectangle(320, 480));
            doc.addPage(page);
            PDFont bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            PDFont regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);

            try (PDPageContentStream stream = new PDPageContentStream(doc, page)) {
                float y = 440;
                text(stream, bold, 13, 24, y, "TaxScanner");
                text(stream, regular, 8, 24, y - 13, "Ref #R" + r.getId());

                y -= 34;
                stream.setLineWidth(0.5f);
                stream.moveTo(24, y);
                stream.lineTo(296, y);
                stream.stroke();
                y -= 22;

                text(stream, bold, 11, 24, y, orEmpty(r.getSupplierName()));
                y -= 22;

                String[][] rows = {
                    {"Supplier PIN", orEmpty(r.getSupplierPin())},
                    {"Invoice #", orEmpty(r.getInvoiceNumber())},
                    {"Amount excl. tax", "KES " + money(r.getTotalExclTax())},
                    {"Tax", "KES " + money(r.getTaxAmount())},
                    {"Date", r.getInvoiceDate() == null ? "" : r.getInvoiceDate().toString()},
                    {"Source", TsReceipt.EXTRACTION_AI_VISION.equals(r.getExtractionMethod()) ? "AI Vision" : "Manual Entry"},
                    {"eTIMS Compliance", "Pending Verification"},
                };
                for (String[] row : rows) {
                    text(stream, regular, 9.5f, 24, y, row[0]);
                    text(stream, regular, 9.5f, 150, y, row[1]);
                    y -= 20;
                }

                y -= 6;
                stream.setLineWidth(1f);
                stream.moveTo(24, y);
                stream.lineTo(296, y);
                stream.stroke();
                y -= 22;

                text(stream, bold, 14, 24, y, "Total");
                text(stream, bold, 14, 150, y, "KES " + money(r.getInvoiceAmount()));
            }

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            doc.save(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("Failed to build single-receipt PDF", e);
        }
    }

    private void text(PDPageContentStream stream, PDFont font, float size, float x, float y, String value) throws IOException {
        stream.beginText();
        stream.setFont(font, size);
        stream.newLineAtOffset(x, y);
        stream.showText(value == null ? "" : value);
        stream.endText();
    }

    private String orEmpty(String v) {
        return v == null ? "" : v;
    }

    private String money(java.math.BigDecimal v) {
        return v == null ? "0.00" : v.setScale(2, java.math.RoundingMode.HALF_UP).toString();
    }

    private String truncate(String v, int max) {
        if (v == null) return "";
        return v.length() <= max ? v : v.substring(0, max - 3) + "...";
    }

    private float sum(float[] values) {
        float s = 0;
        for (float v : values) s += v;
        return s;
    }
}
