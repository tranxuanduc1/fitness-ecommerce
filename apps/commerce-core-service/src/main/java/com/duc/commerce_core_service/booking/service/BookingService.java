package com.duc.commerce_core_service.booking.service;

import static com.duc.commerce_core_service.common.util.SearchUtils.normalize;

import com.duc.commerce_core_service.audit.service.AuditLogService;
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
import com.duc.commerce_core_service.common.pagination.PaginationHelper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class BookingService {

    private final BookingRepository repository;
    private final CustomerService customerService;
    private final BookingMapper mapper;
    private final PaginationHelper paginationHelper;
    private final AuditLogService auditLogService;

    @Autowired
    public BookingService(
            BookingRepository repository,
            CustomerService customerService,
            BookingMapper mapper,
            PaginationHelper paginationHelper,
            AuditLogService auditLogService
    ) {
        this.paginationHelper = paginationHelper;
        this.repository = repository;
        this.customerService = customerService;
        this.mapper = mapper;
        this.auditLogService = auditLogService;
    }

    public BookingService(BookingRepository repository, CustomerService customerService, BookingMapper mapper, PaginationHelper paginationHelper) {
        this(repository, customerService, mapper, paginationHelper, null);
    }

    @Transactional
    public BookingResponse create(CreateBookingRequest request) {
        Customer customer = request.customerId() == null ? null : customerService.getById(request.customerId());
        return mapper.toResponse(repository.save(mapper.toEntity(request, customer)));
    }

    @Transactional
    public BookingResponse createCustomerBooking(CreateBookingRequest request) {
        return create(request);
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

    @Transactional(readOnly = true)
    public Page<BookingResponse> searchBookingResponsesForAdmin(BookingSearchRequest request) {
        return search(request);
    }

    @Transactional
    public BookingResponse update(UUID id, UpdateBookingRequest request) {
        Booking booking = getById(id);
        Map<String, Object> before = snapshot(booking);
        Customer customer = request.customerId() == null ? null : customerService.getById(request.customerId());
        mapper.updateEntity(booking, request, customer);
        Booking saved = repository.save(booking);
        recordAudit("BOOKING_UPDATED", "Booking", saved.getId(), before, snapshot(saved));
        return mapper.toResponse(saved);
    }

    @Transactional
    public BookingResponse updateStatusResponse(UUID id, BookingStatus status) {
        return mapper.toResponse(updateStatus(id, status));
    }

    @Transactional(readOnly = true)
    public Page<Booking> search(UUID customerId, BookingStatus status, String phone, String email, String showroomCode, Integer page, Integer pageSize) {
        Pageable pageable = pageable(page, pageSize);

        return repository.search(
                customerId,
                status,
                normalize(phone),
                normalize(email),
                normalize(showroomCode),
                pageable
        );
    }

    @Transactional
    public Booking updateStatus(UUID id, BookingStatus status) {
        Booking booking = getById(id);
        Map<String, Object> before = snapshot(booking);
        transitionStatus(booking, status);
        Booking saved = repository.save(booking);
        recordAudit("BOOKING_STATUS_UPDATED", "Booking", saved.getId(), before, snapshot(saved));
        return saved;
    }

    private void transitionStatus(Booking booking, BookingStatus target) {
        booking.getStatus().ensureCanTransitionTo(target, "booking " + booking.getId());
        booking.setStatus(target);
    }

    private Pageable pageable(Integer page, Integer pageSize) {
        return paginationHelper.pageable(page, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    private Map<String, Object> snapshot(Booking booking) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", booking.getId());
        data.put("customerId", booking.getCustomer() == null ? null : booking.getCustomer().getId());
        data.put("fullName", booking.getFullName());
        data.put("phone", booking.getPhone());
        data.put("email", booking.getEmail());
        data.put("showroomCode", booking.getShowroomCode());
        data.put("preferredTime", booking.getPreferredTime());
        data.put("status", booking.getStatus());
        return data;
    }

    private void recordAudit(String action, String resourceType, UUID resourceId, Object before, Object after) {
        if (auditLogService != null) {
            auditLogService.recordAdminAction(action, resourceType, resourceId, before, after);
        }
    }

}
