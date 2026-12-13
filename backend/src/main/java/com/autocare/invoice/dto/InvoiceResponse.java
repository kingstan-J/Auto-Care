package com.autocare.invoice.dto;

import com.autocare.invoice.model.Invoice;
import com.autocare.invoice.model.InvoiceLineItem;
import com.autocare.invoice.model.InvoicePaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record InvoiceResponse(
        String id,
        String invoiceNumber,
        String jobCardId,
        String bookingId,
        String customerId,
        String vehicleId,
        String workshopName,
        String workshopAddress,
        String workshopPhone,
        String workshopEmail,
        String customerName,
        String customerEmail,
        String customerPhone,
        String vehicleSummary,
        String registrationNumber,
        List<InvoiceLineItem> lineItems,
        BigDecimal labourCharges,
        BigDecimal sparePartsCharges,
        BigDecimal additionalCharges,
        BigDecimal subtotal,
        BigDecimal discountAmount,
        BigDecimal taxRatePercent,
        BigDecimal taxAmount,
        BigDecimal finalAmount,
        InvoicePaymentStatus paymentStatus,
        Instant issuedAt,
        Instant paidAt
) {
    public static InvoiceResponse from(Invoice inv) {
        return new InvoiceResponse(
                inv.getId(),
                inv.getInvoiceNumber(),
                inv.getJobCardId(),
                inv.getBookingId(),
                inv.getCustomerId(),
                inv.getVehicleId(),
                inv.getWorkshopName(),
                inv.getWorkshopAddress(),
                inv.getWorkshopPhone(),
                inv.getWorkshopEmail(),
                inv.getCustomerName(),
                inv.getCustomerEmail(),
                inv.getCustomerPhone(),
                inv.getVehicleSummary(),
                inv.getRegistrationNumber(),
                inv.getLineItems(),
                inv.getLabourCharges(),
                inv.getSparePartsCharges(),
                inv.getAdditionalCharges(),
                inv.getSubtotal(),
                inv.getDiscountAmount(),
                inv.getTaxRatePercent(),
                inv.getTaxAmount(),
                inv.getFinalAmount(),
                inv.getPaymentStatus(),
                inv.getIssuedAt(),
                inv.getPaidAt()
        );
    }
}
