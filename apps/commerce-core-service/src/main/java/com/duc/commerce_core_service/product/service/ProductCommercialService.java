package com.duc.commerce_core_service.product.service;

import com.duc.commerce_core_service.common.exception.BusinessException;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.exception.ResourceNotFoundException;
import com.duc.commerce_core_service.product.dto.request.CreateProductCommercialRequest;
import com.duc.commerce_core_service.product.dto.request.ProductCommercialSearchRequest;
import com.duc.commerce_core_service.product.dto.request.UpdateProductCommercialRequest;
import com.duc.commerce_core_service.product.dto.response.ProductCommercialResponse;
import com.duc.commerce_core_service.product.entity.ProductCommercial;
import com.duc.commerce_core_service.product.mapper.ProductCommercialMapper;
import com.duc.commerce_core_service.product.repository.ProductCommercialRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class ProductCommercialService {

    private final ProductCommercialRepository repository;
    private final ProductCommercialMapper mapper;

    public ProductCommercialService(
            ProductCommercialRepository repository,
            ProductCommercialMapper mapper
    ) {
        this.repository = repository;
        this.mapper = mapper;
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
    public Page<ProductCommercialResponse> search(ProductCommercialSearchRequest request) {
        Pageable pageable = PageRequest.of(
                request.getPageOrDefault() - 1,
                request.getPageSizeOrDefault(),
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        Page<ProductCommercial> page;

        if (request.status() != null) {
            page = repository.findByStatusAndDeletedAtIsNull(request.status(), pageable);
        } else if (request.brand() != null && !request.brand().isBlank()) {
            page = repository.findByBrandContainingIgnoreCaseAndDeletedAtIsNull(
                    request.brand(),
                    pageable
            );
        } else if (request.keyword() != null && !request.keyword().isBlank()) {
            page = repository.findByProductCodeContainingIgnoreCaseAndDeletedAtIsNull(
                    request.keyword(),
                    pageable
            );
        } else {
            page = repository.findByDeletedAtIsNull(pageable);
        }

        return page.map(mapper::toResponse);
    }

    @Transactional
    public ProductCommercialResponse update(
            UUID id,
            UpdateProductCommercialRequest request
    ) {
        ProductCommercial product = findActiveProductById(id);

        product.setBrand(request.brand());
        product.setCategoryId(request.categoryId());

        ProductCommercial saved = repository.save(product);

        return mapper.toResponse(saved);
    }

    @Transactional
    public ProductCommercialResponse activate(UUID id) {
        ProductCommercial product = findActiveProductById(id);
        product.activate();

        ProductCommercial saved = repository.save(product);

        return mapper.toResponse(saved);
    }

    @Transactional
    public ProductCommercialResponse deactivate(UUID id) {
        ProductCommercial product = findActiveProductById(id);
        product.deactivate();

        ProductCommercial saved = repository.save(product);

        return mapper.toResponse(saved);
    }

    @Transactional
    public void delete(UUID id) {
        ProductCommercial product = findActiveProductById(id);
        product.softDelete();

        repository.save(product);
    }

    private ProductCommercial findActiveProductById(UUID id) {
        return repository
                .findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.PRODUCT_NOT_FOUND,
                        "Product not found with id: " + id
                ));
    }
}