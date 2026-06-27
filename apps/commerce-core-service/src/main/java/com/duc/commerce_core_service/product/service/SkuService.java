package com.duc.commerce_core_service.product.service;

import static com.duc.commerce_core_service.common.util.SearchUtils.normalize;

import com.duc.commerce_core_service.audit.service.AuditLogService;
import com.duc.commerce_core_service.common.exception.BusinessException;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.exception.ResourceNotFoundException;
import com.duc.commerce_core_service.product.dto.request.CreateSkuRequest;
import com.duc.commerce_core_service.product.dto.request.SkuSearchRequest;
import com.duc.commerce_core_service.product.dto.request.UpdateSkuRequest;
import com.duc.commerce_core_service.product.dto.response.PriceSummaryResponse;
import com.duc.commerce_core_service.product.dto.response.SkuResponse;
import com.duc.commerce_core_service.product.entity.Price;
import com.duc.commerce_core_service.product.entity.ProductCommercial;
import com.duc.commerce_core_service.product.entity.Sku;
import com.duc.commerce_core_service.product.enums.CurrencyCode;
import com.duc.commerce_core_service.product.enums.PriceSource;
import com.duc.commerce_core_service.product.enums.SkuStatus;
import com.duc.commerce_core_service.product.mapper.SkuMapper;
import com.duc.commerce_core_service.product.repository.PriceRepository;
import com.duc.commerce_core_service.product.repository.ProductCommercialRepository;
import com.duc.commerce_core_service.product.repository.SkuRepository;
import com.duc.commerce_core_service.common.pagination.PaginationHelper;
import com.duc.commerce_core_service.event.CommerceEventFactory;
import com.duc.commerce_core_service.event.DomainEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
public class SkuService {

    private final SkuRepository repository;
    private final ProductCommercialRepository productRepository;
    private final PriceRepository priceRepository;
    private final SkuMapper mapper;
    private final PaginationHelper paginationHelper;
    private final AuditLogService auditLogService;
    private final DomainEventPublisher domainEventPublisher;
    private final CommerceEventFactory eventFactory;

    @Autowired
    public SkuService(
            SkuRepository repository,
            ProductCommercialRepository productRepository,
            PriceRepository priceRepository,
            SkuMapper mapper,
            PaginationHelper paginationHelper,
            AuditLogService auditLogService,
            DomainEventPublisher domainEventPublisher,
            CommerceEventFactory eventFactory
    ) {
        this.paginationHelper = paginationHelper;
        this.repository = repository;
        this.productRepository = productRepository;
        this.priceRepository = priceRepository;
        this.mapper = mapper;
        this.auditLogService = auditLogService;
        this.domainEventPublisher = domainEventPublisher;
        this.eventFactory = eventFactory;
    }

    public SkuService(
            SkuRepository repository,
            ProductCommercialRepository productRepository,
            PriceRepository priceRepository,
            SkuMapper mapper,
            PaginationHelper paginationHelper
    ) {
        this(repository, productRepository, priceRepository, mapper, paginationHelper, null, null, null);
    }

    @Transactional
    public SkuResponse create(CreateSkuRequest request) {
        if (repository.existsBySkuCodeAndDeletedAtIsNull(request.skuCode())) {
            throw new BusinessException(ErrorCode.SKU_CODE_ALREADY_EXISTS, "SKU code already exists: " + request.skuCode());
        }
        ProductCommercial product = productRepository.findByIdAndDeletedAtIsNull(request.productId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.PRODUCT_NOT_FOUND,
                        "Product not found with id: " + request.productId()
                ));
        Sku saved = repository.save(mapper.toEntity(request, product));
        Price price = savePriceVersion(saved, request.currency(), request.basePrice(), request.salePrice(), request.effectiveFrom(), request.effectiveTo(), request.source());
        recordAudit("SKU_CREATED", "Sku", saved.getId(), null, snapshot(saved));
        publish(eventFactory == null ? null : eventFactory.productCreated(product, saved));
        publish(eventFactory == null ? null : eventFactory.priceUpdated(price));
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public Sku getById(UUID id) {
        return findActiveById(id);
    }

    @Transactional(readOnly = true)
    public SkuResponse getResponseById(UUID id) {
        return toResponse(getById(id));
    }

    @Transactional(readOnly = true)
    public SkuResponse getResponseBySkuCode(String skuCode) {
        return toResponse(getBySkuCode(skuCode));
    }

    @Transactional(readOnly = true)
    public Sku getBySkuCode(String skuCode) {
        return repository.findBySkuCodeAndDeletedAtIsNull(skuCode)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.SKU_NOT_FOUND,
                        "SKU not found with code: " + skuCode
                ));
    }

    @Transactional(readOnly = true)
    public List<Sku> listByProduct(UUID productId) {
        return repository.findByProductIdAndDeletedAtIsNull(productId);
    }

    @Transactional(readOnly = true)
    public List<SkuResponse> listResponseByProduct(UUID productId) {
        return listByProduct(productId).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public Page<Sku> search(UUID productId, String keyword, SkuStatus status, Integer page, Integer pageSize) {
        Pageable pageable = pageable(page, pageSize);

        return repository.search(productId, normalize(keyword), status, pageable);
    }

    @Transactional(readOnly = true)
    public Page<SkuResponse> search(SkuSearchRequest request) {
        return search(request.productId(), request.keyword(), request.status(), request.page(), request.pageSize())
                .map(this::toResponse);
    }

    @Transactional
    public Sku update(UUID id, String barcode, String name, String color, String size, Boolean sellable) {
        Sku sku = findActiveById(id);
        Map<String, Object> before = snapshot(sku);
        sku.setBarcode(barcode);
        sku.setName(name);
        sku.setColor(color);
        sku.setSize(size);
        if (sellable != null) {
            sku.setSellable(sellable);
        }
        Sku saved = repository.save(sku);
        publishProductUpdated(saved, changedFields(before, snapshot(saved)));
        return saved;
    }

    @Transactional
    public SkuResponse update(UUID id, UpdateSkuRequest request) {
        Sku sku = findActiveById(id);
        Map<String, Object> before = snapshot(sku);
        Map<String, Object> beforePrice = priceSnapshot(sku);
        mapper.updateEntity(sku, request);
        Sku saved = repository.save(sku);
        savePriceVersionIfRequested(saved, request);
        recordAudit("SKU_UPDATED", "Sku", saved.getId(), before, snapshot(saved));
        if (!beforePrice.equals(priceSnapshot(saved))) {
            recordAudit("PRICE_UPDATED", "Sku", saved.getId(), beforePrice, priceSnapshot(saved));
            findLatestPrice(saved).ifPresent(price -> publish(eventFactory == null ? null : eventFactory.priceUpdated(price)));
        }
        publishProductUpdated(saved, changedFields(before, snapshot(saved)));
        return toResponse(saved);
    }

    @Transactional
    public SkuResponse updateStatusResponse(UUID id, SkuStatus status) {
        return toResponse(updateStatus(id, status));
    }

    @Transactional
    public Sku updateStatus(UUID id, SkuStatus status) {
        Sku sku = findActiveById(id);
        Map<String, Object> before = snapshot(sku);
        transitionStatus(sku, status);
        Sku saved = repository.save(sku);
        recordAudit("SKU_UPDATED", "Sku", saved.getId(), before, snapshot(saved));
        publishProductUpdated(saved, changedFields(before, snapshot(saved)));
        return saved;
    }

    @Transactional
    public void delete(UUID id) {
        Sku sku = findActiveById(id);
        Map<String, Object> before = snapshot(sku);
        transitionStatus(sku, SkuStatus.DELETED);
        sku.setDeletedAt(OffsetDateTime.now());
        repository.save(sku);
        recordAudit("SKU_DELETED", "Sku", sku.getId(), before, snapshot(sku));
        publish(eventFactory == null ? null : eventFactory.productDeleted(sku.getProduct(), sku, sku.getDeletedAt()));
    }

    public Sku findActiveById(UUID id) {
        return repository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.SKU_NOT_FOUND,
                        "SKU not found with id: " + id
                ));
    }

    @Transactional(readOnly = true)
    public List<Sku> findPricedActiveSellableByProductId(UUID productId) {
        return repository.findPricedActiveSellableByProductId(productId);
    }

    @Transactional(readOnly = true)
    public BigDecimal getCurrentSellPrice(UUID skuId) {
        Sku sku = findActiveById(skuId);
        BigDecimal currentPrice = getCurrentSellPrice(sku);
        if (currentPrice == null) {
            throw new ResourceNotFoundException(
                    ErrorCode.PRICE_NOT_FOUND,
                    "Price not found for sku id: " + skuId
            );
        }
        return currentPrice;
    }

    public BigDecimal getCurrentSellPrice(Sku sku) {
        Price price = findLatestPrice(sku).orElse(null);
        if (price == null || price.getBasePrice() == null) {
            return null;
        }

        BigDecimal currentSalePrice = getCurrentSalePrice(price);
        return currentSalePrice == null ? price.getBasePrice() : currentSalePrice;
    }

    public BigDecimal getCurrentSalePrice(Sku sku) {
        return getCurrentSalePrice(findLatestPrice(sku).orElse(null));
    }

    @Transactional(readOnly = true)
    public PriceSummaryResponse getCurrentPriceSummary(Sku sku) {
        Price price = findLatestPrice(sku).orElse(null);
        return mapper.toPriceSummaryResponse(price, getCurrentSalePrice(price), getCurrentSellPrice(price));
    }

    private BigDecimal getCurrentSellPrice(Price price) {
        if (price == null || price.getBasePrice() == null) {
            return null;
        }

        BigDecimal currentSalePrice = getCurrentSalePrice(price);
        return currentSalePrice == null ? price.getBasePrice() : currentSalePrice;
    }

    private BigDecimal getCurrentSalePrice(Price price) {
        if (price == null || price.getSalePrice() == null) {
            return null;
        }

        OffsetDateTime now = OffsetDateTime.now();
        boolean saleStarted = price.getEffectiveFrom() == null || !price.getEffectiveFrom().isAfter(now);
        boolean saleNotEnded = price.getEffectiveTo() == null || price.getEffectiveTo().isAfter(now);

        return saleStarted && saleNotEnded ? price.getSalePrice() : null;
    }

    private SkuResponse toResponse(Sku sku) {
        return mapper.toResponse(sku, getCurrentPriceSummary(sku));
    }

    private void transitionStatus(Sku sku, SkuStatus target) {
        sku.getStatus().ensureCanTransitionTo(target, "sku " + sku.getId());
        sku.setStatus(target);
    }

    private Pageable pageable(Integer page, Integer pageSize) {
        return paginationHelper.pageable(page, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    private Map<String, Object> snapshot(Sku sku) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", sku.getId());
        data.put("skuCode", sku.getSkuCode());
        data.put("productId", sku.getProduct() == null ? null : sku.getProduct().getId());
        data.put("name", sku.getName());
        data.put("sellable", sku.getSellable());
        data.put("status", sku.getStatus());
        data.put("price", priceSnapshot(sku));
        return data;
    }

    private Map<String, Object> priceSnapshot(Sku sku) {
        Price price = findLatestPrice(sku).orElse(null);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("basePrice", price == null ? null : price.getBasePrice());
        data.put("salePrice", price == null ? null : price.getSalePrice());
        data.put("effectiveFrom", price == null ? null : price.getEffectiveFrom());
        data.put("effectiveTo", price == null ? null : price.getEffectiveTo());
        data.put("currency", price == null ? null : price.getCurrency());
        data.put("source", price == null ? null : price.getSource());
        return data;
    }

    private Optional<Price> findLatestPrice(Sku sku) {
        if (sku == null || sku.getId() == null) {
            return Optional.empty();
        }
        return priceRepository.findTopBySkuIdOrderByEffectiveFromDescUpdatedAtDescCreatedAtDesc(sku.getId());
    }

    private void savePriceVersionIfRequested(Sku sku, UpdateSkuRequest request) {
        if (request.currency() == null
                && request.basePrice() == null
                && request.salePrice() == null
                && request.effectiveFrom() == null
                && request.effectiveTo() == null
                && request.source() == null) {
            return;
        }

        Price current = findLatestPrice(sku).orElse(null);
        savePriceVersion(
                sku,
                request.currency() != null ? request.currency() : current == null ? CurrencyCode.VND : current.getCurrency(),
                request.basePrice() != null ? request.basePrice() : current == null ? null : current.getBasePrice(),
                request.salePrice() != null ? request.salePrice() : current == null ? null : current.getSalePrice(),
                request.effectiveFrom() != null ? request.effectiveFrom() : current == null ? OffsetDateTime.now() : current.getEffectiveFrom(),
                request.effectiveTo() != null ? request.effectiveTo() : current == null ? null : current.getEffectiveTo(),
                request.source() != null ? request.source() : current == null ? PriceSource.MANUAL : current.getSource()
        );
    }

    private Price savePriceVersion(
            Sku sku,
            CurrencyCode currency,
            BigDecimal basePrice,
            BigDecimal salePrice,
            OffsetDateTime effectiveFrom,
            OffsetDateTime effectiveTo,
            PriceSource source
    ) {
        if (basePrice == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Base price is required");
        }

        CurrencyCode resolvedCurrency = currency == null ? CurrencyCode.VND : currency;
        OffsetDateTime resolvedEffectiveFrom = effectiveFrom == null ? OffsetDateTime.now() : effectiveFrom;
        PriceSource resolvedSource = source == null ? PriceSource.MANUAL : source;

        Price current = findLatestPrice(sku).orElse(null);
        if (current != null
                && current.getCurrency() == resolvedCurrency
                && current.getBasePrice().compareTo(basePrice) == 0
                && compareNullable(current.getSalePrice(), salePrice)
                && Objects.equals(current.getEffectiveFrom(), resolvedEffectiveFrom)
                && Objects.equals(current.getEffectiveTo(), effectiveTo)
                && current.getSource() == resolvedSource) {
            return current;
        }

        Price price = new Price();
        price.setSku(sku);
        price.setCurrency(resolvedCurrency);
        price.setBasePrice(basePrice);
        price.setSalePrice(salePrice);
        price.setEffectiveFrom(resolvedEffectiveFrom);
        price.setEffectiveTo(effectiveTo);
        price.setSource(resolvedSource);
        price.setSyncedAt(OffsetDateTime.now());
        return priceRepository.save(price);
    }

    private boolean compareNullable(BigDecimal left, BigDecimal right) {
        if (left == null || right == null) {
            return left == right;
        }
        return left.compareTo(right) == 0;
    }

    private void recordAudit(String action, String resourceType, UUID resourceId, Object before, Object after) {
        if (auditLogService != null) {
            auditLogService.recordAdminAction(action, resourceType, resourceId, before, after);
        }
    }

    private void publishProductUpdated(Sku sku, List<String> changedFields) {
        publish(eventFactory == null ? null : eventFactory.productUpdated(sku.getProduct(), sku, changedFields));
    }

    private List<String> changedFields(Map<String, Object> before, Map<String, Object> after) {
        List<String> changed = new java.util.ArrayList<>();
        for (String field : List.of("name", "sellable", "status")) {
            if (!Objects.equals(before.get(field), after.get(field))) changed.add(field);
        }
        return changed;
    }

    private void publish(com.duc.commerce_core_service.event.DomainEvent<?> event) {
        if (domainEventPublisher != null && event != null) domainEventPublisher.publish(event);
    }

}
