package com.duc.commerce_core_service.product.repository;

import com.duc.commerce_core_service.product.entity.ProductCommercial;
import com.duc.commerce_core_service.product.enums.ProductCommercialSource;
import com.duc.commerce_core_service.product.enums.ProductCommercialStatus;
import com.duc.commerce_core_service.support.PostgresContainerTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ProductCommercialRepositoryTest extends PostgresContainerTest {

    @Autowired
    private ProductCommercialRepository repository;

    @Test
    void existsByProductCodeAndDeletedAtIsNullIgnoresSoftDeletedProducts() {
        ProductCommercial active = saveProduct("KS-GM-G99", "Kingsport", ProductCommercialStatus.ACTIVE);
        ProductCommercial deleted = saveProduct("KS-GM-D99", "Kingsport", ProductCommercialStatus.ACTIVE);
        deleted.softDelete();
        repository.saveAndFlush(deleted);

        assertThat(repository.existsByProductCodeAndDeletedAtIsNull(active.getProductCode())).isTrue();
        assertThat(repository.existsByProductCodeAndDeletedAtIsNull(deleted.getProductCode())).isFalse();
    }

    @Test
    void findByIdAndProductCodeReturnOnlyNonDeletedProducts() {
        ProductCommercial active = saveProduct("KS-GM-G99", "Kingsport", ProductCommercialStatus.ACTIVE);
        ProductCommercial deleted = saveProduct("KS-GM-D99", "Kingsport", ProductCommercialStatus.ACTIVE);
        deleted.softDelete();
        repository.saveAndFlush(deleted);

        assertThat(repository.findByIdAndDeletedAtIsNull(active.getId())).contains(active);
        assertThat(repository.findByIdAndDeletedAtIsNull(deleted.getId())).isEmpty();
        assertThat(repository.findByProductCodeAndDeletedAtIsNull(active.getProductCode())).contains(active);
        assertThat(repository.findByProductCodeAndDeletedAtIsNull(deleted.getProductCode())).isEmpty();
    }

    @Test
    void findByDeletedAtIsNullReturnsOnlyActiveRows() {
        ProductCommercial active = saveProduct("KS-GM-G99", "Kingsport", ProductCommercialStatus.ACTIVE);
        ProductCommercial deleted = saveProduct("KS-GM-D99", "Kingsport", ProductCommercialStatus.ACTIVE);
        deleted.softDelete();
        repository.saveAndFlush(deleted);

        Page<ProductCommercial> result = repository.findByDeletedAtIsNull(PageRequest.of(0, 10));

        assertThat(result.getContent()).containsExactly(active);
    }

    @Test
    void findByStatusAndDeletedAtIsNullFiltersByStatusAndSoftDelete() {
        ProductCommercial active = saveProduct("KS-GM-G99", "Kingsport", ProductCommercialStatus.ACTIVE);
        saveProduct("KS-GM-I99", "Kingsport", ProductCommercialStatus.INACTIVE);
        ProductCommercial deleted = saveProduct("KS-GM-D99", "Kingsport", ProductCommercialStatus.ACTIVE);
        deleted.softDelete();
        repository.saveAndFlush(deleted);

        Page<ProductCommercial> result = repository.findByStatusAndDeletedAtIsNull(
                ProductCommercialStatus.ACTIVE,
                PageRequest.of(0, 10)
        );

        assertThat(result.getContent()).containsExactly(active);
    }

    @Test
    void findByBrandContainingIgnoreCaseAndDeletedAtIsNullFiltersByBrand() {
        ProductCommercial matching = saveProduct("KS-GM-G99", "KingSport", ProductCommercialStatus.ACTIVE);
        saveProduct("EL-GM-G99", "Elipsport", ProductCommercialStatus.ACTIVE);
        ProductCommercial deleted = saveProduct("KS-GM-D99", "Kingsport", ProductCommercialStatus.ACTIVE);
        deleted.softDelete();
        repository.saveAndFlush(deleted);

        Page<ProductCommercial> result = repository.findByBrandContainingIgnoreCaseAndDeletedAtIsNull(
                "kings",
                PageRequest.of(0, 10)
        );

        assertThat(result.getContent()).containsExactly(matching);
    }

    @Test
    void findByProductCodeContainingIgnoreCaseAndDeletedAtIsNullFiltersByProductCode() {
        ProductCommercial matching = saveProduct("KS-GM-G99", "Kingsport", ProductCommercialStatus.ACTIVE);
        saveProduct("EL-GM-G99", "Elipsport", ProductCommercialStatus.ACTIVE);
        ProductCommercial deleted = saveProduct("KS-GM-D99", "Kingsport", ProductCommercialStatus.ACTIVE);
        deleted.softDelete();
        repository.saveAndFlush(deleted);

        Page<ProductCommercial> result = repository.findByProductCodeContainingIgnoreCaseAndDeletedAtIsNull(
                "ks-gm",
                PageRequest.of(0, 10)
        );

        assertThat(result.getContent()).containsExactly(matching);
    }

    @Test
    void searchAppliesStatusBrandKeywordCategoryAndSoftDeleteTogether() {
        UUID categoryId = UUID.randomUUID();
        ProductCommercial matching = saveProduct(
                "PUMA-02",
                "Puma",
                categoryId,
                ProductCommercialStatus.ACTIVE
        );
        saveProduct("PUMA-03", "Puma", categoryId, ProductCommercialStatus.ACTIVE);
        saveProduct("PUMA-02-INACTIVE", "Puma", categoryId, ProductCommercialStatus.INACTIVE);
        saveProduct("NIKE-02", "Nike", categoryId, ProductCommercialStatus.ACTIVE);
        saveProduct("PUMA-02-OTHER-CATEGORY", "Puma", UUID.randomUUID(), ProductCommercialStatus.ACTIVE);

        ProductCommercial deleted = saveProduct(
                "PUMA-02-DELETED",
                "Puma",
                categoryId,
                ProductCommercialStatus.ACTIVE
        );
        deleted.softDelete();
        repository.saveAndFlush(deleted);

        Page<ProductCommercial> result = repository.search(
                "02",
                "puma",
                categoryId,
                ProductCommercialStatus.ACTIVE,
                PageRequest.of(0, 10)
        );

        assertThat(result.getContent()).containsExactly(matching);
    }

    private ProductCommercial saveProduct(
            String productCode,
            String brand,
            ProductCommercialStatus status
    ) {
        return saveProduct(productCode, brand, null, status);
    }

    private ProductCommercial saveProduct(
            String productCode,
            String brand,
            UUID categoryId,
            ProductCommercialStatus status
    ) {
        ProductCommercial product = new ProductCommercial();
        product.setProductCode(productCode);
        product.setBrand(brand);
        product.setCategoryId(categoryId);
        product.setStatus(status);
        product.setSource(ProductCommercialSource.MANUAL);
        return repository.saveAndFlush(product);
    }
}
