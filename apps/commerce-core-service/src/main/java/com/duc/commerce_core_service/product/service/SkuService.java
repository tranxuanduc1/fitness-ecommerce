package com.duc.commerce_core_service.product.service;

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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class SkuService {

    private final SkuRepository repository;
    private final ProductCommercialRepository productRepository;
    private final SkuMapper mapper;

    public SkuService(SkuRepository repository, ProductCommercialRepository productRepository, SkuMapper mapper) {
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
        return mapper.toResponse(repository.save(mapper.toEntity(request, product)));
    }

    @Transactional
    public Sku create(
            UUID productId,
            String skuCode,
            String barcode,
            String name,
            String color,
            String size,
            Boolean sellable
    ) {
        if (repository.existsBySkuCodeAndDeletedAtIsNull(skuCode)) {
            throw new BusinessException(ErrorCode.SKU_CODE_ALREADY_EXISTS, "SKU code already exists: " + skuCode);
        }

        ProductCommercial product = productRepository.findByIdAndDeletedAtIsNull(productId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.PRODUCT_NOT_FOUND,
                        "Product not found with id: " + productId
                ));

        Sku sku = new Sku();
        sku.setProduct(product);
        sku.setSkuCode(skuCode);
        sku.setBarcode(barcode);
        sku.setName(name);
        sku.setColor(color);
        sku.setSize(size);
        sku.setStatus(SkuStatus.ACTIVE);
        sku.setSellable(sellable == null || sellable);
        return repository.save(sku);
    }

    @Transactional(readOnly = true)
    public Sku getById(UUID id) {
        return findActiveById(id);
    }

    @Transactional(readOnly = true)
    public SkuResponse getResponseById(UUID id) {
        return mapper.toResponse(getById(id));
    }

    @Transactional(readOnly = true)
    public SkuResponse getResponseBySkuCode(String skuCode) {
        return mapper.toResponse(getBySkuCode(skuCode));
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
        return listByProduct(productId).stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public Page<Sku> search(UUID productId, String keyword, SkuStatus status, Integer page, Integer pageSize) {
        Pageable pageable = pageable(page, pageSize);

        if (productId != null) {
            return repository.findByProductIdAndDeletedAtIsNull(productId, pageable);
        }

        if (status != null) {
            return repository.findByStatusAndDeletedAtIsNull(status, pageable);
        }

        if (keyword != null && !keyword.isBlank()) {
            return repository.findByNameContainingIgnoreCaseAndDeletedAtIsNull(keyword, pageable);
        }

        return repository.findByDeletedAtIsNull(pageable);
    }

    @Transactional(readOnly = true)
    public Page<SkuResponse> search(SkuSearchRequest request) {
        return search(request.productId(), request.keyword(), request.status(), request.page(), request.pageSize())
                .map(mapper::toResponse);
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
        return mapper.toResponse(repository.save(sku));
    }

    @Transactional
    public SkuResponse updateStatusResponse(UUID id, SkuStatus status) {
        return mapper.toResponse(updateStatus(id, status));
    }

    @Transactional
    public Sku updateStatus(UUID id, SkuStatus status) {
        Sku sku = findActiveById(id);
        sku.setStatus(status);
        return repository.save(sku);
    }

    @Transactional
    public void delete(UUID id) {
        Sku sku = findActiveById(id);
        sku.setDeletedAt(OffsetDateTime.now());
        sku.setStatus(SkuStatus.DELETED);
        repository.save(sku);
    }

    public Sku findActiveById(UUID id) {
        return repository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.SKU_NOT_FOUND,
                        "SKU not found with id: " + id
                ));
    }

    private Pageable pageable(Integer page, Integer pageSize) {
        int safePage = page == null || page < 1 ? 0 : page - 1;
        int safeSize = pageSize == null || pageSize < 1 ? 20 : Math.min(pageSize, 100);
        return PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
    }
}
