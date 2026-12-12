package com.example.demo.entity;

/**
 * Trạng thái giao dịch thu tiền. Không cho phép xóa vật lý sau khi đã ghi nhận.
 */
public enum PaymentStatus {
    CONFIRMED,
    CANCELLED
}
