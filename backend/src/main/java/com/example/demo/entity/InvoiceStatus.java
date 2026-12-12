package com.example.demo.entity;

/**
 * Trạng thái thanh toán của hóa đơn (suy diễn động từ payment_allocations, không lưu cột cứng trong bảng invoices).
 */
public enum InvoiceStatus {
    UNPAID,
    PARTIAL,
    PAID
}
