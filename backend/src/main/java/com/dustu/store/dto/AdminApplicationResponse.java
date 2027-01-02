package com.dustu.store.dto;

import com.dustu.store.entity.ApplicationStatus;
import com.dustu.store.entity.StoreApplication;
import java.time.Instant;

public record AdminApplicationResponse(
        long id, String taxNumber, ApplicationStatus status, String rejectionReason, Instant createdAt,
        Instant reviewedAt, Long reviewedBy, AdminStoreResponse store) {

    public static AdminApplicationResponse from(StoreApplication application, String ownerName) {
        return new AdminApplicationResponse(application.getId(), application.getTaxNumber(), application.getStatus(),
                application.getRejectionReason(), application.getCreatedAt(), application.getReviewedAt(),
                application.getReviewedBy(), AdminStoreResponse.from(application.getStore(), ownerName));
    }
}
