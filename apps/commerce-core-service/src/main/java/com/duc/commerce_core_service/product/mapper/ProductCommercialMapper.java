package com.duc.commerce_core_service.product.mapper;

import com.duc.commerce_core_service.product.dto.request.CreateProductCommercialRequest;
import com.duc.commerce_core_service.product.dto.response.ProductCommercialResponse;
import com.duc.commerce_core_service.product.entity.ProductCommercial;
import com.duc.commerce_core_service.product.enums.ProductCommercialSource;
import com.duc.commerce_core_service.product.enums.ProductCommercialStatus;
import org.springframework.stereotype.Component;

@Component
public class ProductCommercialMapper {

    public ProductCommercial toEntity(CreateProductCommercialRequest request) {
        ProductCommercial product = new ProductCommercial();
        product.setProductCode(request.productCode());
        product.setBrand(request.brand());
        product.setCategoryId(request.categoryId());
        product.setStatus(ProductCommercialStatus.ACTIVE);
        product.setSource(ProductCommercialSource.MANUAL);
        return product;
    }

    public ProductCommercialResponse toResponse(ProductCommercial product) {
        return new ProductCommercialResponse(
                product.getId(),
                product.getProductCode(),
                product.getBrand(),
                product.getCategoryId(),
                product.getStatus(),
                product.getSource(),
                product.getExternalProductId(),
                product.getCreatedAt(),
                product.getUpdatedAt()
        );
    }
}