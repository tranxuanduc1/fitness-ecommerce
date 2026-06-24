package com.duc.commerce_core_service.booking.repository;

import com.duc.commerce_core_service.booking.entity.Booking;
import com.duc.commerce_core_service.booking.enums.BookingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface BookingRepository extends JpaRepository<Booking, UUID> {

    Page<Booking> findByCustomerId(UUID customerId, Pageable pageable);

    Page<Booking> findByStatus(BookingStatus status, Pageable pageable);

    Page<Booking> findByPhone(String phone, Pageable pageable);

    Page<Booking> findByEmailIgnoreCase(String email, Pageable pageable);

    Page<Booking> findByShowroomCode(String showroomCode, Pageable pageable);

    boolean existsByShowroomCodeAndPreferredTimeAndPhoneAndStatusIn(
            String showroomCode,
            java.time.OffsetDateTime preferredTime,
            String phone,
            java.util.Collection<BookingStatus> statuses
    );

    @Query("""
            SELECT b
            FROM Booking b
            WHERE (:customerId IS NULL OR b.customer.id = :customerId)
              AND (:status IS NULL OR b.status = :status)
              AND (:phone IS NULL OR :phone = '' OR b.phone = :phone)
              AND (:email IS NULL OR :email = '' OR LOWER(b.email) = LOWER(:email))
              AND (:showroomCode IS NULL OR :showroomCode = '' OR b.showroomCode = :showroomCode)
            """)
    Page<Booking> search(
            @Param("customerId") UUID customerId,
            @Param("status") BookingStatus status,
            @Param("phone") String phone,
            @Param("email") String email,
            @Param("showroomCode") String showroomCode,
            Pageable pageable
    );
}
