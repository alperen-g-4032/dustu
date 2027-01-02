package com.dustu.store.dto;

import com.dustu.store.entity.ApplicationStatus;
import com.dustu.store.entity.StoreApplication;
import java.time.Instant;

/** Vergi numarası içerir, yalnızca mağaza sahibine ve başvuruları gören yöneticiye döner. */
public record ApplicationResponse(
        long id, String taxNumber, ApplicationStatus status, String rejectionReason, Instant createdAt,
        Instant reviewedAt) {

    public static ApplicationResponse from(StoreApplication application) {
        return new ApplicationResponse(application.getId(), application.getTaxNumber(), application.getStatus(),
                application.getRejectionReason(), application.getCreatedAt(), application.getReviewedAt());
    }
}
