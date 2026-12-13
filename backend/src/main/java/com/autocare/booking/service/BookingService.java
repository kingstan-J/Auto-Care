package com.autocare.booking.service;

import com.autocare.booking.dto.BookingEstimateResponse;
import com.autocare.booking.dto.BookingResponse;
import com.autocare.booking.dto.CreateBookingRequest;
import com.autocare.booking.dto.EstimateRequest;
import com.autocare.booking.dto.RescheduleBookingRequest;
import com.autocare.booking.dto.SlotAvailabilityResponse;
import com.autocare.booking.model.BookedServiceItem;
import com.autocare.booking.model.Booking;
import com.autocare.booking.model.BookingStatus;
import com.autocare.booking.repository.BookingRepository;
import com.autocare.common.exception.BusinessException;
import com.autocare.common.exception.ResourceNotFoundException;
import com.autocare.department.model.ServiceDepartment;
import com.autocare.department.repository.ServiceDepartmentRepository;
import com.autocare.notification.model.NotificationType;
import com.autocare.notification.service.NotificationService;
import com.autocare.service.model.WorkshopService;
import com.autocare.service.repository.WorkshopServiceRepository;
import com.autocare.user.model.User;
import com.autocare.user.repository.UserRepository;
import com.autocare.vehicle.model.Vehicle;
import com.autocare.vehicle.service.VehicleService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class BookingService {

    private static final int MAX_BOOKINGS_PER_SLOT = 5;
    private static final BigDecimal INSPECTION_CHARGE = new BigDecimal("499.00");
    private static final List<String> STANDARD_SLOTS = List.of(
            "09:00 AM",
            "11:30 AM",
            "02:30 PM",
            "04:30 PM"
    );
    private static final Set<BookingStatus> ACTIVE_SLOT_STATUSES = EnumSet.of(
            BookingStatus.PENDING,
            BookingStatus.CONFIRMED,
            BookingStatus.VEHICLE_RECEIVED,
            BookingStatus.IN_PROGRESS,
            BookingStatus.READY_FOR_DELIVERY
    );

    private final BookingRepository bookingRepository;
    private final VehicleService vehicleService;
    private final UserRepository userRepository;
    private final WorkshopServiceRepository serviceRepository;
    private final ServiceDepartmentRepository departmentRepository;
    private final NotificationService notificationService;

    public BookingService(
            BookingRepository bookingRepository,
            VehicleService vehicleService,
            UserRepository userRepository,
            WorkshopServiceRepository serviceRepository,
            ServiceDepartmentRepository departmentRepository,
            NotificationService notificationService
    ) {
        this.bookingRepository = bookingRepository;
        this.vehicleService = vehicleService;
        this.userRepository = userRepository;
        this.serviceRepository = serviceRepository;
        this.departmentRepository = departmentRepository;
        this.notificationService = notificationService;
    }

    public List<SlotAvailabilityResponse> getAvailableSlots(LocalDate date) {
        if (date.isBefore(LocalDate.now())) {
            return STANDARD_SLOTS.stream()
                    .map(slot -> new SlotAvailabilityResponse(slot, MAX_BOOKINGS_PER_SLOT, MAX_BOOKINGS_PER_SLOT, false))
                    .toList();
        }
        return STANDARD_SLOTS.stream()
                .map(slot -> {
                    long booked = bookingRepository.countByScheduledDateAndTimeSlotAndStatusIn(
                            date, slot, ACTIVE_SLOT_STATUSES
                    );
                    return new SlotAvailabilityResponse(
                            slot,
                            booked,
                            MAX_BOOKINGS_PER_SLOT,
                            booked < MAX_BOOKINGS_PER_SLOT
                    );
                })
                .toList();
    }

    public BookingEstimateResponse estimateCost(EstimateRequest request) {
        List<BookedServiceItem> items = resolveActiveBookedServices(request.serviceIds());
        BigDecimal labourCost = items.stream()
                .map(BookedServiceItem::getBasePrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        int totalMinutes = items.stream()
                .mapToInt(BookedServiceItem::getEstimatedDurationMinutes)
                .sum();
        BigDecimal estimatedParts = BigDecimal.ZERO;
        BigDecimal additionalCharges = request.inspectionRequested() ? INSPECTION_CHARGE : BigDecimal.ZERO;
        BigDecimal total = labourCost.add(estimatedParts).add(additionalCharges);

        return new BookingEstimateResponse(
                items,
                labourCost,
                estimatedParts,
                additionalCharges,
                total,
                totalMinutes,
                "This cost summary is an estimate only and is not the final invoice. Any additional repairs or parts discovered during inspection require your approval before being billed."
        );
    }

    public BookingResponse createBooking(String customerId, CreateBookingRequest request) {
        LocalDate today = LocalDate.now();
        if (request.scheduledDate().isBefore(today)) {
            throw new BusinessException("Appointment date cannot be in the past", HttpStatus.BAD_REQUEST);
        }

        User customer = userRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer account not found"));

        Vehicle vehicle = vehicleService.getOwnedVehicle(request.vehicleId(), customerId);
        String slot = request.timeSlot().trim();

        validateSlotAvailability(vehicle.getId(), request.scheduledDate(), slot);

        List<BookedServiceItem> bookedItems = resolveActiveBookedServices(request.serviceIds());
        BigDecimal total = bookedItems.stream()
                .map(BookedServiceItem::getBasePrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (request.inspectionRequested()) {
            total = total.add(INSPECTION_CHARGE);
        }

        Booking booking = new Booking();
        booking.setBookingNumber(generateBookingNumber(request.scheduledDate()));
        booking.setCustomerId(customer.getId());
        booking.setCustomerName(customer.getFullName());
        booking.setCustomerPhone(customer.getPhone());
        booking.setVehicleId(vehicle.getId());
        booking.setVehicleSummary(vehicle.getManufacturingYear() + " " + vehicle.getBrand() + " " + vehicle.getModel());
        booking.setRegistrationNumber(vehicle.getRegistrationNumber());
        booking.setServices(bookedItems);
        booking.setEstimatedTotal(total);
        booking.setScheduledDate(request.scheduledDate());
        booking.setTimeSlot(slot);
        booking.setCustomerComplaints(trimToNull(request.customerComplaints()));
        booking.setInspectionRequested(request.inspectionRequested());
        if (request.pickupLatitude() != null && (request.pickupLatitude() < -90.0 || request.pickupLatitude() > 90.0)) {
            throw new BusinessException("Pickup latitude must be between -90 and 90", HttpStatus.BAD_REQUEST);
        }
        if (request.pickupLongitude() != null && (request.pickupLongitude() < -180.0 || request.pickupLongitude() > 180.0)) {
            throw new BusinessException("Pickup longitude must be between -180 and 180", HttpStatus.BAD_REQUEST);
        }
        booking.setPickupAddress(trimToNull(request.pickupAddress()));
        booking.setPickupLatitude(request.pickupLatitude());
        booking.setPickupLongitude(request.pickupLongitude());
        booking.setStatus(BookingStatus.PENDING);

        Booking saved = bookingRepository.save(booking);

        notificationService.notify(
                customer.getId(),
                NotificationType.BOOKING_CONFIRMATION,
                "Booking Request Received",
                "Your booking " + saved.getBookingNumber() + " for " + saved.getVehicleSummary()
                        + " on " + saved.getScheduledDate() + " at " + saved.getTimeSlot() + " has been submitted.",
                saved.getId()
        );

        return BookingResponse.from(saved);
    }

    public List<BookingResponse> listCustomerBookings(String customerId) {
        return bookingRepository.findAllByCustomerIdOrderByScheduledDateDescCreatedAtDesc(customerId).stream()
                .map(BookingResponse::from)
                .toList();
    }

    public List<BookingResponse> listAllBookings(BookingStatus status) {
        List<Booking> list = (status != null)
                ? bookingRepository.findAllByStatusOrderByScheduledDateAscCreatedAtDesc(status)
                : bookingRepository.findAllByOrderByScheduledDateDescCreatedAtDesc();
        return list.stream().map(BookingResponse::from).toList();
    }

    public Booking getById(String bookingId) {
        return bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
    }

    public BookingResponse confirmBooking(String bookingId) {
        Booking booking = getById(bookingId);
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new BusinessException("Only PENDING bookings can be confirmed", HttpStatus.BAD_REQUEST);
        }
        booking.setStatus(BookingStatus.CONFIRMED);
        Booking saved = bookingRepository.save(booking);

        notificationService.notify(
                saved.getCustomerId(),
                NotificationType.BOOKING_CONFIRMATION,
                "Appointment Confirmed",
                "Booking " + saved.getBookingNumber() + " for " + saved.getVehicleSummary()
                        + " is confirmed for " + saved.getScheduledDate() + " at " + saved.getTimeSlot() + ".",
                saved.getId()
        );

        return BookingResponse.from(saved);
    }

    public BookingResponse rejectBooking(String bookingId, String reason) {
        Booking booking = getById(bookingId);
        if (booking.getStatus() == BookingStatus.COMPLETED || booking.getStatus() == BookingStatus.IN_PROGRESS) {
            throw new BusinessException("Cannot reject an in-progress or completed booking", HttpStatus.BAD_REQUEST);
        }
        booking.setStatus(BookingStatus.CANCELLED);
        booking.setRejectionReason(reason.trim());
        return BookingResponse.from(bookingRepository.save(booking));
    }

    public BookingResponse rescheduleBooking(String bookingId, RescheduleBookingRequest request) {
        Booking booking = getById(bookingId);
        if (booking.getStatus() == BookingStatus.COMPLETED || booking.getStatus() == BookingStatus.CANCELLED) {
            throw new BusinessException("Completed or cancelled bookings cannot be rescheduled", HttpStatus.BAD_REQUEST);
        }
        if (request.scheduledDate().isBefore(LocalDate.now())) {
            throw new BusinessException("New appointment date cannot be in the past", HttpStatus.BAD_REQUEST);
        }
        String newSlot = request.timeSlot().trim();
        if (!request.scheduledDate().equals(booking.getScheduledDate()) || !newSlot.equalsIgnoreCase(booking.getTimeSlot())) {
            validateSlotAvailability(booking.getVehicleId(), request.scheduledDate(), newSlot);
        }
        booking.setScheduledDate(request.scheduledDate());
        booking.setTimeSlot(newSlot);
        return BookingResponse.from(bookingRepository.save(booking));
    }

    public BookingResponse receiveVehicle(String bookingId) {
        Booking booking = getById(bookingId);
        if (booking.getStatus() != BookingStatus.CONFIRMED && booking.getStatus() != BookingStatus.PENDING) {
            throw new BusinessException("Vehicle can only be received for PENDING or CONFIRMED bookings", HttpStatus.BAD_REQUEST);
        }
        booking.setStatus(BookingStatus.VEHICLE_RECEIVED);
        booking.setReceivedAt(Instant.now());
        Booking saved = bookingRepository.save(booking);

        notificationService.notify(
                saved.getCustomerId(),
                NotificationType.VEHICLE_RECEIVED,
                "Vehicle Received at Workshop",
                "Your " + saved.getVehicleSummary() + " (" + saved.getRegistrationNumber()
                        + ") has been checked in for service.",
                saved.getId()
        );

        return BookingResponse.from(saved);
    }

    public BookingResponse cancelByCustomer(String bookingId, String customerId) {
        Booking booking = getById(bookingId);
        if (!booking.getCustomerId().equals(customerId)) {
            throw new BusinessException("You do not have permission to cancel this booking", HttpStatus.FORBIDDEN);
        }
        if (booking.getStatus() != BookingStatus.PENDING && booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new BusinessException("Only pending or confirmed bookings can be cancelled", HttpStatus.BAD_REQUEST);
        }
        booking.setStatus(BookingStatus.CANCELLED);
        booking.setRejectionReason("Cancelled by customer");
        return BookingResponse.from(bookingRepository.save(booking));
    }

    private List<BookedServiceItem> resolveActiveBookedServices(List<String> serviceIds) {
        List<String> uniqueServiceIds = serviceIds.stream().distinct().toList();
        List<WorkshopService> foundServices = serviceRepository.findAllById(uniqueServiceIds);
        if (foundServices.size() != uniqueServiceIds.size()) {
            throw new BusinessException("One or more selected services were not found", HttpStatus.BAD_REQUEST);
        }

        Map<String, ServiceDepartment> deptMap = departmentRepository.findAll().stream()
                .collect(Collectors.toMap(ServiceDepartment::getId, Function.identity()));

        List<BookedServiceItem> bookedItems = new ArrayList<>();
        for (WorkshopService svc : foundServices) {
            if (!svc.isActive()) {
                throw new BusinessException("Service is currently unavailable: " + svc.getName(), HttpStatus.BAD_REQUEST);
            }
            ServiceDepartment dept = deptMap.get(svc.getDepartmentId());
            if (dept == null || !dept.isActive()) {
                throw new BusinessException("Service department is currently inactive for: " + svc.getName(), HttpStatus.BAD_REQUEST);
            }
            bookedItems.add(new BookedServiceItem(
                    svc.getId(),
                    dept.getId(),
                    dept.getName(),
                    svc.getName(),
                    svc.getBasePrice(),
                    svc.getEstimatedDurationMinutes()
            ));
        }
        return bookedItems;
    }

    private void validateSlotAvailability(String vehicleId, LocalDate date, String slot) {
        boolean vehicleConflict = bookingRepository.existsByVehicleIdAndScheduledDateAndTimeSlotAndStatusIn(
                vehicleId, date, slot, ACTIVE_SLOT_STATUSES
        );
        if (vehicleConflict) {
            throw new BusinessException(
                    "This vehicle already has an active booking for " + date + " at " + slot,
                    HttpStatus.CONFLICT
            );
        }
        long slotCount = bookingRepository.countByScheduledDateAndTimeSlotAndStatusIn(date, slot, ACTIVE_SLOT_STATUSES);
        if (slotCount >= MAX_BOOKINGS_PER_SLOT) {
            throw new BusinessException(
                    "Selected time slot (" + slot + " on " + date + ") is fully booked. Please choose another slot.",
                    HttpStatus.CONFLICT
            );
        }
    }

    private String generateBookingNumber(LocalDate date) {
        String datePart = date.format(DateTimeFormatter.BASIC_ISO_DATE);
        String rand = UUID.randomUUID().toString().substring(0, 4).toUpperCase();
        return "BK-" + datePart + "-" + rand;
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
