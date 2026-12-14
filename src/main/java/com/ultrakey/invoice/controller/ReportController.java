
package com.ultrakey.invoice.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.ultrakey.invoice.entity.Invoice;
import com.ultrakey.invoice.entity.Payment;
import com.ultrakey.invoice.entity.Quotation;
import com.ultrakey.invoice.service.ReportService;

@Controller
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/reports")
    public String reports(
            @RequestParam(defaultValue = "overview") String reportType,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fromDate,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate toDate,
            Model model) {

        List<Invoice> invoices =
                reportService.getInvoices(fromDate, toDate);

        List<Payment> payments =
                reportService.getPayments(fromDate, toDate);

        List<Quotation> quotations =
                reportService.getQuotations(fromDate, toDate);

        model.addAttribute("reportType", reportType);
        model.addAttribute("fromDate", fromDate);
        model.addAttribute("toDate", toDate);

        model.addAttribute("invoices", invoices);
        model.addAttribute("payments", payments);
        model.addAttribute("clients", reportService.getClients());
        model.addAttribute("quotations", quotations);

        model.addAttribute("totalRevenue",
                reportService.getTotalInvoiceValue(invoices));

        model.addAttribute("totalPaid",
                reportService.getTotalPaid(invoices));

        model.addAttribute("outstanding",
                reportService.getOutstanding(invoices));

        model.addAttribute("totalInvoices", invoices.size());

        model.addAttribute("totalPayments",
                reportService.getTotalPaymentValue(payments));

        model.addAttribute("totalClients",
                reportService.getClients().size());

        model.addAttribute("totalQuotations", quotations.size());

        model.addAttribute("totalQuotationValue",
                reportService.getTotalQuotationValue(quotations));

        model.addAttribute("totalGST",
                reportService.getTotalGST(invoices));

        return "reports";
    }
}
