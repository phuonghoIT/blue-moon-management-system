package com.example.demo.service;

import java.util.List;
import com.example.dto.*;
import com.example.entity.*;
import com.example.exception.*;
import com.example.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class FeeConfigService {

    private final FeeConfigRepository feeConfigRepo;
    private final FeeConfigHistoryRepository historyRepo;
    private final Clock clock;

    public FeeConfigService(FeeConfigRepository feeConfigRepo, FeeConfigHistoryRepository historyRepo, Clock clock) {
        this.feeConfigRepo = feeConfigRepo;
        this.historyRepo = historyRepo;
        this.clock = clock;
    }

    public FeeConfigResponseDTO getCurrent() {
        LocalDateTime now = LocalDateTime.now(clock);
        FeeConfig current = feeConfigRepo.findFirstByAppliedFromLessThanEqualOrderByAppliedFromDescCreatedAtDescIdDesc(now)
                .orElseThrow(() -> new FeeConfigNotFoundException("Chưa có cấu hình nào đến hạn áp dụng"));

        return mapToResponse(current);
    }

    @Transactional
    public FeeConfigResponseDTO create(FeeConfigRequestDTO req, String username) {
        feeConfigRepo.lockForWrite(); // Chạy tuần tự

        FeeConfig latest = feeConfigRepo.findFirstByOrderByIdDesc().orElse(null);

        if (latest != null && latest.getServiceFee().equals(req.getServiceFee())
                && latest.getManagementFee().equals(req.getManagementFee())) {
            throw new FeeConfigUnchangedException("Đơn giá mới trùng với cấu hình hiện có, không có gì thay đổi");
        }

        LocalDateTime now = LocalDateTime.now(clock);
        LocalDateTime appliedFrom = now.toLocalDate().withDayOfMonth(1).plusMonths(1).atStartOfDay();

        FeeConfig newConfig = new FeeConfig(req.getServiceFee(), req.getManagementFee(), appliedFrom, now, username);
        newConfig = feeConfigRepo.save(newConfig);

        Integer oldService = latest != null ? latest.getServiceFee() : null;
        Integer oldManagement = latest != null ? latest.getManagementFee() : null;

        FeeConfigHistory history = new FeeConfigHistory(
                newConfig.getId(), oldService, req.getServiceFee(), oldManagement, req.getManagementFee(), now, username
        );
        historyRepo.save(history);

        return mapToResponse(newConfig);
    }

    public PageResponse<FeeConfigHistoryResponseDTO> getHistory(int page, int size) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "changedAt", "id"));
        Page<FeeConfigHistory> pageResult = historyRepo.findAll(pageRequest);

        // ASSUMPTION: Logic map sang DTO. (Mình dùng vòng lặp nội bộ để code gọn hơn).
        List<FeeConfigHistoryResponseDTO> dtoList = pageResult.getContent().stream().map(h ->
                new FeeConfigHistoryResponseDTO(h.getId(), h.getFeeConfigId(), h.getOldServiceFee(), h.getNewServiceFee(),
                        h.getOldManagementFee(), h.getNewManagementFee(), h.getChangedAt(), h.getChangedBy())
        ).toList();

        return new PageResponse<>(dtoList, page, size, pageResult.getTotalElements(), pageResult.getTotalPages());
    }

    private FeeConfigResponseDTO mapToResponse(FeeConfig fc) {
        return new FeeConfigResponseDTO(fc.getId(), fc.getServiceFee(), fc.getManagementFee(), fc.getAppliedFrom(), fc.getCreatedAt(), fc.getCreatedBy());
    }
}