
package com.ultrakey.invoice.service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.springframework.stereotype.Service;

import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import com.ultrakey.invoice.entity.Invoice;
import com.ultrakey.invoice.entity.Payment;

@Service
public class InvoicePdfService {

    private static final Color NAVY =
            new Color(17, 28, 53);

    private static final Color BLUE =
            new Color(83, 109, 254);

    private static final Color CYAN =
            new Color(0, 190, 255);

    private static final Color LIGHT_BLUE =
            new Color(239, 243, 255);

    private static final Color LIGHT_GREY =
            new Color(247, 249, 252);

    private static final Color GREY =
            new Color(110, 122, 145);

    private static final Color DARK =
            new Color(35, 47, 68);

    private static final Color GREEN =
            new Color(21, 148, 92);

    private static final Color RED =
            new Color(220, 89, 103);

    private static final Color BORDER =
            new Color(225, 230, 240);

    private final DecimalFormat moneyFormat =
            new DecimalFormat("#,##0.00");

    private final DateTimeFormatter dateFormatter =
            DateTimeFormatter.ofPattern("dd MMM yyyy");

    public byte[] generateInvoicePdf(
            Invoice invoice,
            List<Payment> payments,
            BigDecimal paidAmount,
            BigDecimal balance,
            String paymentStatus) {

        try {

            ByteArrayOutputStream output =
                    new ByteArrayOutputStream();

            Document document = new Document(
                    PageSize.A4,
                    38, 38, 38, 38
            );

            PdfWriter.getInstance(document, output);

            document.open();

            Font companyUltraFont =
                    FontFactory.getFont(
                            FontFactory.HELVETICA_BOLD,
                            25,
                            Color.WHITE
                    );

            Font companyKeyFont =
                    FontFactory.getFont(
                            FontFactory.HELVETICA_BOLD,
                            25,
                            CYAN
                    );

            Font subtitleFont =
                    FontFactory.getFont(
                            FontFactory.HELVETICA_BOLD,
                            10,
                            Color.WHITE
                    );

            Font invoiceTitleFont =
                    FontFactory.getFont(
                            FontFactory.HELVETICA_BOLD,
                            23,
                            Color.WHITE
                    );

            Font headingFont =
                    FontFactory.getFont(
                            FontFactory.HELVETICA_BOLD,
                            11,
                            NAVY
                    );

            Font normalFont =
                    FontFactory.getFont(
                            FontFactory.HELVETICA,
                            9,
                            DARK
                    );

            Font smallFont =
                    FontFactory.getFont(
                            FontFactory.HELVETICA,
                            8,
                            GREY
                    );

            Font boldFont =
                    FontFactory.getFont(
                            FontFactory.HELVETICA_BOLD,
                            9,
                            DARK
                    );

            Font whiteSmallFont =
                    FontFactory.getFont(
                            FontFactory.HELVETICA_BOLD,
                            8,
                            Color.WHITE
                    );

            Font totalFont =
                    FontFactory.getFont(
                            FontFactory.HELVETICA_BOLD,
                            14,
                            BLUE
                    );

            // =====================================
            // COMPANY HEADER
            // =====================================

            PdfPTable header = new PdfPTable(2);

            header.setWidthPercentage(100);
            header.setWidths(new float[]{65, 35});
            header.setSpacingAfter(22);

            PdfPCell companyCell = new PdfPCell();

            companyCell.setBackgroundColor(NAVY);
            companyCell.setBorderColor(NAVY);
            companyCell.setPadding(20);
            companyCell.setMinimumHeight(105);

            Phrase brandName = new Phrase();

            brandName.add(
                    new Chunk("ULTRA", companyUltraFont)
            );

            brandName.add(
                    new Chunk("KEY", companyKeyFont)
            );

            Paragraph company = new Paragraph(brandName);

            company.setSpacingAfter(5);

            companyCell.addElement(company);

            Paragraph subtitle = new Paragraph(
                    "IT SOLUTIONS PVT LTD",
                    subtitleFont
            );

            subtitle.setSpacingBefore(2);

            companyCell.addElement(subtitle);

            PdfPCell invoiceCell = new PdfPCell();

            invoiceCell.setBackgroundColor(BLUE);
            invoiceCell.setBorderColor(BLUE);
            invoiceCell.setPadding(20);
            invoiceCell.setVerticalAlignment(
                    Element.ALIGN_MIDDLE
            );

            Paragraph invoiceTitle = new Paragraph(
                    "INVOICE",
                    invoiceTitleFont
            );

            invoiceTitle.setAlignment(Element.ALIGN_RIGHT);

            invoiceCell.addElement(invoiceTitle);

            Paragraph invoiceNumber = new Paragraph(
                    safe(invoice.getInvoiceNumber()),
                    whiteSmallFont
            );

            invoiceNumber.setAlignment(Element.ALIGN_RIGHT);
            invoiceNumber.setSpacingBefore(8);

            invoiceCell.addElement(invoiceNumber);

            header.addCell(companyCell);
            header.addCell(invoiceCell);

            document.add(header);

            // =====================================
            // BILL TO AND INVOICE DETAILS
            // =====================================

            PdfPTable info = new PdfPTable(2);

            info.setWidthPercentage(100);
            info.setWidths(new float[]{55, 45});
            info.setSpacingAfter(22);

            PdfPCell clientCell = new PdfPCell();

            clientCell.setBorderColor(BORDER);
            clientCell.setPadding(15);
            clientCell.setMinimumHeight(115);

            Paragraph billTo = new Paragraph(
                    "BILL TO",
                    FontFactory.getFont(
                            FontFactory.HELVETICA_BOLD,
                            9,
                            BLUE
                    )
            );

            billTo.setSpacingAfter(9);

            clientCell.addElement(billTo);

            Paragraph clientName = new Paragraph(
                    safe(invoice.getClientName()),
                    FontFactory.getFont(
                            FontFactory.HELVETICA_BOLD,
                            13,
                            NAVY
                    )
            );

            clientName.setSpacingAfter(5);

            clientCell.addElement(clientName);

            clientCell.addElement(
                    new Paragraph("Customer / Client", smallFont)
            );

            clientCell.addElement(
                    new Paragraph(
                            "Address: Not available",
                            smallFont
                    )
            );

            clientCell.addElement(
                    new Paragraph(
                            "Email: Not available",
                            smallFont
                    )
            );

            clientCell.addElement(
                    new Paragraph(
                            "Phone: Not available",
                            smallFont
                    )
            );

            PdfPCell dateCell = new PdfPCell();

            dateCell.setBorderColor(BORDER);
            dateCell.setPadding(15);

            addInfoLine(
                    dateCell,
                    "Invoice Number",
                    invoice.getInvoiceNumber(),
                    boldFont,
                    smallFont
            );

            addInfoLine(
                    dateCell,
                    "Invoice Date",
                    formatDate(invoice.getInvoiceDate()),
                    boldFont,
                    smallFont
            );

            addInfoLine(
                    dateCell,
                    "Due Date",
                    formatDate(invoice.getDueDate()),
                    boldFont,
                    smallFont
            );

            addInfoLine(
                    dateCell,
                    "Payment Status",
                    paymentStatus,
                    boldFont,
                    smallFont
            );

            info.addCell(clientCell);
            info.addCell(dateCell);

            document.add(info);

            // =====================================
            // INVOICE SUMMARY
            // =====================================

            Paragraph itemsHeading = new Paragraph(
                    "INVOICE SUMMARY",
                    headingFont
            );

            itemsHeading.setSpacingAfter(10);

            document.add(itemsHeading);

            PdfPTable items = new PdfPTable(4);

            items.setWidthPercentage(100);
            items.setWidths(new float[]{48, 17, 17, 18});
            items.setHeaderRows(1);
            items.setSpacingAfter(18);

            addHeaderCell(items, "DESCRIPTION", whiteSmallFont);
            addHeaderCell(items, "QTY", whiteSmallFont);
            addHeaderCell(items, "RATE", whiteSmallFont);
            addHeaderCell(items, "AMOUNT", whiteSmallFont);

            BigDecimal amount =
                    invoice.getAmount() == null
                            ? BigDecimal.ZERO
                            : invoice.getAmount();

            addItemCell(
                    items,
                    "Invoice Total (Summary)",
                    normalFont,
                    Element.ALIGN_LEFT
            );

            addItemCell(
                    items,
                    "1",
                    normalFont,
                    Element.ALIGN_CENTER
            );

            addItemCell(
                    items,
                    formatMoney(amount),
                    normalFont,
                    Element.ALIGN_RIGHT
            );

            addItemCell(
                    items,
                    formatMoney(amount),
                    boldFont,
                    Element.ALIGN_RIGHT
            );

            document.add(items);

            // =====================================
            // TOTALS
            // =====================================

            PdfPTable totals = new PdfPTable(2);

            totals.setWidthPercentage(55);
            totals.setHorizontalAlignment(
                    Element.ALIGN_RIGHT
            );

            totals.setWidths(new float[]{55, 45});
            totals.setSpacingAfter(20);

            addTotalLine(
                    totals,
                    "Invoice Amount",
                    formatMoney(amount),
                    normalFont,
                    false
            );

            addTotalLine(
                    totals,
                    "Amount Paid",
                    formatMoney(paidAmount),
                    normalFont,
                    false
            );

            addTotalLine(
                    totals,
                    "Balance Due",
                    formatMoney(balance),
                    totalFont,
                    true
            );

            document.add(totals);

            // =====================================
            // PAYMENT HISTORY
            // =====================================

            Paragraph paymentHeading = new Paragraph(
                    "PAYMENT HISTORY",
                    headingFont
            );

            paymentHeading.setSpacingBefore(5);
            paymentHeading.setSpacingAfter(10);

            document.add(paymentHeading);

            PdfPTable paymentTable = new PdfPTable(4);

            paymentTable.setWidthPercentage(100);
            paymentTable.setWidths(
                    new float[]{25, 22, 25, 28}
            );

            addHeaderCell(
                    paymentTable,
                    "DATE",
                    whiteSmallFont
            );

            addHeaderCell(
                    paymentTable,
                    "AMOUNT",
                    whiteSmallFont
            );

            addHeaderCell(
                    paymentTable,
                    "METHOD",
                    whiteSmallFont
            );

            addHeaderCell(
                    paymentTable,
                    "REFERENCE",
                    whiteSmallFont
            );

            if (payments != null && !payments.isEmpty()) {

                for (Payment payment : payments) {

                    addItemCell(
                            paymentTable,
                            formatDate(payment.getPaymentDate()),
                            normalFont,
                            Element.ALIGN_LEFT
                    );

                    addItemCell(
                            paymentTable,
                            formatMoney(payment.getAmount()),
                            normalFont,
                            Element.ALIGN_RIGHT
                    );

                    addItemCell(
                            paymentTable,
                            safe(payment.getPaymentMethod()),
                            normalFont,
                            Element.ALIGN_LEFT
                    );

                    addItemCell(
                            paymentTable,
                            safe(payment.getTransactionReference()),
                            normalFont,
                            Element.ALIGN_LEFT
                    );
                }

            } else {

                PdfPCell empty = new PdfPCell(
                        new Phrase(
                                "No payment records found.",
                                smallFont
                        )
                );

                empty.setColspan(4);
                empty.setPadding(12);

                empty.setHorizontalAlignment(
                        Element.ALIGN_CENTER
                );

                empty.setBorderColor(BORDER);

                paymentTable.addCell(empty);
            }

            document.add(paymentTable);

            // =====================================
            // THANK YOU MESSAGE
            // =====================================

            Paragraph thankYou = new Paragraph(
                    "Thank You For Your Business!",
                    FontFactory.getFont(
                            FontFactory.HELVETICA_BOLD,
                            13,
                            BLUE
                    )
            );

            thankYou.setAlignment(Element.ALIGN_CENTER);
            thankYou.setSpacingBefore(28);

            document.add(thankYou);

            Paragraph companyFooter = new Paragraph(
                    "ULTRAKEY IT SOLUTIONS PVT LTD",
                    FontFactory.getFont(
                            FontFactory.HELVETICA_BOLD,
                            9,
                            NAVY
                    )
            );

            companyFooter.setAlignment(Element.ALIGN_CENTER);
            companyFooter.setSpacingBefore(6);

            document.add(companyFooter);

            // =====================================
            // COMPANY CONTACT FOOTER
            // =====================================

            PdfPTable contactTable = new PdfPTable(3);

            contactTable.setWidthPercentage(100);
            contactTable.setWidths(
                    new float[]{32, 36, 32}
            );

            contactTable.setSpacingBefore(16);

            Font contactFont =
                    FontFactory.getFont(
                            FontFactory.HELVETICA_BOLD,
                            7,
                            Color.WHITE
                    );

            addContactCell(
                    contactTable,
                    "www.ultrakeyit.com",
                    contactFont
            );

            addContactCell(
                    contactTable,
                    "support@ultrakeyit.com",
                    contactFont
            );

            addContactCell(
                    contactTable,
                    "Contact No: +91 63004 40316",
                    contactFont
            );

            document.add(contactTable);

            document.close();

            return output.toByteArray();

        } catch (Exception e) {

            throw new RuntimeException(
                    "Error generating invoice PDF",
                    e
            );
        }
    }

    // =====================================
    // HELPER METHODS
    // =====================================

    private void addInfoLine(
            PdfPCell cell,
            String label,
            String value,
            Font labelFont,
            Font valueFont) {

        Paragraph line = new Paragraph();

        line.add(new Phrase(label + ": ", labelFont));

        line.add(new Phrase(safe(value), valueFont));

        line.setSpacingAfter(7);

        cell.addElement(line);
    }

    private void addHeaderCell(
            PdfPTable table,
            String text,
            Font font) {

        PdfPCell cell = new PdfPCell(
                new Phrase(text, font)
        );

        cell.setBackgroundColor(NAVY);
        cell.setBorderColor(NAVY);
        cell.setPadding(10);

        cell.setHorizontalAlignment(
                Element.ALIGN_CENTER
        );

        table.addCell(cell);
    }

    private void addItemCell(
            PdfPTable table,
            String text,
            Font font,
            int alignment) {

        PdfPCell cell = new PdfPCell(
                new Phrase(safe(text), font)
        );

        cell.setPadding(10);
        cell.setBorderColor(BORDER);

        cell.setHorizontalAlignment(alignment);

        table.addCell(cell);
    }

    private void addTotalLine(
            PdfPTable table,
            String label,
            String value,
            Font font,
            boolean highlight) {

        PdfPCell labelCell = new PdfPCell(
                new Phrase(label, font)
        );

        PdfPCell valueCell = new PdfPCell(
                new Phrase(value, font)
        );

        labelCell.setPadding(10);
        valueCell.setPadding(10);

        valueCell.setHorizontalAlignment(
                Element.ALIGN_RIGHT
        );

        labelCell.setBorderColor(BORDER);
        valueCell.setBorderColor(BORDER);

        if (highlight) {

            labelCell.setBackgroundColor(LIGHT_BLUE);
            valueCell.setBackgroundColor(LIGHT_BLUE);

        } else {

            labelCell.setBackgroundColor(LIGHT_GREY);
            valueCell.setBackgroundColor(LIGHT_GREY);
        }

        table.addCell(labelCell);
        table.addCell(valueCell);
    }

    private void addContactCell(
            PdfPTable table,
            String text,
            Font font) {

        PdfPCell cell = new PdfPCell(
                new Phrase(text, font)
        );

        cell.setBackgroundColor(NAVY);
        cell.setBorderColor(NAVY);

        cell.setPadding(11);

        cell.setHorizontalAlignment(
                Element.ALIGN_CENTER
        );

        cell.setVerticalAlignment(
                Element.ALIGN_MIDDLE
        );

        table.addCell(cell);
    }

    private String formatMoney(BigDecimal amount) {

        return "INR " + moneyFormat.format(
                amount == null
                        ? BigDecimal.ZERO
                        : amount
        );
    }

    private String formatDate(LocalDate date) {

        return date == null
                ? "-"
                : date.format(dateFormatter);
    }

    private String safe(String value) {

        return value == null || value.isBlank()
                ? "-"
                : value.trim();
    }
}
