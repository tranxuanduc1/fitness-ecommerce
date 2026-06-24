package com.duc.commerce_core_service.booking.service;

import com.duc.commerce_core_service.booking.entity.Booking;
import com.duc.commerce_core_service.booking.enums.BookingStatus;
import com.duc.commerce_core_service.booking.mapper.BookingMapper;
import com.duc.commerce_core_service.booking.repository.BookingRepository;
import com.duc.commerce_core_service.common.exception.BusinessException;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.pagination.PaginationHelper;
import com.duc.commerce_core_service.common.pagination.PaginationProperties;
import com.duc.commerce_core_service.customer.service.CustomerService;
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
class BookingServiceTest {

    @Mock private BookingRepository repository;
    @Mock private CustomerService customerService;
    @Mock private BookingMapper mapper;

    private BookingService service;

    @BeforeEach
    void setUp() {
        service = new BookingService(
                repository,
                customerService,
                mapper,
                new PaginationHelper(new PaginationProperties(20, 100))
        );
    }

    @Test
    void updateStatusRejectsTerminalBookingTransition() {
        Booking booking = new Booking();
        booking.setId(UUID.randomUUID());
        booking.setStatus(BookingStatus.CANCELLED);
        when(repository.findById(booking.getId())).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> service.updateStatus(booking.getId(), BookingStatus.CONFIRMED))
                .isInstanceOfSatisfying(BusinessException.class, ex ->
                        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INVALID_STATUS_TRANSITION));

        verify(repository, never()).save(booking);
    }
}
