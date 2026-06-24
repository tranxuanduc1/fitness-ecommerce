package com.duc.commerce_core_service.promotion.service;

import com.duc.commerce_core_service.audit.service.AuditLogService;
import com.duc.commerce_core_service.common.exception.BusinessException;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.exception.ResourceNotFoundException;
import com.duc.commerce_core_service.cart.entity.CartItem;
import com.duc.commerce_core_service.product.entity.ProductCommercial;
import com.duc.commerce_core_service.product.entity.Sku;
import com.duc.commerce_core_service.promotion.dto.CouponEvaluationResult;
import com.duc.commerce_core_service.promotion.dto.request.CouponSearchRequest;
import com.duc.commerce_core_service.promotion.dto.request.CreateCouponRequest;
import com.duc.commerce_core_service.promotion.dto.request.UpdateCouponRequest;
import com.duc.commerce_core_service.promotion.dto.response.CouponResponse;
import com.duc.commerce_core_service.promotion.entity.Coupon;
import com.duc.commerce_core_service.promotion.entity.Promotion;
import com.duc.commerce_core_service.promotion.entity.PromotionTarget;
import com.duc.commerce_core_service.promotion.enums.CouponStatus;
import com.duc.commerce_core_service.promotion.enums.DiscountType;
import com.duc.commerce_core_service.promotion.enums.PromotionStatus;
import com.duc.commerce_core_service.promotion.enums.PromotionTargetScope;
import com.duc.commerce_core_service.promotion.mapper.CouponMapper;
import com.duc.commerce_core_service.promotion.repository.CouponRepository;
import com.duc.commerce_core_service.promotion.repository.CouponUsageRepository;
import com.duc.commerce_core_service.promotion.repository.PromotionTargetRepository;
import com.duc.commerce_core_service.common.pagination.PaginationHelper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class CouponService {

    private final CouponRepository repository;
    private final CouponUsageRepository usageRepository;
    private final PromotionTargetRepository targetRepository;
    private final PromotionService promotionService;
    private final CouponMapper mapper;
    private final PaginationHelper paginationHelper;
    private final AuditLogService auditLogService;

    @Autowired
    public CouponService(
            CouponRepository repository,
            CouponUsageRepository usageRepository,
            PromotionTargetRepository targetRepository,
            PromotionService promotionService,
            CouponMapper mapper,
            PaginationHelper paginationHelper,
            AuditLogService auditLogService
    ) {
        this.paginationHelper = paginationHelper;
        this.repository = repository;
        this.usageRepository = usageRepository;
        this.targetRepository = targetRepository;
        this.promotionService = promotionService;
        this.mapper = mapper;
        this.auditLogService = auditLogService;
    }

    public CouponService(
            CouponRepository repository,
            CouponUsageRepository usageRepository,
            PromotionTargetRepository targetRepository,
            PromotionService promotionService,
            CouponMapper mapper,
            PaginationHelper paginationHelper
    ) {
        this(repository, usageRepository, targetRepository, promotionService, mapper, paginationHelper, null);
    }

    @Transactional
    public CouponResponse create(CreateCouponRequest request) {
        if (repository.existsByCouponCodeAndDeletedAtIsNull(request.couponCode())) {
            throw new BusinessException(ErrorCode.COUPON_ALREADY_EXISTS, "Coupon code already exists: " + request.couponCode());
        }
        Promotion promotion = request.promotionId() == null ? null : promotionService.findActiveById(request.promotionId());
        Coupon saved = repository.save(mapper.toEntity(request, promotion));
        recordAudit("COUPON_CREATED", "Coupon", saved.getId(), null, snapshot(saved));
        return mapper.toResponse(saved);
    }

    @Transactional
    public Coupon create(
            UUID promotionId,
            String couponCode,
            Integer totalQuota,
            Integer perCustomerLimit,
            OffsetDateTime startsAt,
            OffsetDateTime endsAt
    ) {
        if (repository.existsByCouponCodeAndDeletedAtIsNull(couponCode)) {
            throw new BusinessException(ErrorCode.COUPON_ALREADY_EXISTS, "Coupon code already exists: " + couponCode);
        }

        Promotion promotion = promotionId == null ? null : promotionService.findActiveById(promotionId);
        Coupon coupon = new Coupon();
        coupon.setPromotion(promotion);
        coupon.setCouponCode(couponCode);
        coupon.setTotalQuota(totalQuota);
        coupon.setPerCustomerLimit(perCustomerLimit);
        coupon.setStartsAt(startsAt == null ? OffsetDateTime.now() : startsAt);
        coupon.setEndsAt(endsAt);
        coupon.setStatus(CouponStatus.ACTIVE);
        return repository.save(coupon);
    }

    @Transactional(readOnly = true)
    public Coupon getById(UUID id) {
        return findActiveById(id);
    }

    @Transactional(readOnly = true)
    public CouponResponse getResponseById(UUID id) {
        return mapper.toResponse(getById(id));
    }

    @Transactional(readOnly = true)
    public Coupon getByCode(String couponCode) {
        return repository.findByCouponCodeAndDeletedAtIsNull(couponCode)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.COUPON_NOT_FOUND,
                        "Coupon not found with code: " + couponCode
                ));
    }

    @Transactional(readOnly = true)
    public CouponResponse getResponseByCode(String couponCode) {
        return mapper.toResponse(getByCode(couponCode));
    }

    @Transactional(readOnly = true)
    public List<Coupon> listByPromotion(UUID promotionId) {
        return repository.findByPromotionIdAndDeletedAtIsNull(promotionId);
    }

    @Transactional(readOnly = true)
    public List<CouponResponse> listResponseByPromotion(UUID promotionId) {
        return listByPromotion(promotionId).stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public Page<Coupon> search(UUID promotionId, CouponStatus status, Integer page, Integer pageSize) {
        Pageable pageable = pageable(page, pageSize);

        return repository.search(promotionId, status, pageable);
    }

    @Transactional(readOnly = true)
    public Page<CouponResponse> search(CouponSearchRequest request) {
        return search(request.promotionId(), request.status(), request.page(), request.pageSize()).map(mapper::toResponse);
    }

    @Transactional
    public CouponResponse update(UUID id, UpdateCouponRequest request) {
        Coupon coupon = findActiveById(id);
        Map<String, Object> before = snapshot(coupon);
        Promotion promotion = request.promotionId() == null ? null : promotionService.findActiveById(request.promotionId());
        mapper.updateEntity(coupon, request, promotion);
        Coupon saved = repository.save(coupon);
        recordAudit("COUPON_UPDATED", "Coupon", saved.getId(), before, snapshot(saved));
        return mapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public Coupon validateUsable(String couponCode, UUID customerId) {
        Coupon coupon = getByCode(couponCode);
        validateCoupon(coupon, couponCode, customerId, OffsetDateTime.now());
        return coupon;
    }

    @Transactional(readOnly = true)
    public CouponEvaluationResult evaluateForCart(String couponCode, UUID customerId, List<CartItem> items) {
        Coupon coupon = getByCode(couponCode);
        OffsetDateTime now = OffsetDateTime.now();
        validateCoupon(coupon, couponCode, customerId, now);

        Promotion promotion = coupon.getPromotion();
        validatePromotion(promotion, couponCode, now);

        BigDecimal grossSubtotal = calculateGrossSubtotal(items);
        BigDecimal minOrderAmount = promotion.getMinOrderAmount();
        if (minOrderAmount != null && grossSubtotal.compareTo(minOrderAmount) < 0) {
            throw new BusinessException(ErrorCode.INVALID_COUPON, "Cart subtotal does not meet promotion minimum order amount: " + couponCode);
        }

        BigDecimal eligibleSubtotal = calculateEligibleSubtotal(promotion, items);
        if (eligibleSubtotal.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(ErrorCode.INVALID_COUPON, "Coupon does not apply to any item in cart: " + couponCode);
        }

        BigDecimal discountAmount = calculateDiscountAmount(promotion, eligibleSubtotal);
        return new CouponEvaluationResult(coupon, eligibleSubtotal, discountAmount);
    }

    private void validateCoupon(Coupon coupon, String couponCode, UUID customerId, OffsetDateTime now) {
        OffsetDateTime startsAt = coupon.getStartsAt();

        if (coupon.getStatus() != CouponStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.INVALID_COUPON, "Coupon is not active: " + couponCode);
        }

        if ((startsAt != null && startsAt.isAfter(now)) || (coupon.getEndsAt() != null && !coupon.getEndsAt().isAfter(now))) {
            throw new BusinessException(ErrorCode.INVALID_COUPON, "Coupon is outside its usable date range: " + couponCode);
        }

        if (coupon.getTotalQuota() != null && coupon.getUsedCount() >= coupon.getTotalQuota()) {
            throw new BusinessException(ErrorCode.INVALID_COUPON, "Coupon quota has been exhausted: " + couponCode);
        }

        if (customerId != null && coupon.getPerCustomerLimit() != null
                && usageRepository.countByCouponIdAndCustomerId(coupon.getId(), customerId) >= coupon.getPerCustomerLimit()) {
            throw new BusinessException(ErrorCode.INVALID_COUPON, "Coupon customer limit has been reached: " + couponCode);
        }
    }

    private void validatePromotion(Promotion promotion, String couponCode, OffsetDateTime now) {
        if (promotion == null || promotion.getDeletedAt() != null) {
            throw new BusinessException(ErrorCode.INVALID_COUPON, "Coupon is not linked to an active promotion: " + couponCode);
        }

        if (promotion.getStatus() != PromotionStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.INVALID_COUPON, "Coupon promotion is not active: " + couponCode);
        }

        OffsetDateTime startsAt = promotion.getStartsAt();
        if ((startsAt != null && startsAt.isAfter(now)) || (promotion.getEndsAt() != null && !promotion.getEndsAt().isAfter(now))) {
            throw new BusinessException(ErrorCode.INVALID_COUPON, "Coupon promotion is outside its usable date range: " + couponCode);
        }
    }

    private BigDecimal calculateGrossSubtotal(List<CartItem> items) {
        return items.stream()
                .map(this::calculateGrossLineAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal calculateEligibleSubtotal(Promotion promotion, List<CartItem> items) {
        List<PromotionTarget> targets = targetRepository.findByPromotionId(promotion.getId());
        if (targets.isEmpty() || targets.stream().anyMatch(target -> target.getTargetScope() == PromotionTargetScope.CART)) {
            return calculateGrossSubtotal(items);
        }

        Set<UUID> skuTargets = targetsByScope(targets, PromotionTargetScope.SKU);
        Set<UUID> productTargets = targetsByScope(targets, PromotionTargetScope.PRODUCT);
        Set<UUID> categoryTargets = targetsByScope(targets, PromotionTargetScope.CATEGORY);

        return items.stream()
                .filter(item -> appliesToItem(item, skuTargets, productTargets, categoryTargets))
                .map(this::calculateGrossLineAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private boolean appliesToItem(CartItem item, Set<UUID> skuTargets, Set<UUID> productTargets, Set<UUID> categoryTargets) {
        Sku sku = item.getSku();
        ProductCommercial product = sku == null ? null : sku.getProduct();
        UUID skuId = sku == null ? null : sku.getId();
        UUID productId = product == null ? null : product.getId();
        UUID categoryId = product == null ? null : product.getCategoryId();

        return skuTargets.contains(skuId)
                || productTargets.contains(productId)
                || categoryTargets.contains(categoryId);
    }

    private Set<UUID> targetsByScope(List<PromotionTarget> targets, PromotionTargetScope scope) {
        return targets.stream()
                .filter(target -> target.getTargetScope() == scope)
                .map(PromotionTarget::getTargetId)
                .filter(targetId -> targetId != null)
                .collect(Collectors.toSet());
    }

    private BigDecimal calculateGrossLineAmount(CartItem item) {
        return item.getLineTotal() == null ? BigDecimal.ZERO : item.getLineTotal();
    }

    private BigDecimal calculateDiscountAmount(Promotion promotion, BigDecimal eligibleSubtotal) {
        BigDecimal discountAmount;
        if (promotion.getDiscountType() == DiscountType.PERCENTAGE) {
            discountAmount = eligibleSubtotal
                    .multiply(promotion.getDiscountValue())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        } else {
            discountAmount = promotion.getDiscountValue();
        }

        BigDecimal maxDiscountAmount = promotion.getMaxDiscountAmount();
        if (maxDiscountAmount != null) {
            discountAmount = discountAmount.min(maxDiscountAmount);
        }

        return discountAmount
                .min(eligibleSubtotal)
                .max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);
    }

    @Transactional
    public Coupon increaseUsedCount(UUID id) {
        Coupon coupon = findActiveById(id);
        Map<String, Object> before = snapshot(coupon);
        coupon.setUsedCount(coupon.getUsedCount() + 1);
        if (coupon.getTotalQuota() != null && coupon.getUsedCount() >= coupon.getTotalQuota()) {
            transitionStatus(coupon, CouponStatus.EXHAUSTED);
        }
        Coupon saved = repository.save(coupon);
        recordAudit("COUPON_UPDATED", "Coupon", saved.getId(), before, snapshot(saved));
        return saved;
    }

    @Transactional
    public CouponResponse increaseUsedCountResponse(UUID id) {
        return mapper.toResponse(increaseUsedCount(id));
    }

    @Transactional
    public Coupon updateStatus(UUID id, CouponStatus status) {
        Coupon coupon = findActiveById(id);
        Map<String, Object> before = snapshot(coupon);
        transitionStatus(coupon, status);
        Coupon saved = repository.save(coupon);
        recordAudit("COUPON_UPDATED", "Coupon", saved.getId(), before, snapshot(saved));
        return saved;
    }

    @Transactional
    public CouponResponse updateStatusResponse(UUID id, CouponStatus status) {
        return mapper.toResponse(updateStatus(id, status));
    }

    @Transactional
    public void delete(UUID id) {
        Coupon coupon = findActiveById(id);
        Map<String, Object> before = snapshot(coupon);
        coupon.setDeletedAt(OffsetDateTime.now());
        repository.save(coupon);
        recordAudit("COUPON_DELETED", "Coupon", coupon.getId(), before, snapshot(coupon));
    }

    private Map<String, Object> snapshot(Coupon coupon) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", coupon.getId());
        data.put("couponCode", coupon.getCouponCode());
        data.put("promotionId", coupon.getPromotion() == null ? null : coupon.getPromotion().getId());
        data.put("totalQuota", coupon.getTotalQuota());
        data.put("usedCount", coupon.getUsedCount());
        data.put("perCustomerLimit", coupon.getPerCustomerLimit());
        data.put("startsAt", coupon.getStartsAt());
        data.put("endsAt", coupon.getEndsAt());
        data.put("status", coupon.getStatus());
        data.put("deletedAt", coupon.getDeletedAt());
        return data;
    }

    private void recordAudit(String action, String resourceType, UUID resourceId, Object before, Object after) {
        if (auditLogService != null) {
            auditLogService.recordAdminAction(action, resourceType, resourceId, before, after);
        }
    }

    Coupon findActiveById(UUID id) {
        return repository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.COUPON_NOT_FOUND,
                        "Coupon not found with id: " + id
                ));
    }

    private Pageable pageable(Integer page, Integer pageSize) {
        return paginationHelper.pageable(page, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    private void transitionStatus(Coupon coupon, CouponStatus target) {
        coupon.getStatus().ensureCanTransitionTo(target, "coupon " + coupon.getId());
        coupon.setStatus(target);
    }
}
