package com.duc.commerce_core_service.booking.service;

import org.springframework.stereotype.Component;

@Component
public class NoopShowroomValidator implements ShowroomValidator {

    @Override
    public void validateActive(String showroomCode) {
        // No showroom source has been integrated yet.
    }
}
