
package com.ultrakey.invoice.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.ultrakey.invoice.repository.ClientRepository;
import com.ultrakey.invoice.repository.InvoiceRepository;
import com.ultrakey.invoice.repository.QuotationRepository;
import com.ultrakey.invoice.repository.PaymentRepository;

import com.ultrakey.invoice.entity.Invoice;
import com.ultrakey.invoice.entity.Payment;

@Controller
public class DashboardController {

    private final ClientRepository clientRepository;
    private final InvoiceRepository invoiceRepository;
    private final QuotationRepository quotationRepository;
    private final PaymentRepository paymentRepository;

    public DashboardController(
            ClientRepository clientRepository,
            InvoiceRepository invoiceRepository,
            QuotationRepository quotationRepository,
            PaymentRepository paymentRepository) {

        this.clientRepository = clientRepository;
        this.invoiceRepository = invoiceRepository;
        this.quotationRepository = quotationRepository;
        this.paymentRepository = paymentRepository;
    }

    @GetMapping("/")
    public String dashboard(Model model) {

        LocalDate today = LocalDate.now();

        // 1. TOTAL COUNTS

        long totalClients = clientRepository.count();
        long totalInvoices = invoiceRepository.count();
        long totalQuotations = quotationRepository.count();
        long totalPayments = paymentRepository.count();

        // 2. FETCH DATABASE RECORDS

        List<Invoice> invoices = invoiceRepository.findAll();
        List<Payment> payments = paymentRepository.findAll();

        // 3. TOTAL INVOICE AMOUNT

        BigDecimal totalInvoiceAmount = invoices.stream()
                .map(invoice -> invoice.getAmount() == null
                        ? BigDecimal.ZERO : invoice.getAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 4. TOTAL RECEIVED AMOUNT
        // Only payments with Paid status are counted.

        BigDecimal totalPaymentAmount = payments.stream()
                .filter(payment -> isPaid(payment.getStatus()))
                .map(payment -> payment.getAmount() == null
                        ? BigDecimal.ZERO : payment.getAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 5. OUTSTANDING AMOUNT

        BigDecimal outstandingAmount =
                totalInvoiceAmount.subtract(totalPaymentAmount);

        if (outstandingAmount.compareTo(BigDecimal.ZERO) < 0) {
            outstandingAmount = BigDecimal.ZERO;
        }

        // 6. MONTHLY REVENUE

        YearMonth currentMonth = YearMonth.now();

        BigDecimal monthlyRevenue = payments.stream()
                .filter(payment -> isPaid(payment.getStatus()))
                .filter(payment -> payment.getPaymentDate() != null)
                .filter(payment -> YearMonth.from(payment.getPaymentDate())
                        .equals(currentMonth))
                .map(payment -> payment.getAmount() == null
                        ? BigDecimal.ZERO : payment.getAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 7. OVERDUE INVOICES

        long overdueCount = invoices.stream()
                .filter(invoice -> invoice.getDueDate() != null)
                .filter(invoice -> invoice.getDueDate().isBefore(today))
                .filter(invoice -> !isPaid(invoice.getStatus()))
                .count();

        // 8. RECENT PAYMENTS

        List<Payment> recentPayments = new ArrayList<>(payments);

        recentPayments.sort(
                Comparator.comparing(
                        Payment::getPaymentDate,
                        Comparator.nullsLast(Comparator.reverseOrder())
                )
        );

        if (recentPayments.size() > 5) {
            recentPayments = new ArrayList<>(
                    recentPayments.subList(0, 5)
            );
        }

        // 9. REVENUE CHART - CURRENT YEAR

        List<String> monthLabels = new ArrayList<>();
        List<BigDecimal> revenueData = new ArrayList<>();

        DateTimeFormatter formatter =
                DateTimeFormatter.ofPattern("MMM");

        for (int month = 1; month <= 12; month++) {

            YearMonth yearMonth = YearMonth.of(today.getYear(), month);

            monthLabels.add(yearMonth.format(formatter));

            BigDecimal monthlyAmount = payments.stream()
                    .filter(payment -> isPaid(payment.getStatus()))
                    .filter(payment -> payment.getPaymentDate() != null)
                    .filter(payment -> YearMonth.from(payment.getPaymentDate())
                            .equals(yearMonth))
                    .map(payment -> payment.getAmount() == null
                            ? BigDecimal.ZERO : payment.getAmount())
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            revenueData.add(monthlyAmount);
        }

        // 10. SEND ALL DATA TO DASHBOARD HTML

        model.addAttribute("totalClients", totalClients);
        model.addAttribute("totalInvoices", totalInvoices);
        model.addAttribute("totalQuotations", totalQuotations);
        model.addAttribute("totalPayments", totalPayments);

        model.addAttribute("totalInvoiceAmount", totalInvoiceAmount);
        model.addAttribute("totalPaymentAmount", totalPaymentAmount);
        model.addAttribute("outstandingAmount", outstandingAmount);
        model.addAttribute("monthlyRevenue", monthlyRevenue);

        model.addAttribute("overdueCount", overdueCount);

        model.addAttribute("recentPayments", recentPayments);

        model.addAttribute("monthLabels", monthLabels);
        model.addAttribute("revenueData", revenueData);

        return "dashboard";
    }

    private boolean isPaid(String status) {
        return status != null && status.equalsIgnoreCase("Paid");
    }
}
