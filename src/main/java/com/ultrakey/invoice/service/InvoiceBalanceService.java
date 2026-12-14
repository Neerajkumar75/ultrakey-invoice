
package com.ultrakey.invoice.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;

import com.ultrakey.invoice.entity.Invoice;
import com.ultrakey.invoice.entity.Payment;
import com.ultrakey.invoice.repository.InvoiceRepository;
import com.ultrakey.invoice.repository.PaymentRepository;
import java.time.LocalDate;

@Service
public class InvoiceBalanceService {

    private final PaymentRepository paymentRepository;
    private final InvoiceRepository invoiceRepository;

    public InvoiceBalanceService(
            PaymentRepository paymentRepository,
            InvoiceRepository invoiceRepository) {

        this.paymentRepository = paymentRepository;
        this.invoiceRepository = invoiceRepository;
    }

    public BigDecimal calculatePaidAmount(Invoice invoice) {

        List<Payment> payments = paymentRepository.findAll();

        return payments.stream()
                .filter(payment -> Objects.equals(
                        invoice.getInvoiceNumber(),
                        payment.getInvoiceNumber()))
                .filter(payment -> "Paid".equalsIgnoreCase(
                        payment.getStatus()))
                .map(Payment::getAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal calculateBalance(Invoice invoice) {

        BigDecimal invoiceAmount = invoice.getAmount() == null
                ? BigDecimal.ZERO : invoice.getAmount();

        BigDecimal paidAmount = calculatePaidAmount(invoice);

        return invoiceAmount.subtract(paidAmount)
                .max(BigDecimal.ZERO);
    }


public String calculatePaymentStatus(Invoice invoice) {

    BigDecimal invoiceAmount = invoice.getAmount() == null
            ? BigDecimal.ZERO : invoice.getAmount();

    BigDecimal paidAmount = calculatePaidAmount(invoice);

    BigDecimal balance = invoiceAmount.subtract(paidAmount);

    if (invoiceAmount.compareTo(BigDecimal.ZERO) <= 0) {
        return "Unpaid";
    }

    if (balance.compareTo(BigDecimal.ZERO) <= 0) {
        return "Paid";
    }

    if (invoice.getDueDate() != null
            && invoice.getDueDate().isBefore(LocalDate.now())) {
        return "Overdue";
    }

    if (paidAmount.compareTo(BigDecimal.ZERO) > 0) {
        return "Partially Paid";
    }

    return "Unpaid";
}


    // Automatically update and save invoice payment status
    public void updateInvoiceStatus(String invoiceNumber) {

        invoiceRepository.findAll().stream()
                .filter(invoice -> Objects.equals(
                        invoice.getInvoiceNumber(), invoiceNumber))
                .findFirst()
                .ifPresent(invoice -> {
                    String status = calculatePaymentStatus(invoice);
                    invoice.setStatus(status);
                    invoiceRepository.save(invoice);
                });
    }
}
