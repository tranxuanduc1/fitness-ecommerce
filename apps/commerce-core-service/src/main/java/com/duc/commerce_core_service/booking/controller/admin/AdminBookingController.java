package com.duc.commerce_core_service.booking.controller.admin;

import com.duc.commerce_core_service.booking.dto.request.BookingSearchRequest;
import com.duc.commerce_core_service.booking.dto.request.CreateBookingRequest;
import com.duc.commerce_core_service.booking.dto.request.UpdateBookingRequest;
import com.duc.commerce_core_service.booking.dto.request.UpdateBookingStatusRequest;
import com.duc.commerce_core_service.booking.dto.response.BookingResponse;
import com.duc.commerce_core_service.booking.enums.BookingStatus;
import com.duc.commerce_core_service.booking.service.BookingService;
import com.duc.commerce_core_service.common.api.ApiResponse;
import com.duc.commerce_core_service.common.api.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1/admin/commerce/bookings")
public class AdminBookingController {

    private final BookingService service;

    public AdminBookingController(BookingService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('BOOKING_UPDATE')")
    public ApiResponse<BookingResponse> createBookingForAdmin(@Valid @RequestBody CreateBookingRequest request) {
        return ApiResponse.success(service.create(request));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('BOOKING_READ')")
    public ApiResponse<BookingResponse> getBookingForAdmin(@PathVariable UUID id) {
        return ApiResponse.success(service.getResponseById(id));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('BOOKING_READ')")
    public ApiResponse<PageResponse<BookingResponse>> searchBookingsForAdmin(
            @RequestParam(required = false) UUID customerId,
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(required = false) String phone,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String showroomCode,
            @RequestParam(defaultValue = "1") @Min(1) Integer page,
            @RequestParam(name = "page_size", required = false) @Min(1) Integer pageSize
    ) {
        Page<BookingResponse> result = service.searchBookingResponsesForAdmin(new BookingSearchRequest(
                customerId, status, phone, email, showroomCode, page, pageSize
        ));
        return ApiResponse.success(PageResponse.from(result));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAuthority('BOOKING_UPDATE')")
    public ApiResponse<BookingResponse> updateBookingForAdmin(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateBookingRequest request
    ) {
        return ApiResponse.success(service.update(id, request));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('BOOKING_STATUS_UPDATE')")
    public ApiResponse<BookingResponse> updateBookingStatusForAdmin(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateBookingStatusRequest request
    ) {
        return ApiResponse.success(service.updateStatusResponse(id, request.status()));
    }
}
