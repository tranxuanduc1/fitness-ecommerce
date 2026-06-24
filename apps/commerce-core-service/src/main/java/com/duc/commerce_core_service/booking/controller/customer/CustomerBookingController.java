package com.duc.commerce_core_service.booking.controller.customer;

import com.duc.commerce_core_service.booking.dto.request.CreateBookingRequest;
import com.duc.commerce_core_service.booking.dto.response.BookingResponse;
import com.duc.commerce_core_service.booking.service.BookingService;
import com.duc.commerce_core_service.common.api.ApiResponse;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/customer/commerce/bookings")
public class CustomerBookingController {

    private final BookingService service;

    public CustomerBookingController(BookingService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<BookingResponse> createCustomerBooking(@Valid @RequestBody CreateBookingRequest request, HttpServletRequest servletRequest) {
        return ApiResponse.success(service.createCustomerBooking(request, servletRequest.getRemoteAddr()));
    }
}
