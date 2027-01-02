package com.dustu.store.entity;

/** CLOSED yalnızca sahibinin hesabı silinince kullanılır ve geri dönüşü yoktur (K-04). */
public enum StoreStatus {
    PENDING, APPROVED, SUSPENDED, CLOSED
}
