package com.autocare.booking.controller;

import com.autocare.booking.dto.BookingEstimateResponse;
import com.autocare.booking.dto.EstimateRequest;
import com.autocare.booking.dto.SlotAvailabilityResponse;
import com.autocare.booking.service.BookingService;
import com.autocare.common.api.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @GetMapping("/available-slots")
    public ApiResponse<List<SlotAvailabilityResponse>> getAvailableSlots(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return ApiResponse.ok(bookingService.getAvailableSlots(date));
    }

    @PostMapping("/estimate")
    public ApiResponse<BookingEstimateResponse> estimateCost(@Valid @RequestBody EstimateRequest request) {
        return ApiResponse.ok(bookingService.estimateCost(request));
    }
}
