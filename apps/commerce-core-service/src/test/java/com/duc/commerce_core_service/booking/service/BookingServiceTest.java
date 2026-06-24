package com.duc.commerce_core_service.booking.service;

import com.duc.commerce_core_service.booking.dto.request.CreateBookingRequest;
import com.duc.commerce_core_service.booking.entity.Booking;
import com.duc.commerce_core_service.booking.enums.BookingStatus;
import com.duc.commerce_core_service.booking.mapper.BookingMapper;
import com.duc.commerce_core_service.booking.repository.BookingRepository;
import com.duc.commerce_core_service.common.contact.ContactNormalizationService;
import com.duc.commerce_core_service.common.contact.PhoneValidationService;
import com.duc.commerce_core_service.common.exception.BusinessException;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.guard.InMemoryRateLimitGuard;
import com.duc.commerce_core_service.common.pagination.PaginationHelper;
import com.duc.commerce_core_service.common.pagination.PaginationProperties;
import com.duc.commerce_core_service.customer.service.CustomerService;
import com.duc.commerce_core_service.event.CommerceEventFactory;
import com.duc.commerce_core_service.event.DomainEventPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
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
    @Mock private DomainEventPublisher domainEventPublisher;
    @Mock private ShowroomValidator showroomValidator;

    private BookingService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-06-24T10:15:30Z"), ZoneOffset.UTC);
        service = new BookingService(
                repository,
                customerService,
                mapper,
                new PaginationHelper(new PaginationProperties(20, 100)),
                null,
                new ContactNormalizationService(),
                new PhoneValidationService(),
                new InMemoryRateLimitGuard(clock),
                showroomValidator,
                domainEventPublisher,
                new CommerceEventFactory(clock),
                clock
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

    @Test
    void createRejectsPastPreferredTime() {
        CreateBookingRequest request = new CreateBookingRequest(
                null,
                "Booking",
                "0909 000 111",
                "test@example.com",
                "SHOWROOM-1",
                OffsetDateTime.parse("2026-06-23T10:15:30Z"),
                "note",
                "facebook",
                "cpc",
                "sale"
        );
        Booking mapped = new Booking();
        mapped.setFullName(request.fullName());
        mapped.setPhone(request.phone());
        mapped.setEmail(request.email());
        mapped.setShowroomCode(request.showroomCode());
        mapped.setPreferredTime(request.preferredTime());
        when(mapper.toEntity(request, null)).thenReturn(mapped);

        assertThatThrownBy(() -> service.create(request, "127.0.0.1"))
                .isInstanceOfSatisfying(BusinessException.class, ex ->
                        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.VALIDATION_ERROR));
    }
}
