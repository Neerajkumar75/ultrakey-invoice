
package com.ultrakey.invoice.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;

import com.ultrakey.invoice.entity.Invoice;
import com.ultrakey.invoice.entity.Payment;
import com.ultrakey.invoice.entity.Client;
import com.ultrakey.invoice.entity.Quotation;

import com.ultrakey.invoice.repository.InvoiceRepository;
import com.ultrakey.invoice.repository.PaymentRepository;
import com.ultrakey.invoice.repository.ClientRepository;
import com.ultrakey.invoice.repository.QuotationRepository;

@Service
public class ReportService {

    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final ClientRepository clientRepository;
    private final QuotationRepository quotationRepository;

    public ReportService(
            InvoiceRepository invoiceRepository,
            PaymentRepository paymentRepository,
            ClientRepository clientRepository,
            QuotationRepository quotationRepository) {

        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
        this.clientRepository = clientRepository;
        this.quotationRepository = quotationRepository;
    }

    public List<Invoice> getInvoices(LocalDate from, LocalDate to) {

        return invoiceRepository.findAll().stream()
                .filter(i -> i.getInvoiceDate() != null)
                .filter(i -> from == null || !i.getInvoiceDate().isBefore(from))
                .filter(i -> to == null || !i.getInvoiceDate().isAfter(to))
                .toList();
    }

    public List<Payment> getPayments(LocalDate from, LocalDate to) {

        return paymentRepository.findAll().stream()
                .filter(p -> p.getPaymentDate() != null)
                .filter(p -> from == null || !p.getPaymentDate().isBefore(from))
                .filter(p -> to == null || !p.getPaymentDate().isAfter(to))
                .toList();
    }

    public List<Client> getClients() {
        return clientRepository.findAll();
    }

    public List<Quotation> getQuotations(LocalDate from, LocalDate to) {

        return quotationRepository.findAll().stream()
                .filter(q -> q.getQuotationDate() != null)
                .filter(q -> from == null || !q.getQuotationDate().isBefore(from))
                .filter(q -> to == null || !q.getQuotationDate().isAfter(to))
                .toList();
    }

    public BigDecimal getTotalInvoiceValue(List<Invoice> invoices) {

        return invoices.stream()
                .map(i -> safe(i.getAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getTotalPaid(List<Invoice> invoices) {

        return invoices.stream()
                .map(i -> safe(i.getAmountPaid()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getOutstanding(List<Invoice> invoices) {

        return invoices.stream()
                .map(Invoice::getOutstandingAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getTotalGST(List<Invoice> invoices) {

        return invoices.stream()
                .map(i -> safe(i.getGstAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getTotalPaymentValue(List<Payment> payments) {

        return payments.stream()
                .map(p -> safe(p.getAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getTotalQuotationValue(List<Quotation> quotations) {

        return quotations.stream()
                .map(q -> safe(q.getAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal safe(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
