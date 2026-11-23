package com.pugazhtex.model;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

public enum OrderStatus {
    PENDING,
    CONFIRMED,
    PROCESSING,
    READY_FOR_PICKUP,
    SHIPPED,
    DELIVERED,
    CANCELLED;

    public static Set<OrderStatus> getAllowedNextStatuses(OrderStatus current) {
        if (current == null) {
            return Collections.emptySet();
        }
        switch (current) {
            case PENDING:
                return EnumSet.of(CONFIRMED, CANCELLED);
            case CONFIRMED:
                return EnumSet.of(PROCESSING, CANCELLED);
            case PROCESSING:
                return EnumSet.of(READY_FOR_PICKUP, CANCELLED);
            case READY_FOR_PICKUP:
                return EnumSet.of(SHIPPED, CANCELLED);
            case SHIPPED:
                return EnumSet.of(DELIVERED, CANCELLED);
            case DELIVERED:
            case CANCELLED:
            default:
                return Collections.emptySet();
        }
    }

    public boolean canTransitionTo(OrderStatus target) {
        if (target == null) {
            return false;
        }
        return getAllowedNextStatuses(this).contains(target);
    }

    public boolean isTerminal() {
        return this == DELIVERED || this == CANCELLED;
    }
}
