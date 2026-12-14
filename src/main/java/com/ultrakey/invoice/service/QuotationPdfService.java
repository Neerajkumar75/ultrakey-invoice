
package com.ultrakey.invoice.service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;

import org.springframework.stereotype.Service;

import com.ultrakey.invoice.entity.Quotation;
import com.ultrakey.invoice.entity.QuotationItem;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

@Service
public class QuotationPdfService {

    // COMPANY DETAILS
    private static final String COMPANY_NAME = "ULTRAKEY IT SOLUTIONS";
    private static final String COMPANY_TAGLINE =
            "Technology | Innovation | Solutions";

    // Replace these placeholders with verified company details.
    private static final String COMPANY_ADDRESS =
            "Hyderabad, Telangana";
    private static final String COMPANY_PHONE =
            "Phone: Update company phone";
    private static final String COMPANY_EMAIL =
            "Email: Update official email";
    private static final String COMPANY_GSTIN =
            "GSTIN: Update GSTIN";

    // COLORS
    private static final Color NAVY = new Color(25, 48, 87);
    private static final Color BLUE = new Color(42, 91, 160);
    private static final Color LIGHT_BLUE = new Color(235, 242, 252);
    private static final Color LIGHT_GREY = new Color(245, 247, 250);
    private static final Color BORDER = new Color(220, 226, 235);
    private static final Color DARK = new Color(45, 52, 65);
    private static final Color GREY = new Color(110, 120, 135);
    private static final Color WHITE = Color.WHITE;

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    private final DecimalFormat currencyFormat =
            new DecimalFormat("#,##0.00");

    public byte[] generateQuotationPdf(Quotation quotation) {

        ByteArrayOutputStream outputStream =
                new ByteArrayOutputStream();

        // Compact A4 page with smaller margins
        Document document = new Document(
                PageSize.A4, 28, 28, 25, 25);

        try {
            PdfWriter.getInstance(document, outputStream);
            document.open();

            // FONTS
            Font companyFont = font(19, NAVY, true);
            Font titleFont = font(16, WHITE, true);
            Font sectionFont = font(9, NAVY, true);
            Font normalFont = font(8, DARK, false);
            Font boldFont = font(8, DARK, true);
            Font smallFont = font(7, GREY, false);
            Font whiteFont = font(7, WHITE, true);

            // 1. COMPANY HEADER
            PdfPTable header = new PdfPTable(2);
            header.setWidthPercentage(100);
            header.setWidths(new float[]{65, 35});

            PdfPCell companyCell = new PdfPCell();
            companyCell.setBorder(Rectangle.NO_BORDER);
            companyCell.setPadding(5);

            companyCell.addElement(
                    new Paragraph(COMPANY_NAME, companyFont));
            companyCell.addElement(
                    new Paragraph(COMPANY_TAGLINE, smallFont));
            companyCell.addElement(
                    new Paragraph(COMPANY_ADDRESS, smallFont));
            companyCell.addElement(
                    new Paragraph(COMPANY_PHONE, smallFont));
            companyCell.addElement(
                    new Paragraph(COMPANY_EMAIL, smallFont));
            companyCell.addElement(
                    new Paragraph(COMPANY_GSTIN, smallFont));

            header.addCell(companyCell);

            PdfPCell titleCell = new PdfPCell();
            titleCell.setBackgroundColor(NAVY);
            titleCell.setBorder(Rectangle.NO_BORDER);
            titleCell.setPadding(12);
            titleCell.setVerticalAlignment(Element.ALIGN_MIDDLE);

            Paragraph title = new Paragraph("QUOTATION", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            titleCell.addElement(title);

            Paragraph subtitle = new Paragraph(
                    "BUSINESS PROPOSAL", whiteFont);
            subtitle.setAlignment(Element.ALIGN_CENTER);
            titleCell.addElement(subtitle);

            header.addCell(titleCell);
            document.add(header);

            addGap(document, 7);

            // 2. QUOTATION INFORMATION
            addSection(document, "QUOTATION DETAILS", sectionFont);

            PdfPTable details = new PdfPTable(2);
            details.setWidthPercentage(100);
            details.setWidths(new float[]{1, 1});

            addInfo(details, "Quotation Number",
                    safe(quotation.getQuotationNumber()), boldFont, smallFont);

            addInfo(details, "Status",
                    safe(quotation.getStatus()), boldFont, smallFont);

            addInfo(details, "Issue Date",
                    safe(quotation.getQuotationDate()), boldFont, smallFont);

            addInfo(details, "Valid Until",
                    safe(quotation.getValidUntil()), boldFont, smallFont);

            document.add(details);

            addGap(document, 6);

            // 3. CUSTOMER DETAILS
            addSection(document, "PREPARED FOR", sectionFont);

            PdfPTable client = new PdfPTable(1);
            client.setWidthPercentage(100);

            PdfPCell clientCell = new PdfPCell(
                    new Phrase(safe(quotation.getClientName()), boldFont));

            clientCell.setBackgroundColor(LIGHT_BLUE);
            clientCell.setBorderColor(BORDER);
            clientCell.setPadding(6);

            client.addCell(clientCell);
            document.add(client);

            addGap(document, 6);

            // 4. ITEM DETAILS
            addSection(document, "PRODUCTS / SERVICES", sectionFont);

            PdfPTable items = new PdfPTable(6);
            items.setWidthPercentage(100);
            items.setWidths(new float[]{32, 8, 15, 10, 17, 18});

            addHeader(items, "DESCRIPTION", whiteFont);
            addHeader(items, "QTY", whiteFont);
            addHeader(items, "UNIT PRICE", whiteFont);
            addHeader(items, "GST %", whiteFont);
            addHeader(items, "GST AMOUNT", whiteFont);
            addHeader(items, "TOTAL", whiteFont);

            BigDecimal subtotal = ZERO;
            BigDecimal totalGst = ZERO;
            BigDecimal grandTotal = ZERO;

            if (quotation.getItems() != null) {
                for (QuotationItem item : quotation.getItems()) {

                    if (item == null) {
                        continue;
                    }

                    BigDecimal price = item.getUnitPrice() == null
                            ? ZERO : item.getUnitPrice();

                    int quantity = item.getQuantity() == null
                            ? 0 : item.getQuantity();

                    BigDecimal gstRate = item.getGstPercentage() == null
                            ? ZERO : item.getGstPercentage();

                    BigDecimal taxable = price.multiply(
                            BigDecimal.valueOf(quantity));

                    BigDecimal gst = taxable.multiply(gstRate)
                            .divide(new BigDecimal("100"),
                                    2, RoundingMode.HALF_UP);

                    BigDecimal total = item.getTotal() == null
                            ? taxable.add(gst) : item.getTotal();

                    subtotal = subtotal.add(taxable);
                    totalGst = totalGst.add(gst);
                    grandTotal = grandTotal.add(total);

                    addBody(items, safe(item.getDescription()),
                            normalFont, Element.ALIGN_LEFT);

                    addBody(items, String.valueOf(quantity),
                            normalFont, Element.ALIGN_CENTER);

                    addBody(items, format(price),
                            normalFont, Element.ALIGN_RIGHT);

                    addBody(items, format(gstRate) + "%",
                            normalFont, Element.ALIGN_CENTER);

                    addBody(items, format(gst),
                            normalFont, Element.ALIGN_RIGHT);

                    addBody(items, format(total),
                            boldFont, Element.ALIGN_RIGHT);
                }
            }

            document.add(items);

            addGap(document, 6);

            // 5. PRICE SUMMARY
            PdfPTable summary = new PdfPTable(2);
            summary.setWidthPercentage(48);
            summary.setHorizontalAlignment(Element.ALIGN_RIGHT);
            summary.setWidths(new float[]{55, 45});

            addSummary(summary, "Subtotal",
                    "Rs. " + format(subtotal), normalFont, false);

            addSummary(summary, "Total GST",
                    "Rs. " + format(totalGst), normalFont, false);

            addSummary(summary, "GRAND TOTAL",
                    "Rs. " + format(grandTotal), boldFont, true);

            document.add(summary);

            addGap(document, 8);

            // 6. TERMS AND SIGNATURE
            PdfPTable bottom = new PdfPTable(2);
            bottom.setWidthPercentage(100);
            bottom.setWidths(new float[]{60, 40});

            PdfPCell termsCell = new PdfPCell();
            termsCell.setBorderColor(BORDER);
            termsCell.setPadding(6);

            termsCell.addElement(
                    new Paragraph("TERMS & CONDITIONS", sectionFont));

            termsCell.addElement(new Paragraph(
                    "1. Quotation is valid until the date mentioned above.",
                    smallFont));
            termsCell.addElement(new Paragraph(
                    "2. Additional requirements may involve extra charges.",
                    smallFont));
            termsCell.addElement(new Paragraph(
                    "3. Work starts after written client confirmation.",
                    smallFont));
            termsCell.addElement(new Paragraph(
                    "4. Applicable taxes are charged as per prevailing rules.",
                    smallFont));

            bottom.addCell(termsCell);

            PdfPCell signatureCell = new PdfPCell();
            signatureCell.setBorderColor(BORDER);
            signatureCell.setPadding(6);

            signatureCell.addElement(new Paragraph(
                    "AUTHORIZED SIGNATURE", sectionFont));

            signatureCell.addElement(new Paragraph(
                    "\n\n________________________", normalFont));

            signatureCell.addElement(new Paragraph(
                    "For " + COMPANY_NAME, smallFont));

            bottom.addCell(signatureCell);

            document.add(bottom);

            addGap(document, 7);

            // 7. FOOTER
            PdfPTable footer = new PdfPTable(1);
            footer.setWidthPercentage(100);

            PdfPCell footerCell = new PdfPCell();
            footerCell.setBackgroundColor(NAVY);
            footerCell.setBorder(Rectangle.NO_BORDER);
            footerCell.setPadding(7);

            Paragraph thankYou = new Paragraph(
                    "THANK YOU FOR YOUR BUSINESS!",
                    FontFactory.getFont(
                            FontFactory.HELVETICA_BOLD, 9, WHITE));

            thankYou.setAlignment(Element.ALIGN_CENTER);
            footerCell.addElement(thankYou);

            Paragraph contact = new Paragraph(
                    COMPANY_NAME + " | " + COMPANY_EMAIL,
                    FontFactory.getFont(
                            FontFactory.HELVETICA, 7, WHITE));

            contact.setAlignment(Element.ALIGN_CENTER);
            footerCell.addElement(contact);

            footer.addCell(footerCell);
            document.add(footer);

            document.close();

        } catch (Exception e) {
            if (document.isOpen()) {
                document.close();
            }

            throw new RuntimeException(
                    "Error generating quotation PDF", e);
        }

        return outputStream.toByteArray();
    }

    // HELPER METHODS

    private Font font(float size, Color color, boolean bold) {
        return FontFactory.getFont(
                bold ? FontFactory.HELVETICA_BOLD
                     : FontFactory.HELVETICA,
                size, color);
    }

    private void addSection(
            Document document, String text, Font font)
            throws Exception {

        Paragraph p = new Paragraph(text, font);
        p.setSpacingBefore(3);
        p.setSpacingAfter(4);
        document.add(p);
    }

    private void addGap(Document document, float size)
            throws Exception {

        Paragraph p = new Paragraph(" ");
        p.setLeading(size);
        p.setSpacingAfter(0);
        document.add(p);
    }

    private void addInfo(
            PdfPTable table,
            String label,
            String value,
            Font valueFont,
            Font labelFont) {

        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(LIGHT_GREY);
        cell.setBorderColor(BORDER);
        cell.setPadding(5);

        cell.addElement(new Paragraph(label.toUpperCase(), labelFont));
        cell.addElement(new Paragraph(value, valueFont));

        table.addCell(cell);
    }

    private void addHeader(
            PdfPTable table, String value, Font font) {

        PdfPCell cell = new PdfPCell(new Phrase(value, font));
        cell.setBackgroundColor(NAVY);
        cell.setBorderColor(WHITE);
        cell.setPadding(5);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);

        table.addCell(cell);
    }

    private void addBody(
            PdfPTable table,
            String value,
            Font font,
            int alignment) {

        PdfPCell cell = new PdfPCell(new Phrase(value, font));
        cell.setBorderColor(BORDER);
        cell.setPadding(5);
        cell.setHorizontalAlignment(alignment);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);

        table.addCell(cell);
    }

    private void addSummary(
            PdfPTable table,
            String label,
            String value,
            Font font,
            boolean highlight) {

        PdfPCell left = new PdfPCell(new Phrase(label, font));
        PdfPCell right = new PdfPCell(new Phrase(value, font));

        Color background = highlight ? NAVY : LIGHT_GREY;

        left.setBackgroundColor(background);
        right.setBackgroundColor(background);

        if (highlight) {
            left.setPhrase(new Phrase(label,
                    FontFactory.getFont(
                            FontFactory.HELVETICA_BOLD, 8, WHITE)));

            right.setPhrase(new Phrase(value,
                    FontFactory.getFont(
                            FontFactory.HELVETICA_BOLD, 8, WHITE)));
        }

        left.setBorderColor(BORDER);
        right.setBorderColor(BORDER);

        left.setPadding(5);
        right.setPadding(5);

        right.setHorizontalAlignment(Element.ALIGN_RIGHT);

        table.addCell(left);
        table.addCell(right);
    }

    private String safe(Object value) {
        return value == null ? "N/A" : value.toString();
    }

    private String format(BigDecimal value) {
        if (value == null) {
            value = ZERO;
        }

        return currencyFormat.format(
                value.setScale(2, RoundingMode.HALF_UP));
    }
}
