package com.autocare.booking.controller;

import com.autocare.booking.dto.BookingResponse;
import com.autocare.booking.dto.CreateBookingRequest;
import com.autocare.booking.service.BookingService;
import com.autocare.common.api.ApiResponse;
import com.autocare.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/bookings/me")
@PreAuthorize("hasRole('CUSTOMER')")
public class CustomerBookingController {

    private final BookingService bookingService;

    public CustomerBookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @GetMapping
    public ApiResponse<List<BookingResponse>> listMyBookings(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return ApiResponse.ok(bookingService.listCustomerBookings(currentUser.getUserId()));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<BookingResponse>> createBooking(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody CreateBookingRequest request
    ) {
        BookingResponse created = bookingService.createBooking(currentUser.getUserId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Service appointment booked", created));
    }

    @PatchMapping("/{bookingId}/cancel")
    public ApiResponse<BookingResponse> cancelBooking(
            @PathVariable String bookingId,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ApiResponse.ok(
                "Booking cancelled",
                bookingService.cancelByCustomer(bookingId, currentUser.getUserId())
        );
    }
}
