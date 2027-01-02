package com.dustu.store.entity;

import com.dustu.common.entity.UpdatableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

/** Mağazanın bir başvurusu. Yeniden başvuruda yenisi açılır, eskisi geçmiş olarak kalır (G-15). */
@Entity
@Table(name = "store_applications")
public class StoreApplication extends UpdatableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "store_id", nullable = false, updatable = false)
    private Store store;

    @Column(nullable = false, updatable = false)
    private String taxNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ApplicationStatus status = ApplicationStatus.PENDING;

    private String rejectionReason;

    private Long reviewedBy;

    private Instant reviewedAt;

    protected StoreApplication() {
    }

    public StoreApplication(Store store, String taxNumber) {
        this.store = store;
        this.taxNumber = taxNumber;
    }

    public void approve(long adminId, Instant at) {
        review(ApplicationStatus.APPROVED, adminId, at);
    }

    public void reject(long adminId, Instant at, String reason) {
        review(ApplicationStatus.REJECTED, adminId, at);
        this.rejectionReason = reason;
    }

    private void review(ApplicationStatus decision, long adminId, Instant at) {
        this.status = decision;
        this.reviewedBy = adminId;
        this.reviewedAt = at;
    }

    public Store getStore() {
        return store;
    }

    public String getTaxNumber() {
        return taxNumber;
    }

    public ApplicationStatus getStatus() {
        return status;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public Long getReviewedBy() {
        return reviewedBy;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }
}
