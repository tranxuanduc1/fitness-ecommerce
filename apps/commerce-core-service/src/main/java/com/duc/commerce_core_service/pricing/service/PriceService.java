package com.duc.commerce_core_service.pricing.service;

import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.exception.ResourceNotFoundException;
import com.duc.commerce_core_service.pricing.dto.request.CreatePriceRequest;
import com.duc.commerce_core_service.pricing.dto.request.PriceSearchRequest;
import com.duc.commerce_core_service.pricing.dto.request.UpdatePriceRequest;
import com.duc.commerce_core_service.pricing.dto.response.PriceResponse;
import com.duc.commerce_core_service.pricing.entity.Price;
import com.duc.commerce_core_service.pricing.enums.CurrencyCode;
import com.duc.commerce_core_service.pricing.enums.PriceSource;
import com.duc.commerce_core_service.pricing.enums.PriceStatus;
import com.duc.commerce_core_service.pricing.mapper.PriceMapper;
import com.duc.commerce_core_service.pricing.repository.PriceRepository;
import com.duc.commerce_core_service.product.entity.Sku;
import com.duc.commerce_core_service.product.service.SkuService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class PriceService {

    private final PriceRepository repository;
    private final SkuService skuService;
    private final PriceMapper mapper;

    public PriceService(PriceRepository repository, SkuService skuService, PriceMapper mapper) {
        this.repository = repository;
        this.skuService = skuService;
        this.mapper = mapper;
    }

    @Transactional
    public PriceResponse create(CreatePriceRequest request) {
        Sku sku = skuService.findActiveById(request.skuId());
        return mapper.toResponse(repository.save(mapper.toEntity(request, sku)));
    }

    @Transactional
    public Price create(
            UUID skuId,
            CurrencyCode currency,
            BigDecimal basePrice,
            BigDecimal salePrice,
            OffsetDateTime effectiveFrom,
            OffsetDateTime effectiveTo,
            PriceSource source,
            PriceStatus status
    ) {
        Sku sku = skuService.findActiveById(skuId);

        Price price = new Price();
        price.setSku(sku);
        price.setCurrency(currency == null ? CurrencyCode.VND : currency);
        price.setBasePrice(basePrice);
        price.setSalePrice(salePrice);
        price.setEffectiveFrom(effectiveFrom == null ? OffsetDateTime.now() : effectiveFrom);
        price.setEffectiveTo(effectiveTo);
        price.setSource(source == null ? PriceSource.MANUAL : source);
        price.setStatus(status == null ? PriceStatus.ACTIVE : status);
        return repository.save(price);
    }

    @Transactional(readOnly = true)
    public Price getById(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.PRICE_NOT_FOUND,
                        "Price not found with id: " + id
                ));
    }

    @Transactional(readOnly = true)
    public PriceResponse getResponseById(UUID id) {
        return mapper.toResponse(getById(id));
    }

    @Transactional(readOnly = true)
    public List<Price> listBySku(UUID skuId) {
        return repository.findBySkuId(skuId);
    }

    @Transactional(readOnly = true)
    public List<PriceResponse> listResponseBySku(UUID skuId) {
        return listBySku(skuId).stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public Optional<Price> findCurrentPrice(UUID skuId) {
        OffsetDateTime now = OffsetDateTime.now();
        return repository.findBySkuIdAndStatus(skuId, PriceStatus.ACTIVE)
                .stream()
                .filter(price -> !price.getEffectiveFrom().isAfter(now))
                .filter(price -> price.getEffectiveTo() == null || price.getEffectiveTo().isAfter(now))
                .max(Comparator.comparing(Price::getEffectiveFrom));
    }

    @Transactional(readOnly = true)
    public BigDecimal getCurrentSellPrice(UUID skuId) {
        Price price = findCurrentPrice(skuId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.PRICE_NOT_FOUND,
                        "Active price not found for sku id: " + skuId
                ));

        return price.getSalePrice() == null ? price.getBasePrice() : price.getSalePrice();
    }

    @Transactional(readOnly = true)
    public Page<Price> search(PriceStatus status, CurrencyCode currency, PriceSource source, Integer page, Integer pageSize) {
        Pageable pageable = pageable(page, pageSize);

        if (status != null) {
            return repository.findByStatus(status, pageable);
        }

        if (currency != null) {
            return repository.findByCurrency(currency, pageable);
        }

        if (source != null) {
            return repository.findBySource(source, pageable);
        }

        return repository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Page<PriceResponse> search(PriceSearchRequest request) {
        return search(request.status(), request.currency(), request.source(), request.page(), request.pageSize())
                .map(mapper::toResponse);
    }

    @Transactional
    public PriceResponse update(UUID id, UpdatePriceRequest request) {
        Price price = getById(id);
        Sku sku = skuService.findActiveById(request.skuId());
        mapper.updateEntity(price, request, sku);
        return mapper.toResponse(repository.save(price));
    }

    @Transactional
    public Price updateStatus(UUID id, PriceStatus status) {
        Price price = getById(id);
        price.setStatus(status);
        return repository.save(price);
    }

    @Transactional
    public PriceResponse updateStatusResponse(UUID id, PriceStatus status) {
        return mapper.toResponse(updateStatus(id, status));
    }

    private Pageable pageable(Integer page, Integer pageSize) {
        int safePage = page == null || page < 1 ? 0 : page - 1;
        int safeSize = pageSize == null || pageSize < 1 ? 20 : Math.min(pageSize, 100);
        return PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
    }
}
