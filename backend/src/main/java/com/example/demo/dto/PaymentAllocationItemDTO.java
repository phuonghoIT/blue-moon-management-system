package com.example.demo.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentAllocationItemDTO {

    private Long invoiceId;

    private Long contributionId;

    private Long campaignId;

    @NotNull(message = "Số tiền thu không được để trống")
    @DecimalMin(value = "0.01", message = "Số tiền thu phải lớn hơn 0")
    @Digits(integer = 12, fraction = 2, message = "Số tiền thu không hợp lệ (tối đa 12 chữ số nguyên, 2 chữ số thập phân)")
    private BigDecimal amount;

    @AssertTrue(message = "Mỗi khoản thu chỉ được chọn đúng một trong invoiceId, contributionId hoặc campaignId")
    public boolean isSingleTargetSelected() {
        int selectedCount = (invoiceId != null ? 1 : 0)
                + (contributionId != null ? 1 : 0)
                + (campaignId != null ? 1 : 0);
        return selectedCount == 1;
    }
}
