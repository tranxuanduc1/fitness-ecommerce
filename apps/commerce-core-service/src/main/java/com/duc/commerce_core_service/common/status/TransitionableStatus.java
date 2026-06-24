package com.duc.commerce_core_service.common.status;

import com.duc.commerce_core_service.common.exception.BusinessException;
import com.duc.commerce_core_service.common.exception.ErrorCode;

import java.util.Set;

public interface TransitionableStatus<T extends Enum<T>> {

    Set<T> allowedTransitions();

    default boolean canTransitionTo(T target) {
        return target != null && allowedTransitions().contains(target);
    }

    default void ensureCanTransitionTo(T target, String entityName) {
        if (!canTransitionTo(target)) {
            throw new BusinessException(
                    ErrorCode.INVALID_STATUS_TRANSITION,
                    "Invalid status transition for " + entityName + ": " + this + " -> " + target
            );
        }
    }
}
