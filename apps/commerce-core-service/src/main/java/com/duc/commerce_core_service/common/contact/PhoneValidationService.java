package com.duc.commerce_core_service.common.contact;

import org.springframework.stereotype.Service;

@Service
public class PhoneValidationService {

    public boolean isValid(String phone) {
        if (phone == null || phone.isBlank()) {
            return false;
        }

        int start = phone.startsWith("+") ? 1 : 0;
        int digits = phone.length() - start;
        if (digits < 9 || digits > 15) {
            return false;
        }

        for (int i = start; i < phone.length(); i++) {
            if (!Character.isDigit(phone.charAt(i))) {
                return false;
            }
        }

        return start == 0 || phone.length() > 1;
    }
}
