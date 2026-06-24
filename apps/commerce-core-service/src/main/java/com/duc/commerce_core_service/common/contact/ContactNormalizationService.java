package com.duc.commerce_core_service.common.contact;

import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class ContactNormalizationService {

    public String normalizePhone(String phone) {
        if (phone == null) {
            return null;
        }

        String trimmed = phone.trim();
        if (trimmed.isEmpty()) {
            return null;
        }

        StringBuilder normalized = new StringBuilder();
        for (int i = 0; i < trimmed.length(); i++) {
            char ch = trimmed.charAt(i);
            if (Character.isDigit(ch)) {
                normalized.append(ch);
            } else if (ch == '+' && normalized.isEmpty()) {
                normalized.append(ch);
            }
        }

        return normalized.isEmpty() ? null : normalized.toString();
    }

    public String normalizeEmail(String email) {
        if (email == null) {
            return null;
        }

        String trimmed = email.trim();
        if (trimmed.isEmpty()) {
            return null;
        }

        return trimmed.toLowerCase(Locale.ROOT);
    }

    public String normalizeIdentifier(String identifier) {
        if (identifier == null) {
            return null;
        }

        String trimmed = identifier.trim();
        if (trimmed.isEmpty()) {
            return null;
        }

        return trimmed.contains("@")
                ? normalizeEmail(trimmed)
                : normalizePhone(trimmed);
    }
}
