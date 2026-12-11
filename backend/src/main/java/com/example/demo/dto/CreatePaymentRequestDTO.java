package com.example.demo.dto;

import com.example.demo.entity.PaymentMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreatePaymentRequestDTO {

    @NotNull(message = "Mã căn hộ không được để trống")
    private Long apartmentId;

    @NotNull(message = "Hình thức thanh toán không được để trống")
    private PaymentMethod paymentMethod;

    @Size(max = 100, message = "Tên người nộp tối đa 100 ký tự")
    private String payerName;

    @Size(max = 500, message = "Ghi chú tối đa 500 ký tự")
    private String note;

    @NotEmpty(message = "Danh sách khoản thu không được để trống")
    @Valid
    private List<PaymentAllocationItemDTO> items;
}
