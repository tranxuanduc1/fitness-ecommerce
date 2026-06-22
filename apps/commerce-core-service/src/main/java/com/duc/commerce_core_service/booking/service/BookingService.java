package com.duc.commerce_core_service.booking.service;

import com.duc.commerce_core_service.booking.entity.Booking;
import com.duc.commerce_core_service.booking.enums.BookingStatus;
import com.duc.commerce_core_service.booking.dto.request.BookingSearchRequest;
import com.duc.commerce_core_service.booking.dto.request.CreateBookingRequest;
import com.duc.commerce_core_service.booking.dto.request.UpdateBookingRequest;
import com.duc.commerce_core_service.booking.dto.response.BookingResponse;
import com.duc.commerce_core_service.booking.mapper.BookingMapper;
import com.duc.commerce_core_service.booking.repository.BookingRepository;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.exception.ResourceNotFoundException;
import com.duc.commerce_core_service.customer.entity.Customer;
import com.duc.commerce_core_service.customer.service.CustomerService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.UUID;

@Service
public class BookingService {

    private final BookingRepository repository;
    private final CustomerService customerService;
    private final BookingMapper mapper;

    public BookingService(BookingRepository repository, CustomerService customerService, BookingMapper mapper) {
        this.repository = repository;
        this.customerService = customerService;
        this.mapper = mapper;
    }

    @Transactional
    public BookingResponse create(CreateBookingRequest request) {
        Customer customer = request.customerId() == null ? null : customerService.getById(request.customerId());
        return mapper.toResponse(repository.save(mapper.toEntity(request, customer)));
    }

    @Transactional
    public Booking create(
            UUID customerId,
            String fullName,
            String phone,
            String email,
            String showroomCode,
            OffsetDateTime preferredTime,
            String note,
            String utmSource,
            String utmMedium,
            String utmCampaign
    ) {
        Customer customer = customerId == null ? null : customerService.getById(customerId);

        Booking booking = new Booking();
        booking.setCustomer(customer);
        booking.setFullName(fullName);
        booking.setPhone(phone);
        booking.setEmail(email);
        booking.setShowroomCode(showroomCode);
        booking.setPreferredTime(preferredTime);
        booking.setNote(note);
        booking.setUtmSource(utmSource);
        booking.setUtmMedium(utmMedium);
        booking.setUtmCampaign(utmCampaign);
        booking.setStatus(BookingStatus.PENDING_CONFIRMATION);
        return repository.save(booking);
    }

    @Transactional(readOnly = true)
    public Booking getById(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.BOOKING_NOT_FOUND,
                        "Booking not found with id: " + id
                ));
    }

    @Transactional(readOnly = true)
    public BookingResponse getResponseById(UUID id) {
        return mapper.toResponse(getById(id));
    }

    @Transactional(readOnly = true)
    public Page<BookingResponse> search(BookingSearchRequest request) {
        return search(request.customerId(), request.status(), request.phone(), request.email(), request.showroomCode(),
                request.page(), request.pageSize()).map(mapper::toResponse);
    }

    @Transactional
    public BookingResponse update(UUID id, UpdateBookingRequest request) {
        Booking booking = getById(id);
        Customer customer = request.customerId() == null ? null : customerService.getById(request.customerId());
        mapper.updateEntity(booking, request, customer);
        return mapper.toResponse(repository.save(booking));
    }

    @Transactional
    public BookingResponse updateStatusResponse(UUID id, BookingStatus status) {
        return mapper.toResponse(updateStatus(id, status));
    }

    @Transactional(readOnly = true)
    public Page<Booking> search(UUID customerId, BookingStatus status, String phone, String email, String showroomCode, Integer page, Integer pageSize) {
        Pageable pageable = pageable(page, pageSize);

        if (customerId != null) {
            return repository.findByCustomerId(customerId, pageable);
        }

        if (status != null) {
            return repository.findByStatus(status, pageable);
        }

        if (phone != null && !phone.isBlank()) {
            return repository.findByPhone(phone, pageable);
        }

        if (email != null && !email.isBlank()) {
            return repository.findByEmailIgnoreCase(email, pageable);
        }

        if (showroomCode != null && !showroomCode.isBlank()) {
            return repository.findByShowroomCode(showroomCode, pageable);
        }

        return repository.findAll(pageable);
    }

    @Transactional
    public Booking updateStatus(UUID id, BookingStatus status) {
        Booking booking = getById(id);
        booking.setStatus(status);
        return repository.save(booking);
    }

    private Pageable pageable(Integer page, Integer pageSize) {
        int safePage = page == null || page < 1 ? 0 : page - 1;
        int safeSize = pageSize == null || pageSize < 1 ? 20 : Math.min(pageSize, 100);
        return PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
    }
}
