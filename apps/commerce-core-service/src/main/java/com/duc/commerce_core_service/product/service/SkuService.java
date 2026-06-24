package com.duc.commerce_core_service.product.service;

import static com.duc.commerce_core_service.common.util.SearchUtils.normalize;

import com.duc.commerce_core_service.common.exception.BusinessException;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.exception.ResourceNotFoundException;
import com.duc.commerce_core_service.product.dto.request.CreateSkuRequest;
import com.duc.commerce_core_service.product.dto.request.SkuSearchRequest;
import com.duc.commerce_core_service.product.dto.request.UpdateSkuRequest;
import com.duc.commerce_core_service.product.dto.response.SkuResponse;
import com.duc.commerce_core_service.product.entity.ProductCommercial;
import com.duc.commerce_core_service.product.entity.Sku;
import com.duc.commerce_core_service.product.enums.SkuStatus;
import com.duc.commerce_core_service.product.mapper.SkuMapper;
import com.duc.commerce_core_service.product.repository.ProductCommercialRepository;
import com.duc.commerce_core_service.product.repository.SkuRepository;
import com.duc.commerce_core_service.common.pagination.PaginationHelper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class SkuService {

    private final SkuRepository repository;
    private final ProductCommercialRepository productRepository;
    private final SkuMapper mapper;
    private final PaginationHelper paginationHelper;

    public SkuService(
            SkuRepository repository,
            ProductCommercialRepository productRepository,
            SkuMapper mapper,
            PaginationHelper paginationHelper
    ) {
        this.paginationHelper = paginationHelper;
        this.repository = repository;
        this.productRepository = productRepository;
        this.mapper = mapper;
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
        return toResponse(repository.save(mapper.toEntity(request, product)));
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
        sku.setBarcode(barcode);
        sku.setName(name);
        sku.setColor(color);
        sku.setSize(size);
        if (sellable != null) {
            sku.setSellable(sellable);
        }
        return repository.save(sku);
    }

    @Transactional
    public SkuResponse update(UUID id, UpdateSkuRequest request) {
        Sku sku = findActiveById(id);
        mapper.updateEntity(sku, request);
        return toResponse(repository.save(sku));
    }

    @Transactional
    public SkuResponse updateStatusResponse(UUID id, SkuStatus status) {
        return toResponse(updateStatus(id, status));
    }

    @Transactional
    public Sku updateStatus(UUID id, SkuStatus status) {
        Sku sku = findActiveById(id);
        transitionStatus(sku, status);
        return repository.save(sku);
    }

    @Transactional
    public void delete(UUID id) {
        Sku sku = findActiveById(id);
        transitionStatus(sku, SkuStatus.DELETED);
        sku.setDeletedAt(OffsetDateTime.now());
        repository.save(sku);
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
        if (sku == null || sku.getBasePrice() == null) {
            return null;
        }

        BigDecimal currentSalePrice = getCurrentSalePrice(sku);
        return currentSalePrice == null ? sku.getBasePrice() : currentSalePrice;
    }

    public BigDecimal getCurrentSalePrice(Sku sku) {
        if (sku == null || sku.getSalePrice() == null) {
            return null;
        }

        OffsetDateTime now = OffsetDateTime.now();
        boolean saleStarted = sku.getEffectiveFrom() == null || !sku.getEffectiveFrom().isAfter(now);
        boolean saleNotEnded = sku.getEffectiveTo() == null || sku.getEffectiveTo().isAfter(now);

        return saleStarted && saleNotEnded ? sku.getSalePrice() : null;
    }

    private SkuResponse toResponse(Sku sku) {
        return mapper.toResponse(sku, getCurrentSellPrice(sku));
    }

    private void transitionStatus(Sku sku, SkuStatus target) {
        sku.getStatus().ensureCanTransitionTo(target, "sku " + sku.getId());
        sku.setStatus(target);
    }

    private Pageable pageable(Integer page, Integer pageSize) {
        return paginationHelper.pageable(page, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

}
