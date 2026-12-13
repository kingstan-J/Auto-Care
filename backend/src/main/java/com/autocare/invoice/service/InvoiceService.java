package com.autocare.invoice.service;

import com.autocare.assignment.model.PartUsage;
import com.autocare.assignment.model.WorkAssignment;
import com.autocare.assignment.repository.WorkAssignmentRepository;
import com.autocare.booking.model.BookedServiceItem;
import com.autocare.common.exception.BusinessException;
import com.autocare.common.exception.ResourceNotFoundException;
import com.autocare.config.AppProperties;
import com.autocare.invoice.dto.GenerateInvoiceRequest;
import com.autocare.invoice.dto.InvoiceResponse;
import com.autocare.invoice.model.Invoice;
import com.autocare.invoice.model.InvoiceLineItem;
import com.autocare.invoice.model.InvoicePaymentStatus;
import com.autocare.invoice.repository.InvoiceRepository;
import com.autocare.jobcard.model.AdditionalRecommendation;
import com.autocare.jobcard.model.JobCard;
import com.autocare.jobcard.model.JobCardStatus;
import com.autocare.jobcard.repository.JobCardRepository;
import com.autocare.loyalty.service.LoyaltyService;
import com.autocare.notification.model.NotificationType;
import com.autocare.notification.service.NotificationService;
import com.autocare.order.dto.RazorpayOrderInit;
import com.autocare.payment.model.Payment;
import com.autocare.payment.model.PaymentMethod;
import com.autocare.payment.model.PaymentStatus;
import com.autocare.payment.repository.PaymentRepository;
import com.autocare.payment.service.RazorpayGatewayService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final JobCardRepository jobCardRepository;
    private final WorkAssignmentRepository assignmentRepository;
    private final PaymentRepository paymentRepository;
    private final NotificationService notificationService;
    private final InvoicePdfService invoicePdfService;
    private final RazorpayGatewayService razorpayGatewayService;
    private final LoyaltyService loyaltyService;
    private final AppProperties appProperties;

    public InvoiceService(
            InvoiceRepository invoiceRepository,
            JobCardRepository jobCardRepository,
            WorkAssignmentRepository assignmentRepository,
            PaymentRepository paymentRepository,
            NotificationService notificationService,
            InvoicePdfService invoicePdfService,
            RazorpayGatewayService razorpayGatewayService,
            LoyaltyService loyaltyService,
            AppProperties appProperties
    ) {
        this.invoiceRepository = invoiceRepository;
        this.jobCardRepository = jobCardRepository;
        this.assignmentRepository = assignmentRepository;
        this.paymentRepository = paymentRepository;
        this.notificationService = notificationService;
        this.invoicePdfService = invoicePdfService;
        this.razorpayGatewayService = razorpayGatewayService;
        this.loyaltyService = loyaltyService;
        this.appProperties = appProperties;
    }

    public InvoiceResponse generateForJobCard(String jobCardId, GenerateInvoiceRequest request) {
        JobCard card = jobCardRepository.findById(jobCardId)
                .orElseThrow(() -> new ResourceNotFoundException("Job card not found"));

        if (card.getStatus() != JobCardStatus.READY_FOR_DELIVERY && card.getStatus() != JobCardStatus.COMPLETED) {
            throw new BusinessException(
                    "Invoice can only be generated once all service tasks are completed (READY_FOR_DELIVERY or COMPLETED)",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (invoiceRepository.findByJobCardId(jobCardId).isPresent()) {
            throw new BusinessException("An invoice has already been generated for this job card", HttpStatus.CONFLICT);
        }

        List<WorkAssignment> assignments = assignmentRepository.findAllByJobCardIdOrderByCreatedAtAsc(jobCardId);
        List<InvoiceLineItem> items = new ArrayList<>();

        BigDecimal labourTotal = BigDecimal.ZERO;
        for (BookedServiceItem svc : card.getSelectedServices()) {
            BigDecimal price = svc.getBasePrice() != null ? svc.getBasePrice() : BigDecimal.ZERO;
            items.add(new InvoiceLineItem(svc.getServiceName(), "LABOUR", 1, price));
            labourTotal = labourTotal.add(price);
        }

        BigDecimal partsTotal = BigDecimal.ZERO;
        for (WorkAssignment task : assignments) {
            for (PartUsage part : task.getPartsUsed()) {
                BigDecimal unit = part.getUnitCost() != null ? part.getUnitCost() : BigDecimal.ZERO;
                items.add(new InvoiceLineItem(
                        part.getPartName() + (part.getPartNumber() != null ? " (" + part.getPartNumber() + ")" : ""),
                        "PARTS",
                        part.getQuantity(),
                        unit
                ));
                partsTotal = partsTotal.add(unit.multiply(BigDecimal.valueOf(part.getQuantity())));
            }
        }

        BigDecimal additionalTotal = BigDecimal.ZERO;
        for (AdditionalRecommendation rec : card.getAdditionalRecommendations()) {
            if (rec.isApproved()) {
                BigDecimal cost = rec.getEstimatedCost() != null ? rec.getEstimatedCost() : BigDecimal.ZERO;
                items.add(new InvoiceLineItem(rec.getDescription(), "ADDITIONAL_REPAIR", 1, cost));
                additionalTotal = additionalTotal.add(cost);
            }
        }

        BigDecimal subtotal = labourTotal.add(partsTotal).add(additionalTotal);
        BigDecimal discount = (request != null && request.discountAmount() != null)
                ? request.discountAmount()
                : BigDecimal.ZERO;
        if (discount.compareTo(subtotal) > 0) {
            throw new BusinessException("Discount cannot exceed invoice subtotal", HttpStatus.BAD_REQUEST);
        }

        BigDecimal taxRate = (request != null && request.taxRatePercent() != null)
                ? request.taxRatePercent()
                : BigDecimal.valueOf(appProperties.getWorkshop().getDefaultTaxPercent());

        BigDecimal taxableAmount = subtotal.subtract(discount);
        BigDecimal taxAmount = taxableAmount
                .multiply(taxRate)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal finalAmount = taxableAmount.add(taxAmount).setScale(2, RoundingMode.HALF_UP);

        Invoice invoice = new Invoice();
        invoice.setInvoiceNumber(generateInvoiceNumber());
        invoice.setJobCardId(card.getId());
        invoice.setBookingId(card.getBookingId());
        invoice.setCustomerId(card.getCustomerId());
        invoice.setVehicleId(card.getVehicleId());
        invoice.setWorkshopName(appProperties.getWorkshop().getName());
        invoice.setWorkshopAddress(appProperties.getWorkshop().getAddress());
        invoice.setWorkshopPhone(appProperties.getWorkshop().getPhone());
        invoice.setWorkshopEmail(appProperties.getWorkshop().getEmail());
        invoice.setCustomerName(card.getCustomerName());
        invoice.setCustomerEmail(card.getCustomerEmail());
        invoice.setCustomerPhone(card.getCustomerPhone());
        invoice.setVehicleSummary(card.getVehicleYear() + " " + card.getVehicleBrand() + " " + card.getVehicleModel());
        invoice.setRegistrationNumber(card.getRegistrationNumber());
        invoice.setLineItems(items);
        invoice.setLabourCharges(labourTotal.setScale(2, RoundingMode.HALF_UP));
        invoice.setSparePartsCharges(partsTotal.setScale(2, RoundingMode.HALF_UP));
        invoice.setAdditionalCharges(additionalTotal.setScale(2, RoundingMode.HALF_UP));
        invoice.setSubtotal(subtotal.setScale(2, RoundingMode.HALF_UP));
        invoice.setDiscountAmount(discount.setScale(2, RoundingMode.HALF_UP));
        invoice.setTaxRatePercent(taxRate);
        invoice.setTaxAmount(taxAmount);
        invoice.setFinalAmount(finalAmount);
        invoice.setPaymentStatus(InvoicePaymentStatus.UNPAID);
        invoice.setIssuedAt(Instant.now());

        Invoice saved = invoiceRepository.save(invoice);

        notificationService.notify(
                card.getCustomerId(),
                NotificationType.INVOICE_ISSUED,
                "Digital Invoice Issued",
                "Invoice " + saved.getInvoiceNumber() + " for " + saved.getVehicleSummary()
                        + " (₹" + saved.getFinalAmount() + ") is ready to view and download.",
                saved.getId()
        );

        return InvoiceResponse.from(saved);
    }

    public List<InvoiceResponse> listCustomerInvoices(String customerId) {
        return invoiceRepository.findAllByCustomerIdOrderByIssuedAtDesc(customerId).stream()
                .map(InvoiceResponse::from)
                .toList();
    }

    public List<InvoiceResponse> listAllInvoices() {
        return invoiceRepository.findAllByOrderByIssuedAtDesc().stream()
                .map(InvoiceResponse::from)
                .toList();
    }

    public Invoice getInvoiceForActor(String invoiceId, String actingUserId, boolean isAdmin) {
        Invoice inv = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found"));
        if (!isAdmin && !inv.getCustomerId().equals(actingUserId)) {
            throw new BusinessException("You do not have permission to access this invoice", HttpStatus.FORBIDDEN);
        }
        return inv;
    }

    public byte[] generatePdfForActor(String invoiceId, String actingUserId, boolean isAdmin) {
        Invoice inv = getInvoiceForActor(invoiceId, actingUserId, isAdmin);
        return invoicePdfService.renderInvoicePdf(inv);
    }

    public InvoiceResponse payInvoice(String invoiceId, String actingUserId, boolean isAdmin, PaymentMethod method) {
        Invoice inv = getInvoiceForActor(invoiceId, actingUserId, isAdmin);
        if (inv.getPaymentStatus() == InvoicePaymentStatus.PAID) {
            throw new BusinessException("This invoice has already been paid", HttpStatus.BAD_REQUEST);
        }

        Instant now = Instant.now();
        Payment payment = new Payment();
        payment.setPaymentReference("PAY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        payment.setInvoiceId(inv.getId());
        payment.setCustomerId(inv.getCustomerId());
        payment.setAmount(inv.getFinalAmount());
        payment.setMethod(method);
        payment.setStatus(PaymentStatus.PAID);
        payment.setPaidAt(now);
        paymentRepository.save(payment);

        inv.setPaymentStatus(InvoicePaymentStatus.PAID);
        inv.setPaidAt(now);
        Invoice saved = invoiceRepository.save(inv);
        loyaltyService.awardForPaidInvoice(saved.getCustomerId(), saved.getId(), saved.getInvoiceNumber(), saved.getFinalAmount());
        return InvoiceResponse.from(saved);
    }

    public RazorpayOrderInit initiateRazorpayOrder(String invoiceId, String customerId) {
        Invoice inv = getInvoiceForActor(invoiceId, customerId, false);
        if (inv.getPaymentStatus() == InvoicePaymentStatus.PAID) {
            throw new BusinessException("This invoice has already been paid", HttpStatus.BAD_REQUEST);
        }
        RazorpayOrderInit rzpInit = razorpayGatewayService.createGatewayOrder(inv.getInvoiceNumber(), inv.getFinalAmount());
        inv.setRazorpayOrderId(rzpInit.razorpayOrderId());
        invoiceRepository.save(inv);
        return rzpInit;
    }

    public InvoiceResponse verifyRazorpayInvoicePayment(
            String invoiceId,
            String razorpayOrderId,
            String razorpayPaymentId,
            String razorpaySignature,
            String customerId
    ) {
        Invoice inv = getInvoiceForActor(invoiceId, customerId, false);
        if (inv.getPaymentStatus() == InvoicePaymentStatus.PAID) {
            throw new BusinessException("This invoice has already been paid", HttpStatus.BAD_REQUEST);
        }
        if (inv.getRazorpayOrderId() == null || !inv.getRazorpayOrderId().equals(razorpayOrderId.trim())) {
            throw new BusinessException("Mismatched Razorpay order reference for invoice", HttpStatus.BAD_REQUEST);
        }
        boolean valid = razorpayGatewayService.verifySignature(
                razorpayOrderId.trim(),
                razorpayPaymentId.trim(),
                razorpaySignature.trim()
        );
        if (!valid) {
            throw new BusinessException("Invalid Razorpay signature for invoice payment", HttpStatus.BAD_REQUEST);
        }

        return recordRazorpayInvoicePaid(inv, razorpayOrderId.trim(), razorpayPaymentId.trim(), razorpaySignature.trim());
    }

    public String createTestSignatureForInvoice(String invoiceId, String razorpayPaymentId, String customerId) {
        Invoice inv = getInvoiceForActor(invoiceId, customerId, false);
        if (inv.getRazorpayOrderId() == null) {
            throw new BusinessException("Invoice has no active Razorpay order", HttpStatus.BAD_REQUEST);
        }
        return razorpayGatewayService.generateTestSignatureForNonProd(inv.getRazorpayOrderId(), razorpayPaymentId);
    }

    public InvoiceResponse recordRazorpayInvoicePaid(
            Invoice inv,
            String razorpayOrderId,
            String razorpayPaymentId,
            String signature
    ) {
        if (inv.getPaymentStatus() == InvoicePaymentStatus.PAID) {
            return InvoiceResponse.from(inv);
        }
        Instant now = Instant.now();
        Payment payment = paymentRepository.findByInvoiceId(inv.getId()).orElseGet(Payment::new);
        if (payment.getPaymentReference() == null) {
            payment.setPaymentReference("PAY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        }
        payment.setInvoiceId(inv.getId());
        payment.setCustomerId(inv.getCustomerId());
        payment.setPaymentFor("INVOICE");
        payment.setRazorpayOrderId(razorpayOrderId);
        payment.setRazorpayPaymentId(razorpayPaymentId);
        payment.setRazorpaySignature(signature);
        payment.setAmount(inv.getFinalAmount());
        payment.setMethod(PaymentMethod.RAZORPAY);
        payment.setStatus(PaymentStatus.PAID);
        payment.setPaidAt(now);
        paymentRepository.save(payment);

        inv.setPaymentStatus(InvoicePaymentStatus.PAID);
        inv.setRazorpayOrderId(razorpayOrderId);
        inv.setRazorpayPaymentId(razorpayPaymentId);
        inv.setPaidAt(now);
        Invoice saved = invoiceRepository.save(inv);
        loyaltyService.awardForPaidInvoice(saved.getCustomerId(), saved.getId(), saved.getInvoiceNumber(), saved.getFinalAmount());
        return InvoiceResponse.from(saved);
    }

    private String generateInvoiceNumber() {
        String datePart = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String rand = UUID.randomUUID().toString().substring(0, 4).toUpperCase();
        return "INV-" + datePart + "-" + rand;
    }
}
