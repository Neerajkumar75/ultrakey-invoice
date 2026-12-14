
package com.ultrakey.invoice.controller;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import com.ultrakey.invoice.entity.Quotation;
import com.ultrakey.invoice.repository.QuotationRepository;
import com.ultrakey.invoice.service.QuotationPdfService;

@RestController
public class QuotationPdfController {

    private final QuotationRepository quotationRepository;
    private final QuotationPdfService quotationPdfService;

    public QuotationPdfController(
            QuotationRepository quotationRepository,
            QuotationPdfService quotationPdfService) {

        this.quotationRepository = quotationRepository;
        this.quotationPdfService = quotationPdfService;
    }

    @GetMapping("/quotations/{id}/pdf")
    public ResponseEntity<byte[]> downloadQuotationPdf(
            @PathVariable Long id) {

        Quotation quotation = quotationRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Quotation not found"));

        byte[] pdf = quotationPdfService.generateQuotationPdf(quotation);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=quotation-" + id + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}
