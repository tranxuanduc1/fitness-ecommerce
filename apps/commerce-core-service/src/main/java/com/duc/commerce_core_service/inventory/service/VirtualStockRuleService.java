package com.duc.commerce_core_service.inventory.service;

import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.exception.ResourceNotFoundException;
import com.duc.commerce_core_service.inventory.dto.request.CreateVirtualStockRuleRequest;
import com.duc.commerce_core_service.inventory.dto.request.UpdateVirtualStockRuleRequest;
import com.duc.commerce_core_service.inventory.dto.request.VirtualStockRuleSearchRequest;
import com.duc.commerce_core_service.inventory.dto.response.VirtualStockRuleResponse;
import com.duc.commerce_core_service.inventory.entity.VirtualStockRule;
import com.duc.commerce_core_service.inventory.enums.VirtualStockRuleStatus;
import com.duc.commerce_core_service.inventory.mapper.VirtualStockRuleMapper;
import com.duc.commerce_core_service.inventory.repository.VirtualStockRuleRepository;
import com.duc.commerce_core_service.product.entity.Sku;
import com.duc.commerce_core_service.product.service.SkuService;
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
public class VirtualStockRuleService {

    private final VirtualStockRuleRepository repository;
    private final SkuService skuService;
    private final VirtualStockRuleMapper mapper;

    public VirtualStockRuleService(VirtualStockRuleRepository repository, SkuService skuService, VirtualStockRuleMapper mapper) {
        this.repository = repository;
        this.skuService = skuService;
        this.mapper = mapper;
    }

    @Transactional
    public VirtualStockRuleResponse create(CreateVirtualStockRuleRequest request) {
        Sku sku = skuService.findActiveById(request.skuId());
        return mapper.toResponse(repository.save(mapper.toEntity(request, sku)));
    }

    @Transactional
    public VirtualStockRule create(
            UUID skuId,
            String ruleName,
            Integer safetyStock,
            Integer campaignReservedStock,
            Integer maxSellableStock,
            OffsetDateTime startsAt,
            OffsetDateTime endsAt
    ) {
        Sku sku = skuService.findActiveById(skuId);

        VirtualStockRule rule = new VirtualStockRule();
        rule.setSku(sku);
        rule.setRuleName(ruleName);
        rule.setSafetyStock(defaultZero(safetyStock));
        rule.setCampaignReservedStock(defaultZero(campaignReservedStock));
        rule.setMaxSellableStock(maxSellableStock);
        rule.setStartsAt(startsAt);
        rule.setEndsAt(endsAt);
        rule.setStatus(VirtualStockRuleStatus.ACTIVE);
        return repository.save(rule);
    }

    @Transactional(readOnly = true)
    public VirtualStockRule getById(UUID id) {
        return findActiveById(id);
    }

    @Transactional(readOnly = true)
    public VirtualStockRuleResponse getResponseById(UUID id) {
        return mapper.toResponse(getById(id));
    }

    @Transactional(readOnly = true)
    public List<VirtualStockRule> listBySku(UUID skuId) {
        return repository.findBySkuIdAndDeletedAtIsNull(skuId);
    }

    @Transactional(readOnly = true)
    public List<VirtualStockRuleResponse> listResponseBySku(UUID skuId) {
        return listBySku(skuId).stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public Page<VirtualStockRule> search(UUID skuId, String ruleName, VirtualStockRuleStatus status, Integer page, Integer pageSize) {
        Pageable pageable = pageable(page, pageSize);

        if (skuId != null) {
            return repository.findBySkuIdAndDeletedAtIsNull(skuId, pageable);
        }

        if (status != null) {
            return repository.findByStatusAndDeletedAtIsNull(status, pageable);
        }

        if (ruleName != null && !ruleName.isBlank()) {
            return repository.findByRuleNameContainingIgnoreCaseAndDeletedAtIsNull(ruleName, pageable);
        }

        return repository.findByDeletedAtIsNull(pageable);
    }

    @Transactional(readOnly = true)
    public Page<VirtualStockRuleResponse> search(VirtualStockRuleSearchRequest request) {
        return search(request.skuId(), request.ruleName(), request.status(), request.page(), request.pageSize())
                .map(mapper::toResponse);
    }

    @Transactional
    public VirtualStockRuleResponse update(UUID id, UpdateVirtualStockRuleRequest request) {
        VirtualStockRule rule = findActiveById(id);
        Sku sku = skuService.findActiveById(request.skuId());
        mapper.updateEntity(rule, request, sku);
        return mapper.toResponse(repository.save(rule));
    }

    @Transactional(readOnly = true)
    public int getAdditionalReservedStock(UUID skuId) {
        OffsetDateTime now = OffsetDateTime.now();
        return repository.findBySkuIdAndDeletedAtIsNull(skuId)
                .stream()
                .filter(rule -> rule.getStatus() == VirtualStockRuleStatus.ACTIVE)
                .filter(rule -> rule.getStartsAt() == null || !rule.getStartsAt().isAfter(now))
                .filter(rule -> rule.getEndsAt() == null || rule.getEndsAt().isAfter(now))
                .mapToInt(rule -> defaultZero(rule.getSafetyStock()) + defaultZero(rule.getCampaignReservedStock()))
                .sum();
    }

    @Transactional
    public VirtualStockRule updateStatus(UUID id, VirtualStockRuleStatus status) {
        VirtualStockRule rule = findActiveById(id);
        rule.setStatus(status);
        return repository.save(rule);
    }

    @Transactional
    public VirtualStockRuleResponse updateStatusResponse(UUID id, VirtualStockRuleStatus status) {
        return mapper.toResponse(updateStatus(id, status));
    }

    @Transactional
    public void delete(UUID id) {
        VirtualStockRule rule = findActiveById(id);
        rule.setDeletedAt(OffsetDateTime.now());
        repository.save(rule);
    }

    private VirtualStockRule findActiveById(UUID id) {
        return repository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.VIRTUAL_STOCK_RULE_NOT_FOUND,
                        "Virtual stock rule not found with id: " + id
                ));
    }

    private int defaultZero(Integer value) {
        return value == null ? 0 : value;
    }

    private Pageable pageable(Integer page, Integer pageSize) {
        int safePage = page == null || page < 1 ? 0 : page - 1;
        int safeSize = pageSize == null || pageSize < 1 ? 20 : Math.min(pageSize, 100);
        return PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
    }
}
