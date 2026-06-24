package com.duc.commerce_core_service.inventory.service;

import com.duc.commerce_core_service.common.exception.BusinessException;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.inventory.entity.StockReservation;
import com.duc.commerce_core_service.inventory.enums.StockReservationStatus;
import com.duc.commerce_core_service.inventory.repository.StockReservationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StockReservationServiceTest {

    @Mock
    private StockReservationRepository repository;

    private StockReservationService service;

    @BeforeEach
    void setUp() {
        service = new StockReservationService(repository);
    }

    @Test
    void completeRejectsNonActiveReservation() {
        UUID checkoutSessionId = UUID.randomUUID();
        when(repository.findByCheckoutSessionId(checkoutSessionId))
                .thenReturn(List.of(reservation(StockReservationStatus.COMPLETED)));

        assertThatThrownBy(() -> service.completeByCheckoutSession(checkoutSessionId))
                .isInstanceOfSatisfying(BusinessException.class, ex ->
                        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INVALID_STATUS_TRANSITION));
    }

    @Test
    void releaseRejectsNonActiveReservation() {
        UUID checkoutSessionId = UUID.randomUUID();
        when(repository.findByCheckoutSessionId(checkoutSessionId))
                .thenReturn(List.of(reservation(StockReservationStatus.RELEASED)));

        assertThatThrownBy(() -> service.releaseByCheckoutSession(checkoutSessionId))
                .isInstanceOfSatisfying(BusinessException.class, ex ->
                        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INVALID_STATUS_TRANSITION));
    }

    private StockReservation reservation(StockReservationStatus status) {
        StockReservation reservation = new StockReservation();
        reservation.setId(UUID.randomUUID());
        reservation.setStatus(status);
        return reservation;
    }
}
