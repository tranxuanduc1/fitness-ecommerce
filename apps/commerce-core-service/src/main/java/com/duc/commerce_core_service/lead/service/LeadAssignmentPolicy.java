package com.duc.commerce_core_service.lead.service;

import com.duc.commerce_core_service.lead.entity.Lead;

import java.util.Optional;

public interface LeadAssignmentPolicy {

    Optional<String> assign(Lead lead);
}
