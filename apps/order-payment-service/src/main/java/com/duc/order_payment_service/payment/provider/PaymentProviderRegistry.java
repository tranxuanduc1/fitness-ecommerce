package com.duc.order_payment_service.payment.provider;

import java.util.List;

import org.springframework.stereotype.Component;

@Component
public class PaymentProviderRegistry {

    private final List<PaymentProviderAdapter> adapters;

    public PaymentProviderRegistry(List<PaymentProviderAdapter> adapters) {
        this.adapters = adapters;
    }

    public PaymentProviderAdapter resolve(String provider) {
        String normalized = provider == null || provider.isBlank() ? "generic" : provider.trim().toLowerCase();
        return adapters.stream()
                .filter(adapter -> adapter.providerKey().equalsIgnoreCase(normalized))
                .findFirst()
                .orElseGet(this::generic);
    }

    private PaymentProviderAdapter generic() {
        return adapters.stream()
                .filter(adapter -> adapter.providerKey().equalsIgnoreCase("generic"))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Generic payment provider adapter is missing"));
    }
}
