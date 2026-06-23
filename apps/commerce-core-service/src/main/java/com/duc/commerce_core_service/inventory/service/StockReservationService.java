package com.duc.commerce_core_service.inventory.service;

import com.duc.commerce_core_service.cart.entity.CartItem;
import com.duc.commerce_core_service.checkout.entity.CheckoutSession;
import com.duc.commerce_core_service.inventory.entity.StockReservation;
import com.duc.commerce_core_service.inventory.enums.StockReservationStatus;
import com.duc.commerce_core_service.inventory.repository.StockReservationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class StockReservationService {

    private final StockReservationRepository repository;

    public StockReservationService(StockReservationRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public int getPendingReservedStock(UUID skuId) {
        return repository.sumActiveQuantityBySkuId(skuId, OffsetDateTime.now());
    }

    @Transactional
    public void reserveForCheckout(CheckoutSession session, List<CartItem> items, OffsetDateTime reservedUntil) {
        List<StockReservation> existingReservations = repository.findByCheckoutSessionId(session.getId());
        if (!existingReservations.isEmpty()) {
            return;
        }

        List<StockReservation> reservations = items.stream()
                .map(item -> {
                    StockReservation reservation = new StockReservation();
                    reservation.setCheckoutSession(session);
                    reservation.setCart(session.getCart());
                    reservation.setSku(item.getSku());
                    reservation.setQuantity(item.getQuantity());
                    reservation.setStatus(StockReservationStatus.ACTIVE);
                    reservation.setReservedUntil(reservedUntil);
                    return reservation;
                })
                .toList();
        repository.saveAll(reservations);
    }

    @Transactional
    public void releaseByCheckoutSession(UUID checkoutSessionId) {
        updateStatus(checkoutSessionId, StockReservationStatus.RELEASED);
    }

    @Transactional
    public void expireByCheckoutSession(UUID checkoutSessionId) {
        updateStatus(checkoutSessionId, StockReservationStatus.EXPIRED);
    }

    @Transactional
    public void completeByCheckoutSession(UUID checkoutSessionId) {
        updateStatus(checkoutSessionId, StockReservationStatus.COMPLETED);
    }

    @Transactional
    public void expireElapsedReservations() {
        List<StockReservation> reservations = repository.findExpiredActiveReservations(
                StockReservationStatus.ACTIVE,
                OffsetDateTime.now()
        );
        reservations.forEach(reservation -> reservation.setStatus(StockReservationStatus.EXPIRED));
        repository.saveAll(reservations);
    }

    private void updateStatus(UUID checkoutSessionId, StockReservationStatus status) {
        List<StockReservation> reservations = repository.findByCheckoutSessionId(checkoutSessionId);
        reservations.stream()
                .filter(reservation -> reservation.getStatus() == StockReservationStatus.ACTIVE)
                .forEach(reservation -> reservation.setStatus(status));
        repository.saveAll(reservations);
    }
}
