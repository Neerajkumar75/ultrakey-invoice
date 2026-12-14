
package com.ultrakey.invoice.controller;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.ultrakey.invoice.entity.Invoice;
import com.ultrakey.invoice.entity.InvoiceItem;
import com.ultrakey.invoice.repository.ClientRepository;
import com.ultrakey.invoice.repository.InvoiceRepository;
import com.ultrakey.invoice.repository.PaymentRepository;
import com.ultrakey.invoice.service.InvoiceBalanceService;
import com.ultrakey.invoice.service.InvoiceService;
import org.springframework.web.bind.annotation.ModelAttribute;

@Controller
public class InvoiceController {

    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final ClientRepository clientRepository;
    private final InvoiceBalanceService invoiceBalanceService;
    private final InvoiceService invoiceService;
    

    public InvoiceController(
            InvoiceRepository invoiceRepository,
            PaymentRepository paymentRepository,
            ClientRepository clientRepository,
            InvoiceBalanceService invoiceBalanceService,
            InvoiceService invoiceService) {

        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
        this.clientRepository = clientRepository;
        this.invoiceBalanceService = invoiceBalanceService;
        this.invoiceService = invoiceService;
    }

    // Display all invoices
    @GetMapping("/invoices")
    public String showInvoices(
            Model model,
            @RequestParam(required = false) String deleted,
            @RequestParam(required = false) String error,
            @RequestParam(required = false) String invoice,
            @RequestParam(required = false) Long paymentCount) {

        var invoices = invoiceRepository.findAll();

        Map<Long, BigDecimal> paidAmounts = new HashMap<>();
        Map<Long, BigDecimal> balances = new HashMap<>();
        Map<Long, String> paymentStatuses = new HashMap<>();

        for (Invoice invoiceItem : invoices) {

            paidAmounts.put(
                    invoiceItem.getId(),
                    invoiceBalanceService.calculatePaidAmount(invoiceItem));

            balances.put(
                    invoiceItem.getId(),
                    invoiceBalanceService.calculateBalance(invoiceItem));

            paymentStatuses.put(
                    invoiceItem.getId(),
                    invoiceBalanceService.calculatePaymentStatus(invoiceItem));
        }

        model.addAttribute("invoices", invoices);
        model.addAttribute("paidAmounts", paidAmounts);
        model.addAttribute("balances", balances);
        model.addAttribute("paymentStatuses", paymentStatuses);

        model.addAttribute("deleted", deleted);
        model.addAttribute("error", error);
        model.addAttribute("linkedInvoice", invoice);
        model.addAttribute("paymentCount", paymentCount);

        return "invoices";
    }

    // Open new invoice form
    @GetMapping("/invoices/new")
    public String addInvoiceForm(Model model) {

        Invoice invoice = new Invoice();

        // Add one empty item row initially
        invoice.addItem(new InvoiceItem());

        // Load clients from MySQL
        model.addAttribute("clients", clientRepository.findAll());

        model.addAttribute("invoice", invoice);

        return "add-invoice";
    }

    // Save new invoice
    @PostMapping("/invoices/save")
    public String saveInvoice(
            Invoice invoice,
            Model model,
            RedirectAttributes redirectAttributes) {

        try {

            // Validate and calculate invoice amounts and GST
            invoiceService.calculateInvoice(invoice);

            // Save invoice and its items
            invoiceRepository.save(invoice);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Invoice Saved Successfully!");

            return "redirect:/invoices";

        } catch (IllegalArgumentException e) {

            // Reload client dropdown if calculation fails
            model.addAttribute("clients", clientRepository.findAll());

            model.addAttribute("errorMessage", e.getMessage());

            return "add-invoice";
        }
    }

    // Open existing invoice for editing
    @GetMapping("/invoices/edit/{id}")
    public String editInvoiceForm(
            @PathVariable Long id,
            Model model) {

        Invoice invoice = invoiceRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Invoice not found"));

        model.addAttribute("invoice", invoice);
        model.addAttribute("clients", clientRepository.findAll());

        return "edit-invoice";
    }

    // Update invoice
 // Update existing invoice
    @PostMapping("/invoices/update/{id}")
    public String updateInvoice(
            @PathVariable Long id,
            @org.springframework.web.bind.annotation.ModelAttribute("invoice")
            Invoice updatedInvoice,
            RedirectAttributes redirectAttributes) {

        Invoice existingInvoice = invoiceRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Invoice not found"));

        // Update basic invoice information
        existingInvoice.setInvoiceNumber(
                updatedInvoice.getInvoiceNumber());

        existingInvoice.setClientName(
                updatedInvoice.getClientName());

        existingInvoice.setInvoiceDate(
                updatedInvoice.getInvoiceDate());

        existingInvoice.setDueDate(
                updatedInvoice.getDueDate());

        // Preserve existing financial information and payment records
        // The current edit form does not contain item/GST fields.

        invoiceRepository.saveAndFlush(existingInvoice);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Invoice Updated Successfully!");

        return "redirect:/invoices";
    }

    // Delete invoice only when no payment records are linked
    @PostMapping("/invoices/delete/{id}")
    public String deleteInvoice(@PathVariable Long id) {

        Invoice invoice = invoiceRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Invoice not found"));

        long linkedPaymentCount = paymentRepository.findAll().stream()
                .filter(payment ->
                        Objects.equals(
                                payment.getInvoiceNumber(),
                                invoice.getInvoiceNumber()))
                .count();

        if (linkedPaymentCount > 0) {

            return "redirect:/invoices?error=hasPayments&invoice="
                    + invoice.getInvoiceNumber()
                    + "&paymentCount=" + linkedPaymentCount;
        }

        invoiceRepository.delete(invoice);

        return "redirect:/invoices?deleted=true";
    }

    // View invoice details and payment history
    @GetMapping("/invoices/view/{id}")
    public String viewInvoiceDetails(
            @PathVariable Long id,
            Model model) {

        Invoice invoice = invoiceRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Invoice not found"));

        var payments = paymentRepository.findAll().stream()
                .filter(payment -> Objects.equals(
                        payment.getInvoiceNumber(),
                        invoice.getInvoiceNumber()))
                .toList();

        BigDecimal invoiceAmount = invoice.getAmount() == null
                ? BigDecimal.ZERO
                : invoice.getAmount();

        BigDecimal paidAmount =
                invoiceBalanceService.calculatePaidAmount(invoice);

        BigDecimal balance =
                invoiceBalanceService.calculateBalance(invoice);

        String paymentStatus =
                invoiceBalanceService.calculatePaymentStatus(invoice);

        // Calculate payment progress percentage
        int paymentProgress = 0;

        if (invoiceAmount.compareTo(BigDecimal.ZERO) > 0) {

            paymentProgress = paidAmount
                    .multiply(new BigDecimal("100"))
                    .divide(
                            invoiceAmount,
                            0,
                            RoundingMode.HALF_UP)
                    .intValue();

            paymentProgress = Math.min(paymentProgress, 100);
        }

        model.addAttribute("invoice", invoice);
        model.addAttribute("payments", payments);
        model.addAttribute("paidAmount", paidAmount);
        model.addAttribute("balance", balance);
        model.addAttribute("paymentStatus", paymentStatus);
        model.addAttribute("paymentProgress", paymentProgress);

        return "invoice-details";
    }
}
