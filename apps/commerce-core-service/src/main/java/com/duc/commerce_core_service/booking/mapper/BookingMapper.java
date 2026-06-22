package com.duc.commerce_core_service.booking.mapper;

import com.duc.commerce_core_service.booking.dto.request.CreateBookingRequest;
import com.duc.commerce_core_service.booking.dto.request.UpdateBookingRequest;
import com.duc.commerce_core_service.booking.dto.response.BookingResponse;
import com.duc.commerce_core_service.booking.entity.Booking;
import com.duc.commerce_core_service.booking.enums.BookingStatus;
import com.duc.commerce_core_service.customer.entity.Customer;
import org.springframework.stereotype.Component;

@Component
public class BookingMapper {

    public Booking toEntity(CreateBookingRequest request, Customer customer) {
        Booking booking = new Booking();
        booking.setCustomer(customer);
        booking.setStatus(BookingStatus.PENDING_CONFIRMATION);
        apply(request.fullName(), request.phone(), request.email(), request.showroomCode(), request.preferredTime(),
                request.note(), request.utmSource(), request.utmMedium(), request.utmCampaign(), booking);
        return booking;
    }

    public void updateEntity(Booking booking, UpdateBookingRequest request, Customer customer) {
        booking.setCustomer(customer);
        apply(request.fullName(), request.phone(), request.email(), request.showroomCode(), request.preferredTime(),
                request.note(), request.utmSource(), request.utmMedium(), request.utmCampaign(), booking);
    }

    public BookingResponse toResponse(Booking booking) {
        return new BookingResponse(
                booking.getId(),
                booking.getCustomer() == null ? null : booking.getCustomer().getId(),
                booking.getFullName(),
                booking.getPhone(),
                booking.getEmail(),
                booking.getShowroomCode(),
                booking.getPreferredTime(),
                booking.getNote(),
                booking.getStatus(),
                booking.getUtmSource(),
                booking.getUtmMedium(),
                booking.getUtmCampaign(),
                booking.getCreatedAt(),
                booking.getUpdatedAt()
        );
    }

    private void apply(String fullName, String phone, String email, String showroomCode, java.time.OffsetDateTime preferredTime,
                       String note, String utmSource, String utmMedium, String utmCampaign, Booking booking) {
        booking.setFullName(fullName);
        booking.setPhone(phone);
        booking.setEmail(email);
        booking.setShowroomCode(showroomCode);
        booking.setPreferredTime(preferredTime);
        booking.setNote(note);
        booking.setUtmSource(utmSource);
        booking.setUtmMedium(utmMedium);
        booking.setUtmCampaign(utmCampaign);
    }
}
