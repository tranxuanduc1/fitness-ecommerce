package com.duc.commerce_core_service.product.service;

import static com.duc.commerce_core_service.common.util.SearchUtils.normalize;

import com.duc.commerce_core_service.common.exception.BusinessException;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.exception.ResourceNotFoundException;
import com.duc.commerce_core_service.audit.service.AuditLogService;
import com.duc.commerce_core_service.common.pagination.PaginationHelper;
import com.duc.commerce_core_service.product.dto.request.CreateProductCommercialRequest;
import com.duc.commerce_core_service.product.dto.request.ProductCommercialSearchRequest;
import com.duc.commerce_core_service.product.dto.request.UpdateProductCommercialRequest;
import com.duc.commerce_core_service.product.dto.response.ProductCommercialResponse;
import com.duc.commerce_core_service.product.dto.response.PriceSummaryResponse;
import com.duc.commerce_core_service.product.dto.response.ProductDetailResponse;
import com.duc.commerce_core_service.product.dto.response.ProductListResponse;
import com.duc.commerce_core_service.product.dto.response.SkuWithPriceResponse;
import com.duc.commerce_core_service.product.entity.ProductCommercial;
import com.duc.commerce_core_service.product.entity.Sku;
import com.duc.commerce_core_service.product.enums.ProductCommercialStatus;
import com.duc.commerce_core_service.product.mapper.ProductCommercialMapper;
import com.duc.commerce_core_service.product.mapper.SkuMapper;
import com.duc.commerce_core_service.product.repository.ProductCommercialRepository;
import com.duc.commerce_core_service.product.repository.SkuRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class ProductCommercialService {

    private final ProductCommercialRepository repository;
    private final SkuRepository skuRepository;
    private final ProductCommercialMapper mapper;
    private final SkuMapper skuMapper;
    private final PaginationHelper paginationHelper;
    private final SkuService skuService;
    private final AuditLogService auditLogService;

    @Autowired
    public ProductCommercialService(
        ProductCommercialRepository repository,
        SkuRepository skuRepository,
        ProductCommercialMapper mapper,
        SkuMapper skuMapper,
        PaginationHelper paginationHelper,
        SkuService skuService,
        AuditLogService auditLogService
    ) {
        this.repository = repository;
        this.skuRepository = skuRepository;
        this.mapper = mapper;
        this.skuMapper = skuMapper;
        this.paginationHelper = paginationHelper;
        this.skuService = skuService;
        this.auditLogService = auditLogService;
    }

    public ProductCommercialService(
        ProductCommercialRepository repository,
        SkuRepository skuRepository,
        ProductCommercialMapper mapper,
        SkuMapper skuMapper,
        PaginationHelper paginationHelper,
        SkuService skuService
    ) {
        this(repository, skuRepository, mapper, skuMapper, paginationHelper, skuService, null);
    }

    @Transactional(readOnly = true)
    public Page<ProductListResponse> search(ProductCommercialSearchRequest request) {
        Pageable pageable = paginationHelper.pageable(request.page(), request.pageSize(), Sort.by(Sort.Direction.DESC, "createdAt"));

        Page<ProductCommercial> page = repository.search(
                normalize(request.keyword()),
                normalize(request.brand()),
                request.categoryId(),
                request.status(),
                pageable
        );

        return page.map(product -> mapper.toListResponse(product, resolveCurrentPrice(product.getId())));
    }

    @Transactional(readOnly = true)
    public Page<ProductListResponse> searchCatalogProducts(ProductCommercialSearchRequest request) {
        return search(request);
    }

    @Transactional(readOnly = true)
    public ProductDetailResponse getDetailById(UUID id) {
        ProductCommercial product = findActiveProductById(id);
        return toDetailResponse(product);
    }

    @Transactional(readOnly = true)
    public ProductDetailResponse getCatalogProductDetail(UUID id) {
        ProductCommercial product = findActiveCatalogProductById(id);
        return toDetailResponse(product);
    }

    private ProductDetailResponse toDetailResponse(ProductCommercial product) {
        List<Sku> skus = skuRepository.findByProductIdAndDeletedAtIsNull(product.getId());

        List<SkuWithPriceResponse> skuResponses = skus.stream()
                .map(this::toSkuWithPriceResponse)
                .toList();

        return mapper.toDetailResponse(product, resolveCurrentPrice(product.getId()), skuResponses);
    }

    @Transactional
    public ProductCommercialResponse create(CreateProductCommercialRequest request) {
        boolean existed = repository.existsByProductCodeAndDeletedAtIsNull(request.productCode());

        if (existed) {
            throw new BusinessException(
                    ErrorCode.PRODUCT_CODE_ALREADY_EXISTS,
                    "Product code already exists: " + request.productCode()
            );
        }

        ProductCommercial product = mapper.toEntity(request);
        ProductCommercial saved = repository.save(product);
        recordAudit(
                "PRODUCT_COMMERCIAL_CREATED",
                "ProductCommercial",
                saved.getId(),
                null,
                snapshot(saved)
        );

        return mapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public ProductCommercialResponse getById(UUID id) {
        ProductCommercial product = findActiveProductById(id);
        return mapper.toResponse(product);
    }


    @Transactional(readOnly = true)
    public ProductCommercialResponse getByProductCode(String productCode) {
        ProductCommercial product = repository
                .findByProductCodeAndDeletedAtIsNull(productCode)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.PRODUCT_NOT_FOUND,
                        "Product not found with code: " + productCode
                ));

        return mapper.toResponse(product);
    }

    @Transactional(readOnly = true)
    public ProductCommercialResponse getCatalogProductByCode(String productCode) {
        ProductCommercial product = findActiveCatalogProductByCode(productCode);
        return mapper.toResponse(product);
    }

    @Transactional
    public ProductCommercialResponse update(
            UUID id,
            UpdateProductCommercialRequest request
    ) {
        ProductCommercial product = findActiveProductById(id);
        Map<String, Object> before = snapshot(product);

        product.setBrand(request.brand());
        product.setCategoryId(request.categoryId());

        ProductCommercial saved = repository.save(product);
        recordAudit(
                "PRODUCT_COMMERCIAL_UPDATED",
                "ProductCommercial",
                saved.getId(),
                before,
                snapshot(saved)
        );

        return mapper.toResponse(saved);
    }

    @Transactional
    public ProductCommercialResponse activate(UUID id) {
        ProductCommercial product = findActiveProductById(id);
        Map<String, Object> before = snapshot(product);
        product.activate();

        ProductCommercial saved = repository.save(product);
        recordAudit("PRODUCT_COMMERCIAL_UPDATED", "ProductCommercial", saved.getId(), before, snapshot(saved));

        return mapper.toResponse(saved);
    }

    @Transactional
    public ProductCommercialResponse deactivate(UUID id) {
        ProductCommercial product = findActiveProductById(id);
        Map<String, Object> before = snapshot(product);
        product.deactivate();

        ProductCommercial saved = repository.save(product);
        recordAudit("PRODUCT_COMMERCIAL_UPDATED", "ProductCommercial", saved.getId(), before, snapshot(saved));

        return mapper.toResponse(saved);
    }

    @Transactional
    public void delete(UUID id) {
        ProductCommercial product = findActiveProductById(id);
        Map<String, Object> before = snapshot(product);
        product.softDelete();

        repository.save(product);
        recordAudit("PRODUCT_COMMERCIAL_DELETED", "ProductCommercial", product.getId(), before, snapshot(product));
    }

    private Map<String, Object> snapshot(ProductCommercial product) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", product.getId());
        data.put("productCode", product.getProductCode());
        data.put("brand", product.getBrand());
        data.put("categoryId", product.getCategoryId());
        data.put("status", product.getStatus());
        data.put("deletedAt", product.getDeletedAt());
        return data;
    }

    private void recordAudit(String action, String resourceType, UUID resourceId, Object before, Object after) {
        if (auditLogService != null) {
            auditLogService.recordAdminAction(action, resourceType, resourceId, before, after);
        }
    }

    private ProductCommercial findActiveProductById(UUID id) {
        return repository
                .findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.PRODUCT_NOT_FOUND,
                        "Product not found with id: " + id
                ));
    }

    private ProductCommercial findActiveCatalogProductById(UUID id) {
        ProductCommercial product = findActiveProductById(id);
        if (product.getStatus() != ProductCommercialStatus.ACTIVE) {
            throw new ResourceNotFoundException(
                    ErrorCode.PRODUCT_NOT_FOUND,
                    "Product not found with id: " + id
            );
        }
        return product;
    }

    private ProductCommercial findActiveCatalogProductByCode(String productCode) {
        ProductCommercial product = repository
                .findByProductCodeAndDeletedAtIsNull(productCode)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.PRODUCT_NOT_FOUND,
                        "Product not found with code: " + productCode
                ));
        if (product.getStatus() != ProductCommercialStatus.ACTIVE) {
            throw new ResourceNotFoundException(
                    ErrorCode.PRODUCT_NOT_FOUND,
                    "Product not found with code: " + productCode
            );
        }
        return product;
    }

    private PriceSummaryResponse resolveCurrentPrice(UUID productId) {
        return skuService.findPricedActiveSellableByProductId(productId)
                .stream()
                .min((left, right) -> skuService.getCurrentSellPrice(left).compareTo(skuService.getCurrentSellPrice(right)))
                .map(this::toPriceSummaryResponse)
                .orElse(null);
    }

    private SkuWithPriceResponse toSkuWithPriceResponse(Sku sku) {
        return skuMapper.toWithPriceResponse(sku, toPriceSummaryResponse(sku));
    }

    private PriceSummaryResponse toPriceSummaryResponse(Sku sku) {
        return skuMapper.toPriceSummaryResponse(
                sku,
                skuService.getCurrentSalePrice(sku),
                skuService.getCurrentSellPrice(sku)
        );
    }
}
