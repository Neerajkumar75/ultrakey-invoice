
package com.ultrakey.invoice.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.ultrakey.invoice.entity.Payment;
import com.ultrakey.invoice.entity.Invoice;
import com.ultrakey.invoice.repository.PaymentRepository;
import com.ultrakey.invoice.service.InvoiceBalanceService;
import com.ultrakey.invoice.repository.InvoiceRepository;

@Controller
public class PaymentController {

    private final PaymentRepository paymentRepository;
    private final InvoiceRepository invoiceRepository;
    private final InvoiceBalanceService invoiceBalanceService;

    public PaymentController(
            PaymentRepository paymentRepository,
            InvoiceRepository invoiceRepository,
            InvoiceBalanceService invoiceBalanceService) {

        this.paymentRepository = paymentRepository;
        this.invoiceRepository = invoiceRepository;
        this.invoiceBalanceService = invoiceBalanceService;
    }

    // Display all payments
    @GetMapping("/payments")
    public String showPayments(
            Model model,
            @RequestParam(required = false) String error) {

        var payments = paymentRepository.findAll();

        long paidCount = payments.stream()
                .filter(p -> "Paid".equalsIgnoreCase(p.getStatus()))
                .count();

        long pendingCount = payments.stream()
                .filter(p -> "Pending".equalsIgnoreCase(p.getStatus()))
                .count();

        long failedCount = payments.stream()
                .filter(p -> "Failed".equalsIgnoreCase(p.getStatus()))
                .count();

        BigDecimal totalCollected = payments.stream()
                .filter(p -> "Paid".equalsIgnoreCase(p.getStatus()))
                .map(Payment::getAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        model.addAttribute("payments", payments);
        model.addAttribute("error", error);
        model.addAttribute("paidCount", paidCount);
        model.addAttribute("pendingCount", pendingCount);
        model.addAttribute("failedCount", failedCount);
        model.addAttribute("totalCollected", totalCollected);

        return "payments";
    }

    // Open new payment form
    @GetMapping("/payments/new")
    public String addPaymentForm(Model model) {

        model.addAttribute("payment", new Payment());

        var invoices = invoiceRepository.findAll();
        model.addAttribute("invoices", invoices);

        java.util.Map<String, BigDecimal> invoiceBalances =
                new java.util.HashMap<>();

        for (Invoice invoice : invoices) {
            invoiceBalances.put(
                    invoice.getInvoiceNumber(),
                    invoiceBalanceService.calculateBalance(invoice)
            );
        }

        model.addAttribute("invoiceBalances", invoiceBalances);

        return "add-payment";
    }

    // Find invoice by invoice number
    private Invoice findInvoice(String invoiceNumber) {

        if (invoiceNumber == null || invoiceNumber.isBlank()) {
            return null;
        }

        return invoiceRepository.findAll().stream()
                .filter(invoice -> Objects.equals(
                        invoice.getInvoiceNumber(), invoiceNumber))
                .findFirst()
                .orElse(null);
    }

    // Validate payment
    private String validatePayment(
            Payment payment,
            Long excludedPaymentId) {

        if (payment.getInvoiceNumber() == null
                || payment.getInvoiceNumber().isBlank()) {
            return "missingInvoice";
        }

        Invoice invoice = findInvoice(payment.getInvoiceNumber());

        if (invoice == null) {
            return "invalidInvoice";
        }

        if (payment.getAmount() == null
                || payment.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            return "invalidAmount";
        }

        if (payment.getPaymentDate() == null
                || payment.getPaymentDate().isAfter(LocalDate.now())) {
            return "invalidDate";
        }

        // Only successful Paid payments reduce invoice balance
        if (!"Paid".equalsIgnoreCase(payment.getStatus())) {
            return null;
        }

        BigDecimal alreadyPaid = paymentRepository.findAll().stream()
                .filter(existing ->
                        Objects.equals(
                                existing.getInvoiceNumber(),
                                payment.getInvoiceNumber()))
                .filter(existing ->
                        "Paid".equalsIgnoreCase(existing.getStatus()))
                .filter(existing ->
                        excludedPaymentId == null
                        || !Objects.equals(
                                existing.getId(), excludedPaymentId))
                .map(Payment::getAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal invoiceAmount = invoice.getAmount() == null
                ? BigDecimal.ZERO : invoice.getAmount();

        BigDecimal remainingBalance =
                invoiceAmount.subtract(alreadyPaid);

        if (payment.getAmount().compareTo(remainingBalance) > 0) {
            return "exceedsBalance";
        }

        return null;
    }

    // Save new payment
    @PostMapping("/payments/save")
    public String savePayment(
            Payment payment,
            RedirectAttributes redirectAttributes) {

        String error = validatePayment(payment, null);

        if (error != null) {
            return "redirect:/payments?error=" + error;
        }

        paymentRepository.save(payment);

        invoiceBalanceService.updateInvoiceStatus(
                payment.getInvoiceNumber());

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Payment Recorded Successfully!"
        );

        return "redirect:/payments";
    }

    // Open edit payment form
    @GetMapping("/payments/edit/{id}")
    public String editPaymentForm(
            @PathVariable Long id,
            Model model) {

        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Payment not found"));

        var invoices = invoiceRepository.findAll();

        java.util.Map<String, BigDecimal> invoiceBalances =
                new java.util.HashMap<>();

        for (Invoice invoice : invoices) {

            BigDecimal balance =
                    invoiceBalanceService.calculateBalance(invoice);

            // Add back the current payment when editing a Paid payment
            if ("Paid".equalsIgnoreCase(payment.getStatus())
                    && Objects.equals(
                            payment.getInvoiceNumber(),
                            invoice.getInvoiceNumber())) {

                balance = balance.add(
                        payment.getAmount() == null
                                ? BigDecimal.ZERO : payment.getAmount()
                );
            }

            invoiceBalances.put(invoice.getInvoiceNumber(), balance);
        }

        model.addAttribute("payment", payment);
        model.addAttribute("invoices", invoices);
        model.addAttribute("invoiceBalances", invoiceBalances);

        return "edit-payment";
    }

    // Update existing payment
    @PostMapping("/payments/update/{id}")
    public String updatePayment(
            @PathVariable Long id,
            Payment updatedPayment,
            RedirectAttributes redirectAttributes) {

        Payment existingPayment = paymentRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Payment not found"));

        String oldInvoiceNumber = existingPayment.getInvoiceNumber();

        String error = validatePayment(updatedPayment, id);

        if (error != null) {
            return "redirect:/payments?error=" + error;
        }

        existingPayment.setInvoiceNumber(
                updatedPayment.getInvoiceNumber());

        existingPayment.setClientName(
                updatedPayment.getClientName());

        existingPayment.setAmount(
                updatedPayment.getAmount());

        existingPayment.setPaymentDate(
                updatedPayment.getPaymentDate());

        existingPayment.setPaymentMethod(
                updatedPayment.getPaymentMethod());

        existingPayment.setTransactionReference(
                updatedPayment.getTransactionReference());

        existingPayment.setStatus(
                updatedPayment.getStatus());

        paymentRepository.save(existingPayment);

        invoiceBalanceService.updateInvoiceStatus(oldInvoiceNumber);

        invoiceBalanceService.updateInvoiceStatus(
                updatedPayment.getInvoiceNumber());

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Payment Updated Successfully!"
        );

        return "redirect:/payments";
    }

    // Delete payment
    @PostMapping("/payments/delete/{id}")
    public String deletePayment(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {

        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Payment not found"));

        String invoiceNumber = payment.getInvoiceNumber();

        paymentRepository.delete(payment);

        invoiceBalanceService.updateInvoiceStatus(invoiceNumber);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Payment Deleted Successfully!"
        );

        return "redirect:/payments";
    }
}
