package com.example.demo.repository;

import com.example.demo.entity.FeeRate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface FeeRateRepository extends JpaRepository<FeeRate, Long> {

    /**
     * Đơn giá đang có hiệu lực tại ngày {@code date} của các loại phí trong {@code codes}
     * (dùng cho GET /current). Bình thường mỗi loại phí chỉ có tối đa một dòng; sắp xếp theo
     * effectiveFrom giảm dần để phía gọi lấy dòng đầu tiên của mỗi loại nếu dữ liệu lỡ chồng lấn.
     */
    @Query("""
            select r from FeeRate r
            join fetch r.feeType t
            where t.code in :codes
              and r.effectiveFrom <= :date
              and (r.effectiveTo is null or r.effectiveTo >= :date)
            order by t.code asc, r.effectiveFrom desc
            """)
    List<FeeRate> findEffectiveRatesOn(@Param("codes") Collection<String> codes,
                                       @Param("date") LocalDate date);

    /**
     * Các khoảng đang mở (effectiveTo is null) của một loại phí, mới nhất trước.
     * Dùng khi lưu mức phí mới: kiểm tra trùng giá trị, đóng khoảng cũ hoặc cập nhật bản chờ hiệu lực.
     */
    @Query("""
            select r from FeeRate r
            join fetch r.feeType t
            where t.code = :code
              and r.effectiveTo is null
            order by r.effectiveFrom desc
            """)
    List<FeeRate> findOpenRates(@Param("code") String code);

    default Optional<FeeRate> findOpenRate(String code) {
        return findOpenRates(code).stream().findFirst();
    }

    /**
     * Khóa advisory theo transaction để các lần lưu biểu phí chạy tuần tự, kể cả khi bảng còn rỗng.
     * Phải gọi đầu tiên trong hàm tạo mới, trước khi đọc bất cứ dữ liệu nào.
     * Khóa tự nhả khi transaction commit hoặc rollback.
     * MANDATORY: gọi ngoài transaction sẽ báo lỗi ngay, vì khi đó khóa nhả liền sau câu lệnh và vô nghĩa.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    @Query(value = "select 1 from pg_advisory_xact_lock(hashtext('fee_rates'))", nativeQuery = true)
    Integer lockForWrite();
}
