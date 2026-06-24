package com.duc.commerce_core_service.lead.service;

import com.duc.commerce_core_service.lead.entity.Lead;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class NoopLeadAssignmentPolicy implements LeadAssignmentPolicy {

    @Override
    public Optional<String> assign(Lead lead) {
        return Optional.empty();
    }
}
