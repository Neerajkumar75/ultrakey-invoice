
package com.ultrakey.invoice.controller;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import com.ultrakey.invoice.entity.Invoice;
import com.ultrakey.invoice.entity.Payment;
import com.ultrakey.invoice.repository.InvoiceRepository;
import com.ultrakey.invoice.repository.PaymentRepository;
import com.ultrakey.invoice.service.InvoiceBalanceService;
import com.ultrakey.invoice.service.InvoicePdfService;

@RestController
public class InvoicePdfController {

    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final InvoicePdfService invoicePdfService;
    private final InvoiceBalanceService invoiceBalanceService;

    public InvoicePdfController(
            InvoiceRepository invoiceRepository,
            PaymentRepository paymentRepository,
            InvoicePdfService invoicePdfService,
            InvoiceBalanceService invoiceBalanceService) {

        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
        this.invoicePdfService = invoicePdfService;
        this.invoiceBalanceService = invoiceBalanceService;
    }

    @GetMapping("/invoices/{id}/pdf")
    public ResponseEntity<byte[]> downloadInvoicePdf(
            @PathVariable Long id) {

        Invoice invoice = invoiceRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Invoice not found"));

        List<Payment> payments = paymentRepository.findAll()
                .stream()
                .filter(payment -> Objects.equals(
                        payment.getInvoiceNumber(),
                        invoice.getInvoiceNumber()))
                .toList();

        BigDecimal paidAmount =
                invoiceBalanceService.calculatePaidAmount(invoice);

        BigDecimal balance =
                invoiceBalanceService.calculateBalance(invoice);

        String paymentStatus =
                invoiceBalanceService.calculatePaymentStatus(invoice);

        byte[] pdf = invoicePdfService.generateInvoicePdf(
                invoice,
                payments,
                paidAmount,
                balance,
                paymentStatus
        );

        String invoiceNumber = invoice.getInvoiceNumber() == null
                ? String.valueOf(id)
                : invoice.getInvoiceNumber().replaceAll("[^a-zA-Z0-9_-]", "_");

        String fileName = "Ultrakey-Invoice-" + invoiceNumber + ".pdf";

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + fileName + "\""
                )
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}
