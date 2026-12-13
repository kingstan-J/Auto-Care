package com.autocare.invoice.controller;

import com.autocare.common.api.ApiResponse;
import com.autocare.invoice.dto.GenerateInvoiceRequest;
import com.autocare.invoice.dto.InvoiceResponse;
import com.autocare.invoice.dto.PayInvoiceRequest;
import com.autocare.invoice.service.InvoiceService;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminInvoiceController {

    private final InvoiceService invoiceService;

    public AdminInvoiceController(InvoiceService invoiceService) {
        this.invoiceService = invoiceService;
    }

    @GetMapping("/invoices")
    public ApiResponse<List<InvoiceResponse>> listAllInvoices() {
        return ApiResponse.ok(invoiceService.listAllInvoices());
    }

    @PostMapping("/jobcards/{jobCardId}/invoice")
    public ResponseEntity<ApiResponse<InvoiceResponse>> generateInvoice(
            @PathVariable String jobCardId,
            @Valid @RequestBody(required = false) GenerateInvoiceRequest request
    ) {
        InvoiceResponse created = invoiceService.generateForJobCard(jobCardId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Digital invoice generated", created));
    }

    @PostMapping("/invoices/{invoiceId}/pay")
    public ApiResponse<InvoiceResponse> markPaid(
            @PathVariable String invoiceId,
            @Valid @RequestBody PayInvoiceRequest request
    ) {
        return ApiResponse.ok(
                "Invoice payment recorded",
                invoiceService.payInvoice(invoiceId, null, true, request.method())
        );
    }

    @GetMapping("/invoices/{invoiceId}/pdf")
    public ResponseEntity<byte[]> downloadInvoicePdf(@PathVariable String invoiceId) {
        byte[] pdf = invoiceService.generatePdfForActor(invoiceId, null, true);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(
                ContentDisposition.attachment().filename("autocare-invoice-" + invoiceId + ".pdf").build()
        );
        return ResponseEntity.ok().headers(headers).body(pdf);
    }
}
