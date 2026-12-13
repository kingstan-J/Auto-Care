package com.autocare.invoice.service;

import com.autocare.common.exception.BusinessException;
import com.autocare.invoice.model.Invoice;
import com.autocare.invoice.model.InvoiceLineItem;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

@Service
public class InvoicePdfService {

    private static final Color NAVY = new Color(10, 17, 40);
    private static final Color ORANGE = new Color(249, 115, 22);
    private static final Color LIGHT_BG = new Color(248, 250, 252);
    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());

    public byte[] renderInvoicePdf(Invoice invoice) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(doc, baos);
            doc.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, NAVY);
            Font subTitleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, ORANGE);
            Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.BLACK);
            Font normalFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.DARK_GRAY);
            Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.WHITE);

            Paragraph header = new Paragraph(invoice.getWorkshopName(), titleFont);
            doc.add(header);
            doc.add(new Paragraph(invoice.getWorkshopAddress(), normalFont));
            doc.add(new Paragraph(
                    "Phone: " + invoice.getWorkshopPhone() + "  |  Email: " + invoice.getWorkshopEmail(),
                    normalFont
            ));
            doc.add(new Paragraph(" "));

            Paragraph invTitle = new Paragraph("DIGITAL SERVICE INVOICE: " + invoice.getInvoiceNumber(), subTitleFont);
            doc.add(invTitle);
            doc.add(new Paragraph("Issued: " + DATE_FMT.format(invoice.getIssuedAt())
                    + "   |   Payment Status: " + invoice.getPaymentStatus().name(), boldFont));
            doc.add(new Paragraph(" "));

            // Customer & Vehicle details table
            PdfPTable meta = new PdfPTable(2);
            meta.setWidthPercentage(100);
            meta.setSpacingAfter(12f);

            PdfPCell custCell = new PdfPCell();
            custCell.setBackgroundColor(LIGHT_BG);
            custCell.setPadding(8f);
            custCell.addElement(new Paragraph("BILL TO", boldFont));
            custCell.addElement(new Paragraph(invoice.getCustomerName(), normalFont));
            custCell.addElement(new Paragraph(invoice.getCustomerEmail(), normalFont));
            custCell.addElement(new Paragraph(invoice.getCustomerPhone(), normalFont));

            PdfPCell vehCell = new PdfPCell();
            vehCell.setBackgroundColor(LIGHT_BG);
            vehCell.setPadding(8f);
            vehCell.addElement(new Paragraph("VEHICLE DETAILS", boldFont));
            vehCell.addElement(new Paragraph(invoice.getVehicleSummary(), normalFont));
            vehCell.addElement(new Paragraph("Reg. No: " + invoice.getRegistrationNumber(), boldFont));

            meta.addCell(custCell);
            meta.addCell(vehCell);
            doc.add(meta);

            // Itemized table
            PdfPTable table = new PdfPTable(new float[]{4.5f, 2f, 1f, 1.5f, 1.5f});
            table.setWidthPercentage(100);
            table.setSpacingAfter(12f);

            for (String col : new String[]{"Description", "Category", "Qty", "Unit Price", "Total"}) {
                PdfPCell cell = new PdfPCell(new Phrase(col, headerFont));
                cell.setBackgroundColor(NAVY);
                cell.setPadding(6f);
                table.addCell(cell);
            }

            for (InvoiceLineItem item : invoice.getLineItems()) {
                table.addCell(new PdfPCell(new Phrase(item.getDescription(), normalFont)));
                table.addCell(new PdfPCell(new Phrase(item.getCategory(), normalFont)));
                PdfPCell qtyCell = new PdfPCell(new Phrase(String.valueOf(item.getQuantity()), normalFont));
                qtyCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
                table.addCell(qtyCell);

                PdfPCell unitCell = new PdfPCell(new Phrase("Rs. " + item.getUnitPrice(), normalFont));
                unitCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
                table.addCell(unitCell);

                PdfPCell totalCell = new PdfPCell(new Phrase("Rs. " + item.getLineTotal(), normalFont));
                totalCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
                table.addCell(totalCell);
            }
            doc.add(table);

            // Totals summary
            PdfPTable totals = new PdfPTable(2);
            totals.setWidthPercentage(48);
            totals.setHorizontalAlignment(Element.ALIGN_RIGHT);

            addSummaryRow(totals, "Labour Charges:", "Rs. " + invoice.getLabourCharges(), normalFont);
            addSummaryRow(totals, "Spare Parts Charges:", "Rs. " + invoice.getSparePartsCharges(), normalFont);
            addSummaryRow(totals, "Additional Repairs:", "Rs. " + invoice.getAdditionalCharges(), normalFont);
            addSummaryRow(totals, "Subtotal:", "Rs. " + invoice.getSubtotal(), boldFont);
            addSummaryRow(totals, "Discount:", "-Rs. " + invoice.getDiscountAmount(), normalFont);
            addSummaryRow(totals, "Tax (" + invoice.getTaxRatePercent() + "%):", "Rs. " + invoice.getTaxAmount(), normalFont);
            addSummaryRow(totals, "FINAL AMOUNT:", "Rs. " + invoice.getFinalAmount(), titleFont);

            doc.add(totals);
            doc.close();
            return baos.toByteArray();
        } catch (DocumentException | java.io.IOException ex) {
            throw new BusinessException("Failed to generate invoice PDF", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    private void addSummaryRow(PdfPTable table, String label, String value, Font font) {
        PdfPCell l = new PdfPCell(new Phrase(label, font));
        l.setBorder(PdfPCell.NO_BORDER);
        l.setPadding(3f);
        PdfPCell v = new PdfPCell(new Phrase(value, font));
        v.setBorder(PdfPCell.NO_BORDER);
        v.setHorizontalAlignment(Element.ALIGN_RIGHT);
        v.setPadding(3f);
        table.addCell(l);
        table.addCell(v);
    }
}
