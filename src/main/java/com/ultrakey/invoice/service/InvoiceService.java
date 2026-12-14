
package com.ultrakey.invoice.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ultrakey.invoice.entity.Invoice;
import com.ultrakey.invoice.entity.InvoiceItem;

@Service
public class InvoiceService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal TWO = new BigDecimal("2");
    private static final int SCALE = 2;

    @Transactional
    public void calculateInvoice(Invoice invoice) {

        if (invoice == null) {
            throw new IllegalArgumentException("Invoice cannot be empty.");
        }

        if (invoice.getItems() == null || invoice.getItems().isEmpty()) {
            throw new IllegalArgumentException(
                    "Please add at least one invoice item.");
        }

        BigDecimal subtotal = ZERO;
        BigDecimal totalGst = ZERO;
        BigDecimal cgst = ZERO;
        BigDecimal sgst = ZERO;
        BigDecimal igst = ZERO;

        // Calculate each invoice item
        for (InvoiceItem item : invoice.getItems()) {

            if (item == null) {
                throw new IllegalArgumentException(
                        "Invalid invoice item.");
            }

            // IMPORTANT: Link item to parent invoice
            item.setInvoice(invoice);

            if (item.getDescription() == null
                    || item.getDescription().isBlank()) {
                throw new IllegalArgumentException(
                        "Item description is required.");
            }

            if (item.getQuantity() == null
                    || item.getQuantity() <= 0) {
                throw new IllegalArgumentException(
                        "Quantity must be greater than zero.");
            }

            if (item.getUnitPrice() == null
                    || item.getUnitPrice().compareTo(ZERO) < 0) {
                throw new IllegalArgumentException(
                        "Unit price cannot be negative.");
            }

            BigDecimal gstRate = item.getGstRate() == null
                    ? ZERO
                    : item.getGstRate();

            if (gstRate.compareTo(ZERO) < 0
                    || gstRate.compareTo(HUNDRED) > 0) {
                throw new IllegalArgumentException(
                        "GST rate must be between 0 and 100.");
            }

            // Taxable amount
            BigDecimal itemSubtotal = item.getUnitPrice()
                    .multiply(BigDecimal.valueOf(item.getQuantity()))
                    .setScale(SCALE, RoundingMode.HALF_UP);

            // GST amount
            BigDecimal itemGst = itemSubtotal
                    .multiply(gstRate)
                    .divide(HUNDRED, SCALE, RoundingMode.HALF_UP);

            // Item grand total
            BigDecimal itemTotal = itemSubtotal.add(itemGst);

            // Save calculated values in item
            item.setTaxableAmount(itemSubtotal);
            item.setGstAmount(itemGst);
            item.setTotalAmount(itemTotal);

            // Add to invoice totals
            subtotal = subtotal.add(itemSubtotal);
            totalGst = totalGst.add(itemGst);

            // GST type calculation
            if ("INTER_STATE".equalsIgnoreCase(invoice.getTaxType())) {

                igst = igst.add(itemGst);

            } else if ("INTRA_STATE".equalsIgnoreCase(invoice.getTaxType())) {

                BigDecimal halfGst = itemGst.divide(
                        TWO, SCALE, RoundingMode.HALF_UP);

                cgst = cgst.add(halfGst);
                sgst = sgst.add(itemGst.subtract(halfGst));

            } else {
                throw new IllegalArgumentException(
                        "Please select a valid GST type.");
            }
        }

        // Calculate grand total
        BigDecimal grandTotal = subtotal.add(totalGst);

        // Store invoice totals
        invoice.setSubtotal(subtotal);
        invoice.setGstAmount(totalGst);
        invoice.setCgstAmount(cgst);
        invoice.setSgstAmount(sgst);
        invoice.setIgstAmount(igst);
        invoice.setAmount(grandTotal);

        // Validate amount paid
        if (invoice.getAmountPaid() == null) {
            invoice.setAmountPaid(ZERO);
        }

        BigDecimal amountPaid = invoice.getAmountPaid();

        if (amountPaid.compareTo(ZERO) < 0) {
            throw new IllegalArgumentException(
                    "Amount paid cannot be negative.");
        }

        if (amountPaid.compareTo(grandTotal) > 0) {
            throw new IllegalArgumentException(
                    "Amount paid cannot exceed invoice total.");
        }

        // Automatically determine payment status
        if (amountPaid.compareTo(grandTotal) == 0) {

            invoice.setStatus("Paid");

        } else if (amountPaid.compareTo(ZERO) > 0) {

            invoice.setStatus("Partially Paid");

        } else {

            invoice.setStatus("Unpaid");
        }
    }
}
