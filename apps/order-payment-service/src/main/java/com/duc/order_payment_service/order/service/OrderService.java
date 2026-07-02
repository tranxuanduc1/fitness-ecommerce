package com.duc.order_payment_service.order.service;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.duc.order_payment_service.common.exception.BadRequestException;
import com.duc.order_payment_service.common.exception.ConflictException;
import com.duc.order_payment_service.common.exception.NotFoundException;
import com.duc.order_payment_service.common.util.HashSupport;
import com.duc.order_payment_service.common.util.JsonSupport;
import com.duc.order_payment_service.idempotency_key.entity.IdempotencyKey;
import com.duc.order_payment_service.idempotency_key.repository.IdempotencyKeyRepository;
import com.duc.order_payment_service.integration.commerce_core.CommerceCoreCheckoutClient;
import com.duc.order_payment_service.integration.commerce_core.dto.CheckoutOrderAddressSnapshotResponse;
import com.duc.order_payment_service.integration.commerce_core.dto.CheckoutOrderSnapshotItem;
import com.duc.order_payment_service.integration.commerce_core.dto.CheckoutOrderSnapshotResponse;
import com.duc.order_payment_service.order.dto.request.CreateOrderRequest;
import com.duc.order_payment_service.order.dto.request.OrderItemRequest;
import com.duc.order_payment_service.order.dto.response.OrderDetailResponse;
import com.duc.order_payment_service.order.dto.response.OrderItemResponse;
import com.duc.order_payment_service.order.dto.response.OrderSummaryResponse;
import com.duc.order_payment_service.order.dto.response.OrderTimelineResponse;
import com.duc.order_payment_service.order.entity.Order;
import com.duc.order_payment_service.order.enums.OrderStatus;
import com.duc.order_payment_service.order.enums.PaymentStatus;
import com.duc.order_payment_service.order.repository.OrderRepository;
import com.duc.order_payment_service.order.entity.OrderItem;
import com.duc.order_payment_service.order.repository.OrderItemRepository;
import com.duc.order_payment_service.outbox_event.entity.OutboxEvent;
import com.duc.order_payment_service.outbox_event.repository.OutboxEventRepository;
import com.duc.order_payment_service.payment.dto.response.PaymentTransactionResponse;
import com.duc.order_payment_service.payment.entity.PaymentTransaction;
import com.duc.order_payment_service.payment.repository.PaymentTransactionRepository;
import com.duc.order_payment_service.order.entity.OrderTimeline;
import com.duc.order_payment_service.order.repository.OrderTimelineRepository;
import com.fasterxml.jackson.databind.ObjectMapper;



@Service
public class OrderService {
    private final OrderRepository repository;
    private final OrderItemRepository orderItemRepository;
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final OrderTimelineRepository orderTimelineRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final IdempotencyKeyRepository idempotencyKeyRepository;
    private final ObjectMapper objectMapper;
    private final CommerceCoreCheckoutClient commerceCoreCheckoutClient;

    public OrderService(
            OrderRepository repository,
            OrderItemRepository orderItemRepository,
            PaymentTransactionRepository paymentTransactionRepository,
            OrderTimelineRepository orderTimelineRepository,
            OutboxEventRepository outboxEventRepository,
            IdempotencyKeyRepository idempotencyKeyRepository,
            ObjectMapper objectMapper,
            CommerceCoreCheckoutClient commerceCoreCheckoutClient
    ) {
        this.repository = repository;
        this.orderItemRepository = orderItemRepository;
        this.paymentTransactionRepository = paymentTransactionRepository;
        this.orderTimelineRepository = orderTimelineRepository;
        this.outboxEventRepository = outboxEventRepository;
        this.idempotencyKeyRepository = idempotencyKeyRepository;
        this.objectMapper = objectMapper;
        this.commerceCoreCheckoutClient = commerceCoreCheckoutClient;
    }

    public Page<OrderSummaryResponse> getListOrderByCustomerId(UUID customerId, Integer page, Integer pageSize) {
        Pageable pageable = pageable(page, pageSize);
        return repository.findByCustomerId(customerId, pageable).map(this::toSummaryResponse);
    }

    @Transactional
    public OrderDetailResponse createOrderRecord(String idempotencyKey, CreateOrderRequest request) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new BadRequestException("Idempotency-Key header is required");
        }

        String requestHash = HashSupport.sha256(JsonSupport.toJson(objectMapper, request));
        IdempotencyKey existing = idempotencyKeyRepository.findByIdempotencyKey(idempotencyKey).orElse(null);
        if (existing != null) {
            if (!existing.getRequestHash().equals(requestHash)) {
                throw new ConflictException("Idempotency key already used with a different request");
            }
            if (existing.getResponseBody() != null && !existing.getResponseBody().isBlank()) {
                try {
                    return objectMapper.treeToValue(JsonSupport.toTree(objectMapper, existing.getResponseBody()), OrderDetailResponse.class);
                } catch (Exception ex) {
                    throw new IllegalStateException("Cannot restore cached order response", ex);
                }
            }
            throw new ConflictException("Request is already being processed");
        }

        IdempotencyKey idempotency = new IdempotencyKey();
        idempotency.setIdempotencyKey(idempotencyKey);
        idempotency.setRequestHash(requestHash);
        idempotency.setStatus("PROCESSING");
        idempotency.setExpiresAt(OffsetDateTime.now().plusHours(24));
        idempotencyKeyRepository.save(idempotency);

        CheckoutOrderSnapshotResponse checkoutSnapshot = loadCheckoutSnapshot(request);
        validateCheckoutSnapshot(request, checkoutSnapshot);

        Order order = buildOrder(request, checkoutSnapshot);
        order = repository.save(order);
        List<OrderItem> items = persistItems(order.getId(), checkoutSnapshot.items(), request.items());
        recordTimeline(order.getId(), order.getStatus().name(), "Order created and waiting for payment", "SYSTEM", null, Map.of(
                "itemsCount", items.size(),
                "checkoutSessionId", checkoutSnapshot.checkoutSessionId(),
                "checkoutSessionStatus", checkoutSnapshot.status()
        ));
        enqueueOutbox(
                "order.created",
                "commerce.order.created",
                linkedMap(
                        "orderId", order.getId(),
                        "orderCode", order.getOrderCode(),
                        "checkoutSessionId", order.getCheckoutSessionId(),
                        "customerId", order.getCustomerId(),
                        "status", order.getStatus().name(),
                        "paymentStatus", order.getPaymentStatus().name(),
                        "grandTotal", order.getGrandTotal()
                )
        );

        OrderDetailResponse response = getOrderDetail(order.getId(), null);
        idempotencyKeyRepository.save(idempotency);
        return response;
    }

    @Transactional(readOnly = true)
    public OrderDetailResponse getOrder(UUID orderId) {
        return getOrderDetail(orderId, null);
    }

    @Transactional(readOnly = true)
    public OrderDetailResponse getOrderDetail(UUID orderId, UUID latestPaymentId) {
        Order order = repository.findById(orderId)
                .orElseThrow(() -> new NotFoundException("Order not found: " + orderId));
        List<OrderItemResponse> items = orderItemRepository.findByOrderId(orderId).stream()
                .map(this::toItemResponse)
                .toList();
        List<OrderTimelineResponse> timeline = orderTimelineRepository.findByOrderIdOrderByCreatedAtAsc(orderId).stream()
                .map(this::toTimelineResponse)
                .toList();
        PaymentTransactionResponse latestPayment = null;
        if (latestPaymentId != null) {
            latestPayment = paymentTransactionRepository.findById(latestPaymentId).map(this::toPaymentResponse).orElse(null);
        } else {
            latestPayment = paymentTransactionRepository.findTopByOrderIdOrderByCreatedAtDesc(orderId).map(this::toPaymentResponse).orElse(null);
        }
        return new OrderDetailResponse(
                order.getId(),
                order.getOrderCode(),
                order.getCheckoutSessionId(),
                order.getCustomerId(),
                order.getCustomerName(),
                order.getCustomerPhone(),
                order.getCustomerEmail(),
                JsonSupport.toMap(objectMapper, order.getShippingAddress()),
                order.getStatus().name(),
                order.getPaymentStatus().name(),
                order.getSubtotal(),
                order.getDiscountTotal(),
                order.getShippingFee(),
                order.getGrandTotal(),
                order.getCurrency(),
                order.getCustomerNote(),
                order.getD365Status(),
                order.getD365SalesOrderId(),
                order.getCancelledAt(),
                order.getCompletedAt(),
                items,
                latestPayment,
                timeline,
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
    }

    @Transactional(readOnly = true)
    public Page<OrderSummaryResponse> searchByCustomer(UUID customerId, Integer page, Integer pageSize) {
        Pageable pageable = pageable(page, pageSize);
        return repository.findByCustomerId(customerId, pageable).map(this::toSummaryResponse);
    }

    @Transactional
    public OrderDetailResponse cancelOrder(UUID orderId) {
        Order order = repository.findById(orderId)
                .orElseThrow(() -> new NotFoundException("Order not found: " + orderId));
        if (order.getStatus() == OrderStatus.CANCELLED || order.getStatus() == OrderStatus.COMPLETED) {
            throw new ConflictException("Order cannot be cancelled in its current state");
        }
        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            throw new ConflictException("Paid order cancellation requires refund flow, which is not enabled in this phase");
        }
        order.setStatus(OrderStatus.CANCELLED);
        order.setPaymentStatus(PaymentStatus.CANCELLED);
        order.setCancelledAt(OffsetDateTime.now());
        repository.save(order);
        commerceCoreCheckoutClient.cancelCheckoutSession(order.getCheckoutSessionId());
        recordTimeline(order.getId(), order.getStatus().name(), "Order cancelled", "SYSTEM", null, Map.of());
        enqueueOutbox(
                "order.cancelled",
                "commerce.order.cancelled",
                Map.of("orderId", order.getId(), "orderCode", order.getOrderCode(), "status", order.getStatus().name())
        );
        return getOrderDetail(orderId, null);
    }

    @Transactional(readOnly = true)
    public List<OrderTimelineResponse> getTimeline(UUID orderId) {
        if (!repository.existsById(orderId)) {
            throw new NotFoundException("Order not found: " + orderId);
        }
        return orderTimelineRepository.findByOrderIdOrderByCreatedAtAsc(orderId).stream()
                .map(this::toTimelineResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PaymentTransactionResponse> getPayments(UUID orderId) {
        if (!repository.existsById(orderId)) {
            throw new NotFoundException("Order not found: " + orderId);
        }
        return paymentTransactionRepository.findByOrderIdOrderByCreatedAtDesc(orderId).stream()
                .map(this::toPaymentResponse)
                .toList();
    }

    @Transactional
    public void recordTimeline(UUID orderId, String status, String message, String actorType, UUID actorId, Map<String, Object> metadata) {
        OrderTimeline timeline = new OrderTimeline();
        timeline.setOrderId(orderId);
        timeline.setStatus(status);
        timeline.setMessage(message);
        timeline.setActorType(actorType == null ? "SYSTEM" : actorType);
        timeline.setActorId(actorId);
        timeline.setMetadata(JsonSupport.toJson(objectMapper, metadata == null ? Map.of() : metadata));
        orderTimelineRepository.save(timeline);
    }

    @Transactional
    public void enqueueOutbox(String eventType, String routingKey, Map<String, Object> payload) {
        OutboxEvent event = new OutboxEvent();
        event.setEventType(eventType);
        event.setRoutingKey(routingKey);
        event.setPayload(JsonSupport.toJson(objectMapper, payload == null ? Map.of() : payload));
        outboxEventRepository.save(event);
    }

    @Transactional
    public void completeIdempotencyResponse(String idempotencyKey, OrderDetailResponse response) {
        IdempotencyKey idempotency = idempotencyKeyRepository.findByIdempotencyKey(idempotencyKey)
                .orElseThrow(() -> new NotFoundException("Idempotency key not found"));
        idempotency.setStatus("COMPLETED");
        idempotency.setResponseBody(JsonSupport.toJson(objectMapper, response));
        idempotencyKeyRepository.save(idempotency);
    }

    @Transactional
    public void markPaymentPaid(UUID orderId, PaymentTransaction transaction, Map<String, Object> normalizedPayload) {
        Order order = repository.findById(orderId)
                .orElseThrow(() -> new NotFoundException("Order not found: " + orderId));
        order.setPaymentStatus(PaymentStatus.PAID);
        order.setStatus(OrderStatus.PAID);
        order.setCompletedAt(null);
        repository.save(order);
        commerceCoreCheckoutClient.completeCheckoutSession(order.getCheckoutSessionId());
        recordTimeline(orderId, OrderStatus.PAID.name(), "Payment confirmed", "SYSTEM", null, normalizedPayload);
        enqueueOutbox(
                "payment.paid",
                "commerce.payment.paid",
                linkedMap(
                        "orderId", order.getId(),
                        "orderCode", order.getOrderCode(),
                        "paymentTransactionId", transaction.getId(),
                        "transactionRef", transaction.getTransactionRef(),
                        "status", order.getStatus().name(),
                        "paymentStatus", order.getPaymentStatus().name()
                )
        );
    }

    @Transactional
    public void markPaymentFailed(UUID orderId, PaymentTransaction transaction, String reason, Map<String, Object> normalizedPayload) {
        Order order = repository.findById(orderId)
                .orElseThrow(() -> new NotFoundException("Order not found: " + orderId));
        order.setPaymentStatus(PaymentStatus.FAILED);
        order.setStatus(OrderStatus.PAYMENT_FAILED);
        repository.save(order);
        recordTimeline(orderId, OrderStatus.PAYMENT_FAILED.name(), reason, "SYSTEM", null, normalizedPayload);
        enqueueOutbox(
                "payment.failed",
                "commerce.payment.failed",
                linkedMap(
                        "orderId", order.getId(),
                        "orderCode", order.getOrderCode(),
                        "paymentTransactionId", transaction.getId(),
                        "transactionRef", transaction.getTransactionRef(),
                        "reason", reason,
                        "status", order.getStatus().name(),
                        "paymentStatus", order.getPaymentStatus().name()
                )
        );
    }

    @Transactional
    public void markPaymentExpired(UUID orderId, PaymentTransaction transaction, Map<String, Object> normalizedPayload) {
        Order order = repository.findById(orderId)
                .orElseThrow(() -> new NotFoundException("Order not found: " + orderId));
        order.setPaymentStatus(PaymentStatus.EXPIRED);
        order.setStatus(OrderStatus.PENDING_PAYMENT);
        repository.save(order);
        commerceCoreCheckoutClient.expireCheckoutSession(order.getCheckoutSessionId());
        recordTimeline(orderId, "PAYMENT_EXPIRED", "Payment expired", "SYSTEM", null, normalizedPayload);
        enqueueOutbox(
                "payment.expired",
                "commerce.payment.expired",
                linkedMap(
                        "orderId", order.getId(),
                        "orderCode", order.getOrderCode(),
                        "paymentTransactionId", transaction.getId(),
                        "transactionRef", transaction.getTransactionRef(),
                        "status", order.getStatus().name(),
                        "paymentStatus", order.getPaymentStatus().name()
                )
        );
    }

    public OrderDetailResponse mapOrderDetail(Order order) {
        return getOrderDetail(order.getId(), null);
    }

    private CheckoutOrderSnapshotResponse loadCheckoutSnapshot(CreateOrderRequest request) {
        if (request.checkoutSessionId() == null) {
            throw new BadRequestException("checkoutSessionId is required");
        }
        return commerceCoreCheckoutClient.getOrderSnapshot(request.checkoutSessionId());
    }

    private void validateCheckoutSnapshot(CreateOrderRequest request, CheckoutOrderSnapshotResponse checkoutSnapshot) {
        if (checkoutSnapshot.items() == null || checkoutSnapshot.items().isEmpty()) {
            throw new ConflictException("Checkout session does not contain items");
        }
        if (!List.of("PREPARED", "RESERVED").contains(checkoutSnapshot.status())) {
            throw new ConflictException("Checkout session is not payable in its current state: " + checkoutSnapshot.status());
        }
        if (checkoutSnapshot.expiresAt() != null && checkoutSnapshot.expiresAt().isBefore(OffsetDateTime.now())) {
            throw new ConflictException("Checkout session has expired");
        }
        if (request.customerId() != null && checkoutSnapshot.customerId() != null && !Objects.equals(request.customerId(), checkoutSnapshot.customerId())) {
            throw new ConflictException("Customer id does not match checkout session");
        }

        validateRequestItemsAgainstSnapshot(request.items(), checkoutSnapshot.items());
    }

    private Order buildOrder(CreateOrderRequest request, CheckoutOrderSnapshotResponse checkoutSnapshot) {
        Order order = new Order();
        order.setId(UUID.randomUUID());
        order.setOrderCode(generateOrderCode());
        order.setCheckoutSessionId(checkoutSnapshot.checkoutSessionId());
        order.setCustomerId(checkoutSnapshot.customerId() != null ? checkoutSnapshot.customerId() : request.customerId());
        order.setCustomerName(requiredContact("customerName", firstNonBlank(request.customerName(), checkoutSnapshot.customerName())));
        order.setCustomerPhone(requiredContact("customerPhone", firstNonBlank(request.customerPhone(), checkoutSnapshot.customerPhone())));
        order.setCustomerEmail(firstNonBlank(request.customerEmail(), checkoutSnapshot.customerEmail()));
        order.setShippingAddress(JsonSupport.toJson(objectMapper, resolveShippingAddress(request, checkoutSnapshot)));
        order.setStatus(OrderStatus.PENDING_PAYMENT);
        order.setPaymentStatus(PaymentStatus.UNPAID);
        order.setCurrency(requiredCurrency(request, checkoutSnapshot));
        order.setShippingFee(toLongAmount(checkoutSnapshot.shippingFee(), "shippingFee"));
        order.setCustomerNote(request.customerNote());
        order.setSubtotal(toLongAmount(checkoutSnapshot.subtotalAmount(), "subtotalAmount"));
        order.setDiscountTotal(toLongAmount(checkoutSnapshot.discountAmount(), "discountAmount"));
        order.setGrandTotal(toLongAmount(checkoutSnapshot.totalAmount(), "totalAmount"));
        return order;
    }

    private List<OrderItem> persistItems(UUID orderId, List<CheckoutOrderSnapshotItem> snapshotItems, List<OrderItemRequest> requestItems) {
        Map<String, OrderItemRequest> requestedBySku = requestItems == null ? Map.of() : requestItems.stream()
                .collect(java.util.stream.Collectors.toMap(OrderItemRequest::sku, item -> item, (left, right) -> left, LinkedHashMap::new));
        return snapshotItems.stream().map(snapshotItem -> {
            OrderItemRequest itemRequest = requestedBySku.get(snapshotItem.skuCode());
            OrderItem item = new OrderItem();
            item.setId(UUID.randomUUID());
            item.setOrderId(orderId);
            item.setSku(snapshotItem.skuCode());
            item.setProductName(snapshotItem.productName());
            item.setProductSlug(itemRequest == null ? null : itemRequest.productSlug());
            item.setThumbnailUrl(itemRequest == null ? null : itemRequest.thumbnailUrl());
            item.setQuantity(snapshotItem.quantity());
            item.setUnitPrice(toLongAmount(snapshotItem.unitPrice(), "item.unitPrice"));
            item.setDiscountAmount(calculateDiscountAmount(snapshotItem));
            item.setLineTotal(toLongAmount(snapshotItem.lineTotal(), "item.lineTotal"));
            item.setMetadata(buildItemMetadata(snapshotItem, itemRequest));
            return orderItemRepository.save(item);
        }).toList();
    }

    private void validateRequestItemsAgainstSnapshot(List<OrderItemRequest> requestItems, List<CheckoutOrderSnapshotItem> snapshotItems) {
        if (requestItems == null || requestItems.isEmpty()) {
            return;
        }

        if (requestItems.size() != snapshotItems.size()) {
            throw new ConflictException("Order items do not match checkout session");
        }

        Map<String, OrderItemRequest> requestBySku = requestItems.stream()
                .collect(java.util.stream.Collectors.toMap(OrderItemRequest::sku, item -> item, (left, right) -> {
                    throw new ConflictException("Duplicate sku in order request: " + left.sku());
                }, LinkedHashMap::new));

        for (CheckoutOrderSnapshotItem snapshotItem : snapshotItems) {
            OrderItemRequest requestItem = requestBySku.get(snapshotItem.skuCode());
            if (requestItem == null) {
                throw new ConflictException("Order request is missing sku from checkout session: " + snapshotItem.skuCode());
            }
            if (!Objects.equals(requestItem.quantity(), snapshotItem.quantity())) {
                throw new ConflictException("Quantity mismatch for sku " + snapshotItem.skuCode());
            }
            if (!Objects.equals(requestItem.unitPrice(), toLongAmount(snapshotItem.unitPrice(), "item.unitPrice"))) {
                throw new ConflictException("Unit price mismatch for sku " + snapshotItem.skuCode());
            }
            if (!Objects.equals(requestItem.discountAmount(), calculateDiscountAmount(snapshotItem))) {
                throw new ConflictException("Discount mismatch for sku " + snapshotItem.skuCode());
            }
        }
    }

    private long lineTotal(OrderItemRequest item) {
        long gross = item.quantity() * item.unitPrice();
        long lineTotal = gross - item.discountAmount();
        if (lineTotal < 0) {
            throw new BadRequestException("Item discount cannot exceed item gross amount");
        }
        return lineTotal;
    }

    private String requiredContact(String fieldName, String value) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException(fieldName + " is required");
        }
        return value;
    }

    private String requiredCurrency(CreateOrderRequest request, CheckoutOrderSnapshotResponse checkoutSnapshot) {
        String requestCurrency = request.currency();
        if (requestCurrency != null && !requestCurrency.isBlank()
                && checkoutSnapshot.currency() != null && !checkoutSnapshot.currency().equalsIgnoreCase(requestCurrency)) {
            throw new ConflictException("Currency does not match checkout session");
        }
        return checkoutSnapshot.currency() == null || checkoutSnapshot.currency().isBlank() ? "VND" : checkoutSnapshot.currency();
    }

    private String firstNonBlank(String primary, String fallback) {
        if (primary != null && !primary.isBlank()) {
            return primary;
        }
        return fallback;
    }

    private long toLongAmount(BigDecimal amount, String fieldName) {
        if (amount == null) {
            return 0L;
        }
        try {
            return amount.longValueExact();
        } catch (ArithmeticException ex) {
            throw new ConflictException("Checkout amount " + fieldName + " is not a whole-number amount");
        }
    }

    private long calculateDiscountAmount(CheckoutOrderSnapshotItem snapshotItem) {
        long gross = toLongAmount(snapshotItem.unitPrice(), "item.unitPrice") * snapshotItem.quantity();
        long lineTotal = toLongAmount(snapshotItem.lineTotal(), "item.lineTotal");
        long discount = gross - lineTotal;
        if (discount < 0) {
            throw new ConflictException("Checkout item " + snapshotItem.skuCode() + " has invalid negative discount");
        }
        return discount;
    }

    private String buildItemMetadata(CheckoutOrderSnapshotItem snapshotItem, OrderItemRequest itemRequest) {
        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("skuId", snapshotItem.skuId());
        if (itemRequest != null && itemRequest.metadata() != null) {
            metadata.putAll(itemRequest.metadata());
        }
        return JsonSupport.toJson(objectMapper, metadata);
    }

    private Map<String, Object> resolveShippingAddress(CreateOrderRequest request, CheckoutOrderSnapshotResponse checkoutSnapshot) {
        if (checkoutSnapshot.shippingAddress() != null) {
            return toShippingAddressMap(checkoutSnapshot.shippingAddress());
        }
        if (request.shippingAddress() == null || request.shippingAddress().isEmpty()) {
            throw new BadRequestException("shippingAddress is required when checkout session has no address snapshot");
        }
        return request.shippingAddress();
    }

    private Map<String, Object> toShippingAddressMap(CheckoutOrderAddressSnapshotResponse shippingAddress) {
        Map<String, Object> map = new LinkedHashMap<>();
        if (shippingAddress.addressId() != null) {
            map.put("addressId", shippingAddress.addressId());
        }
        map.put("receiverName", shippingAddress.receiverName());
        map.put("receiverPhone", shippingAddress.receiverPhone());
        map.put("province", shippingAddress.province());
        map.put("district", shippingAddress.district());
        map.put("ward", shippingAddress.ward());
        map.put("addressLine", shippingAddress.addressLine());
        return map;
    }

    private String generateOrderCode() {
        return "ORD-" + java.time.LocalDate.now().toString().replace("-", "") + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private Map<String, Object> linkedMap(Object... entries) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i < entries.length; i += 2) {
            String key = (String) entries[i];
            Object value = entries[i + 1];
            if (value != null) {
                map.put(key, value);
            }
        }
        return map;
    }

    private Pageable pageable(Integer page, Integer pageSize) {
        int resolvedPage = page == null || page < 0 ? 0 : page;
        int resolvedSize = pageSize == null || pageSize <= 0 ? 20 : Math.min(pageSize, 100);
        return PageRequest.of(resolvedPage, resolvedSize, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    private OrderSummaryResponse toSummaryResponse(Order order) {
        return new OrderSummaryResponse(
                order.getId(),
                order.getOrderCode(),
                order.getCheckoutSessionId(),
                order.getCustomerId(),
                order.getCustomerName(),
                order.getCustomerPhone(),
                order.getCustomerEmail(),
                order.getStatus().name(),
                order.getPaymentStatus().name(),
                order.getGrandTotal(),
                order.getCurrency(),
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
    }

    private OrderItemResponse toItemResponse(OrderItem item) {
        return new OrderItemResponse(
                item.getId(),
                item.getOrderId(),
                item.getSku(),
                item.getProductName(),
                item.getProductSlug(),
                item.getThumbnailUrl(),
                item.getQuantity(),
                item.getUnitPrice(),
                item.getDiscountAmount(),
                item.getLineTotal(),
                JsonSupport.toMap(objectMapper, item.getMetadata()),
                item.getCreatedAt()
        );
    }

    private OrderTimelineResponse toTimelineResponse(OrderTimeline timeline) {
        return new OrderTimelineResponse(
                timeline.getId(),
                timeline.getOrderId(),
                timeline.getStatus(),
                timeline.getMessage(),
                timeline.getActorType(),
                timeline.getActorId(),
                JsonSupport.toMap(objectMapper, timeline.getMetadata()),
                timeline.getCreatedAt()
        );
    }

    private PaymentTransactionResponse toPaymentResponse(PaymentTransaction transaction) {
        return new PaymentTransactionResponse(
                transaction.getId(),
                transaction.getOrderId(),
                transaction.getPaymentMethod(),
                transaction.getProvider(),
                transaction.getAmount(),
                transaction.getCurrency(),
                transaction.getStatus(),
                transaction.getTransactionRef(),
                transaction.getProviderTransactionId(),
                transaction.getPaymentUrl(),
                transaction.getQrCodeUrl(),
                transaction.getPaidAt(),
                transaction.getExpiredAt(),
                transaction.getFailedReason(),
                JsonSupport.toMap(objectMapper, transaction.getMetadata()),
                transaction.getCreatedAt(),
                transaction.getUpdatedAt()
        );
    }
}
