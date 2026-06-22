package com.duc.commerce_core_service.booking.repository;

import com.duc.commerce_core_service.booking.entity.Booking;
import com.duc.commerce_core_service.booking.enums.BookingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface BookingRepository extends JpaRepository<Booking, UUID> {

    Page<Booking> findByCustomerId(UUID customerId, Pageable pageable);

    Page<Booking> findByStatus(BookingStatus status, Pageable pageable);

    Page<Booking> findByPhone(String phone, Pageable pageable);

    Page<Booking> findByEmailIgnoreCase(String email, Pageable pageable);

    Page<Booking> findByShowroomCode(String showroomCode, Pageable pageable);
}
