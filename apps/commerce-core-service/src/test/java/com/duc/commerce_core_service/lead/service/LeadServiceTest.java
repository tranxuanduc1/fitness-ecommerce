package com.duc.commerce_core_service.lead.service;

import com.duc.commerce_core_service.common.exception.BusinessException;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.pagination.PaginationHelper;
import com.duc.commerce_core_service.common.pagination.PaginationProperties;
import com.duc.commerce_core_service.customer.service.CustomerService;
import com.duc.commerce_core_service.lead.entity.Lead;
import com.duc.commerce_core_service.lead.enums.LeadStatus;
import com.duc.commerce_core_service.lead.mapper.LeadMapper;
import com.duc.commerce_core_service.lead.repository.LeadRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LeadServiceTest {

    @Mock private LeadRepository repository;
    @Mock private CustomerService customerService;
    @Mock private LeadMapper mapper;

    private LeadService service;

    @BeforeEach
    void setUp() {
        service = new LeadService(
                repository,
                customerService,
                mapper,
                new PaginationHelper(new PaginationProperties(20, 100))
        );
    }

    @Test
    void updateStatusRejectsClosedLeadTransition() {
        Lead lead = new Lead();
        lead.setId(UUID.randomUUID());
        lead.setStatus(LeadStatus.CLOSED);
        when(repository.findById(lead.getId())).thenReturn(Optional.of(lead));

        assertThatThrownBy(() -> service.updateStatus(lead.getId(), LeadStatus.CONTACTED))
                .isInstanceOfSatisfying(BusinessException.class, ex ->
                        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INVALID_STATUS_TRANSITION));

        verify(repository, never()).save(lead);
    }
}
