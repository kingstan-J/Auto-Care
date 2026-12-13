package com.autocare.booking.controller;

import com.autocare.booking.dto.BookingResponse;
import com.autocare.booking.dto.RejectBookingRequest;
import com.autocare.booking.dto.RescheduleBookingRequest;
import com.autocare.booking.model.BookingStatus;
import com.autocare.booking.service.BookingService;
import com.autocare.common.api.ApiResponse;
import com.autocare.common.api.PagedResult;
import com.autocare.jobcard.dto.CreateJobCardRequest;
import com.autocare.jobcard.dto.JobCardResponse;
import com.autocare.jobcard.service.JobCardService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/bookings")
@PreAuthorize("hasRole('ADMIN')")
public class AdminBookingController {

    private final BookingService bookingService;
    private final JobCardService jobCardService;

    public AdminBookingController(BookingService bookingService, JobCardService jobCardService) {
        this.bookingService = bookingService;
        this.jobCardService = jobCardService;
    }

    @GetMapping
    public ApiResponse<List<BookingResponse>> listBookings(
            @RequestParam(required = false) BookingStatus status
    ) {
        return ApiResponse.ok(bookingService.listAllBookings(status));
    }

    @GetMapping("/paged")
    public ApiResponse<PagedResult<BookingResponse>> listBookingsPaged(
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ApiResponse.ok(PagedResult.slice(bookingService.listAllBookings(status), page, size));
    }

    @PatchMapping("/{bookingId}/confirm")
    public ApiResponse<BookingResponse> confirmBooking(@PathVariable String bookingId) {
        return ApiResponse.ok("Booking confirmed", bookingService.confirmBooking(bookingId));
    }

    @PatchMapping("/{bookingId}/reject")
    public ApiResponse<BookingResponse> rejectBooking(
            @PathVariable String bookingId,
            @Valid @RequestBody RejectBookingRequest request
    ) {
        return ApiResponse.ok("Booking rejected", bookingService.rejectBooking(bookingId, request.reason()));
    }

    @PatchMapping("/{bookingId}/reschedule")
    public ApiResponse<BookingResponse> rescheduleBooking(
            @PathVariable String bookingId,
            @Valid @RequestBody RescheduleBookingRequest request
    ) {
        return ApiResponse.ok("Booking rescheduled", bookingService.rescheduleBooking(bookingId, request));
    }

    @PatchMapping("/{bookingId}/receive-vehicle")
    public ApiResponse<BookingResponse> receiveVehicle(@PathVariable String bookingId) {
        return ApiResponse.ok("Vehicle marked as received at workshop", bookingService.receiveVehicle(bookingId));
    }

    @PostMapping("/{bookingId}/jobcard")
    public ResponseEntity<ApiResponse<JobCardResponse>> createJobCard(
            @PathVariable String bookingId,
            @Valid @RequestBody(required = false) CreateJobCardRequest request
    ) {
        JobCardResponse created = jobCardService.createFromBooking(bookingId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Job card created with initial service tasks", created));
    }
}
