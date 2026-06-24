package com.duc.commerce_core_service.booking.service;

import static com.duc.commerce_core_service.common.util.SearchUtils.normalize;

import com.duc.commerce_core_service.common.contact.ContactNormalizationService;
import com.duc.commerce_core_service.common.contact.PhoneValidationService;
import com.duc.commerce_core_service.common.exception.BusinessException;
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
import com.duc.commerce_core_service.common.guard.InMemoryRateLimitGuard;
import com.duc.commerce_core_service.customer.entity.Customer;
import com.duc.commerce_core_service.customer.service.CustomerService;
import com.duc.commerce_core_service.event.CommerceEventFactory;
import com.duc.commerce_core_service.event.DomainEventPublisher;
import com.duc.commerce_core_service.common.pagination.PaginationHelper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class BookingService {

    private final BookingRepository repository;
    private final CustomerService customerService;
    private final BookingMapper mapper;
    private final PaginationHelper paginationHelper;
    private final AuditLogService auditLogService;
    private final ContactNormalizationService contactNormalizationService;
    private final PhoneValidationService phoneValidationService;
    private final InMemoryRateLimitGuard rateLimitGuard;
    private final ShowroomValidator showroomValidator;
    private final DomainEventPublisher domainEventPublisher;
    private final CommerceEventFactory eventFactory;
    private final Clock clock;

    @Autowired
    public BookingService(
            BookingRepository repository,
            CustomerService customerService,
            BookingMapper mapper,
            PaginationHelper paginationHelper,
            AuditLogService auditLogService,
            ContactNormalizationService contactNormalizationService,
            PhoneValidationService phoneValidationService,
            InMemoryRateLimitGuard rateLimitGuard,
            ShowroomValidator showroomValidator,
            DomainEventPublisher domainEventPublisher,
            CommerceEventFactory eventFactory,
            Clock clock
    ) {
        this.paginationHelper = paginationHelper;
        this.repository = repository;
        this.customerService = customerService;
        this.mapper = mapper;
        this.auditLogService = auditLogService;
        this.contactNormalizationService = contactNormalizationService;
        this.phoneValidationService = phoneValidationService;
        this.rateLimitGuard = rateLimitGuard;
        this.showroomValidator = showroomValidator;
        this.domainEventPublisher = domainEventPublisher;
        this.eventFactory = eventFactory;
        this.clock = clock;
    }

    public BookingService(BookingRepository repository, CustomerService customerService, BookingMapper mapper, PaginationHelper paginationHelper) {
        this(repository, customerService, mapper, paginationHelper, null, null, null, null, null, null, null, Clock.systemUTC());
    }

    @Transactional
    public BookingResponse create(CreateBookingRequest request) {
        return create(request, null);
    }

    @Transactional
    public BookingResponse create(CreateBookingRequest request, String requesterIp) {
        Customer customer = request.customerId() == null ? null : customerService.getById(request.customerId());
        Booking booking = mapper.toEntity(request, customer);
        normalizeBooking(booking);
        validateBooking(booking);
        applyRateLimit(booking.getPhone(), requesterIp);
        showroomValidator.validateActive(booking.getShowroomCode());
        ensureSlotAvailable(booking);
        Booking saved = repository.save(booking);
        domainEventPublisher.publish(eventFactory.bookingCreated(saved));
        return mapper.toResponse(saved);
    }

    @Transactional
    public BookingResponse createCustomerBooking(CreateBookingRequest request) {
        return create(request);
    }

    @Transactional
    public BookingResponse createCustomerBooking(CreateBookingRequest request, String requesterIp) {
        return create(request, requesterIp);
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
        booking.setPhone(contactNormalizationService.normalizePhone(phone));
        booking.setEmail(contactNormalizationService.normalizeEmail(email));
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
        normalizeBooking(booking);
        validateBooking(booking);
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

    private void normalizeBooking(Booking booking) {
        booking.setPhone(contactNormalizationService.normalizePhone(booking.getPhone()));
        booking.setEmail(contactNormalizationService.normalizeEmail(booking.getEmail()));
    }

    private void validateBooking(Booking booking) {
        if (!phoneValidationService.isValid(booking.getPhone())) {
            throw new BusinessException(ErrorCode.INVALID_CONTACT, "Booking phone is invalid");
        }

        if (booking.getPreferredTime() != null && booking.getPreferredTime().isBefore(OffsetDateTime.now(clock))) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Preferred time must not be in the past");
        }
    }

    private void ensureSlotAvailable(Booking booking) {
        if (booking.getShowroomCode() == null || booking.getPreferredTime() == null) {
            return;
        }

        boolean exists = repository.existsByShowroomCodeAndPreferredTimeAndPhoneAndStatusIn(
                booking.getShowroomCode(),
                booking.getPreferredTime(),
                booking.getPhone(),
                Set.of(BookingStatus.PENDING_CONFIRMATION, BookingStatus.CONFIRMED)
        );
        if (exists) {
            throw new BusinessException(ErrorCode.BOOKING_SLOT_UNAVAILABLE, "Booking slot is already reserved");
        }
    }

    private void applyRateLimit(String phone, String requesterIp) {
        rateLimitGuard.check("booking:phone", phone, 3, Duration.ofMinutes(10));
        if (requesterIp != null && !requesterIp.isBlank()) {
            rateLimitGuard.check("booking:ip", requesterIp, 10, Duration.ofMinutes(10));
        }
    }

}
