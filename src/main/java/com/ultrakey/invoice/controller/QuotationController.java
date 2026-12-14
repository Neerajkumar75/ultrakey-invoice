
package com.ultrakey.invoice.controller;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.ultrakey.invoice.entity.Quotation;
import com.ultrakey.invoice.entity.QuotationItem;
import com.ultrakey.invoice.entity.Invoice;

import com.ultrakey.invoice.repository.QuotationRepository;
import com.ultrakey.invoice.repository.InvoiceRepository;
import com.ultrakey.invoice.repository.ClientRepository;

@Controller
public class QuotationController {

    private final QuotationRepository quotationRepository;
    private final InvoiceRepository invoiceRepository;
    private final ClientRepository clientRepository;

    public QuotationController(
            QuotationRepository quotationRepository,
            InvoiceRepository invoiceRepository,
            ClientRepository clientRepository) {

        this.quotationRepository = quotationRepository;
        this.invoiceRepository = invoiceRepository;
        this.clientRepository = clientRepository;
    }

    // Display all quotations
    @GetMapping("/quotations")
    public String showQuotations(Model model) {

        List<Quotation> quotations = quotationRepository.findAll();

        BigDecimal totalAmount = quotations.stream()
                .map(Quotation::getAmount)
                .filter(amount -> amount != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long acceptedCount = quotations.stream()
                .filter(q -> "Accepted".equalsIgnoreCase(q.getStatus()))
                .count();

        model.addAttribute("quotations", quotations);
        model.addAttribute("totalAmount", totalAmount);
        model.addAttribute("totalQuotations", quotations.size());
        model.addAttribute("acceptedCount", acceptedCount);

        return "quotations";
    }

    // Open Add Quotation page
    @GetMapping("/quotations/new")
    public String addQuotationForm(Model model) {

        Quotation quotation = new Quotation();
        quotation.getItems().add(new QuotationItem());

        model.addAttribute("quotation", quotation);
        model.addAttribute("clients", clientRepository.findAll());

        return "add-quotation";
    }

    // Save quotation
    @PostMapping("/quotations/save")
    public String saveQuotation(Quotation quotation) {

        calculateQuotationTotal(quotation);

        quotationRepository.save(quotation);

        return "redirect:/quotations";
    }

    // Calculate quotation and item totals
    private void calculateQuotationTotal(Quotation quotation) {

        List<QuotationItem> validItems = new ArrayList<>();
        BigDecimal quotationTotal = BigDecimal.ZERO;

        if (quotation.getItems() != null) {

            for (QuotationItem item : quotation.getItems()) {

                if (item.getDescription() == null
                        || item.getDescription().isBlank()
                        || item.getQuantity() == null
                        || item.getUnitPrice() == null) {
                    continue;
                }

                if (item.getQuantity() <= 0
                        || item.getUnitPrice().compareTo(BigDecimal.ZERO) < 0) {

                    throw new IllegalArgumentException(
                            "Invalid item quantity or price");
                }

                BigDecimal gst = item.getGstPercentage() == null
                        ? BigDecimal.ZERO : item.getGstPercentage();

                if (gst.compareTo(BigDecimal.ZERO) < 0
                        || gst.compareTo(new BigDecimal("100")) > 0) {

                    throw new IllegalArgumentException(
                            "GST must be between 0 and 100");
                }

                BigDecimal baseAmount = item.getUnitPrice()
                        .multiply(BigDecimal.valueOf(item.getQuantity()));

                BigDecimal gstAmount = baseAmount.multiply(gst)
                        .divide(new BigDecimal("100"), 2,
                                RoundingMode.HALF_UP);

                BigDecimal itemTotal = baseAmount.add(gstAmount);

                item.setTotal(itemTotal);
                item.setQuotation(quotation);

                quotationTotal = quotationTotal.add(itemTotal);

                validItems.add(item);
            }
        }

        quotation.getItems().clear();
        quotation.getItems().addAll(validItems);

        quotation.setAmount(quotationTotal);
    }

    // View quotation details
    @GetMapping("/quotations/view/{id}")
    public String viewQuotation(@PathVariable Long id, Model model) {

        Quotation quotation = quotationRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Quotation not found"));

        model.addAttribute("quotation", quotation);

        return "quotation-details";
    }

    // Open Edit Quotation page
    @GetMapping("/quotations/edit/{id}")
    public String editQuotation(@PathVariable Long id, Model model) {

        Quotation quotation = quotationRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Quotation not found"));

        if (quotation.getItems().isEmpty()) {
            quotation.getItems().add(new QuotationItem());
        }

        model.addAttribute("quotation", quotation);
        model.addAttribute("clients", clientRepository.findAll());

        return "edit-quotation";
    }

    // Update existing quotation
    @PostMapping("/quotations/update/{id}")
    public String updateQuotation(
            @PathVariable Long id,
            Quotation updatedQuotation) {

        Quotation existingQuotation = quotationRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Quotation not found"));

        existingQuotation.setQuotationNumber(
                updatedQuotation.getQuotationNumber());

        existingQuotation.setClientName(
                updatedQuotation.getClientName());

        existingQuotation.setQuotationDate(
                updatedQuotation.getQuotationDate());

        existingQuotation.setValidUntil(
                updatedQuotation.getValidUntil());

        existingQuotation.setStatus(
                updatedQuotation.getStatus());

        existingQuotation.getItems().clear();

        if (updatedQuotation.getItems() != null) {

            for (QuotationItem item : updatedQuotation.getItems()) {

                item.setQuotation(existingQuotation);
                existingQuotation.getItems().add(item);
            }
        }

        calculateQuotationTotal(existingQuotation);

        quotationRepository.save(existingQuotation);

        return "redirect:/quotations";
    }

    // Delete quotation
    @PostMapping("/quotations/delete/{id}")
    public String deleteQuotation(@PathVariable Long id) {

        Quotation quotation = quotationRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Quotation not found"));

        quotationRepository.delete(quotation);

        return "redirect:/quotations?deleted=true";
    }

    // Convert accepted quotation into invoice
    @PostMapping("/quotations/convert/{id}")
    public String convertQuotationToInvoice(@PathVariable Long id) {

        Quotation quotation = quotationRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Quotation not found"));

        // Only accepted quotations can be converted
        if (!"Accepted".equalsIgnoreCase(quotation.getStatus())) {

            throw new IllegalArgumentException(
                    "Only accepted quotations can be converted");
        }

        // Prevent duplicate invoice creation
        if (quotation.isConvertedToInvoice()) {

            return "redirect:/quotations?error=alreadyConverted";
        }

        Invoice invoice = new Invoice();

        invoice.setInvoiceNumber(
                "INV-" + LocalDate.now().getYear() + "-"
                + String.format("%03d", invoiceRepository.count() + 1));

        invoice.setClientName(quotation.getClientName());
        invoice.setInvoiceDate(LocalDate.now());
        invoice.setDueDate(LocalDate.now().plusDays(30));
        invoice.setAmount(quotation.getAmount());
        invoice.setStatus("Unpaid");

        invoiceRepository.save(invoice);

        // Mark quotation as converted
        quotation.setConvertedToInvoice(true);

        quotationRepository.save(quotation);

        return "redirect:/invoices";
    }
}
