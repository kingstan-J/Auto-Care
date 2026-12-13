package com.autocare.invoice.controller;

import com.autocare.common.api.ApiResponse;
import com.autocare.invoice.dto.InvoiceResponse;
import com.autocare.invoice.dto.PayInvoiceRequest;
import com.autocare.invoice.service.InvoiceService;
import com.autocare.order.dto.RazorpayOrderInit;
import com.autocare.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/invoices/me")
@PreAuthorize("hasRole('CUSTOMER')")
public class CustomerInvoiceController {

    private final InvoiceService invoiceService;

    public CustomerInvoiceController(InvoiceService invoiceService) {
        this.invoiceService = invoiceService;
    }

    @GetMapping
    public ApiResponse<List<InvoiceResponse>> listMyInvoices(
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ApiResponse.ok(invoiceService.listCustomerInvoices(currentUser.getUserId()));
    }

    @GetMapping("/{invoiceId}")
    public ApiResponse<InvoiceResponse> getMyInvoice(
            @PathVariable String invoiceId,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ApiResponse.ok(InvoiceResponse.from(
                invoiceService.getInvoiceForActor(invoiceId, currentUser.getUserId(), false)
        ));
    }

    @PostMapping("/{invoiceId}/pay")
    public ApiResponse<InvoiceResponse> payMyInvoice(
            @PathVariable String invoiceId,
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody PayInvoiceRequest request
    ) {
        return ApiResponse.ok(
                "Invoice payment recorded",
                invoiceService.payInvoice(invoiceId, currentUser.getUserId(), false, request.method())
        );
    }

    @PostMapping("/{invoiceId}/razorpay/order")
    public ApiResponse<RazorpayOrderInit> initiateRazorpayForInvoice(
            @PathVariable String invoiceId,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ApiResponse.ok(
                "Razorpay invoice payment initialized",
                invoiceService.initiateRazorpayOrder(invoiceId, currentUser.getUserId())
        );
    }

    @GetMapping("/{invoiceId}/pdf")
    public ResponseEntity<byte[]> downloadInvoicePdf(
            @PathVariable String invoiceId,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        byte[] pdf = invoiceService.generatePdfForActor(invoiceId, currentUser.getUserId(), false);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(
                ContentDisposition.attachment().filename("autocare-invoice-" + invoiceId + ".pdf").build()
        );
        return ResponseEntity.ok().headers(headers).body(pdf);
    }
}
