package com.example.demo.service;

import com.example.demo.dto.ContributionRequestDTO;
import com.example.demo.dto.ContributionResponseDTO;
import com.example.demo.entity.Apartment;
import com.example.demo.entity.Campaign;
import com.example.demo.entity.CampaignStatus;
import com.example.demo.entity.Contribution;
import com.example.demo.entity.ContributionStatus;
import com.example.demo.repository.ApartmentRepository;
import com.example.demo.repository.CampaignRepository;
import com.example.demo.repository.ContributionRepository;
import com.example.demo.repository.ResidentRepository;
import com.example.demo.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ContributionService {

    private final ContributionRepository contributionRepository;
    private final CampaignRepository campaignRepository;
    private final ApartmentRepository apartmentRepository;
    private final ResidentRepository residentRepository;
    private final UserRepository userRepository;

    @Transactional
    public ContributionResponseDTO createContribution(ContributionRequestDTO request) {
        Campaign campaign = campaignRepository.findById(request.getCampaignId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Không tìm thấy đợt vận động với ID: " + request.getCampaignId()));

        LocalDate today = LocalDate.now();
        if (campaign.getStatus() != CampaignStatus.OPEN
                || today.isBefore(campaign.getStartDate())
                || today.isAfter(campaign.getEndDate())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Đợt vận động hiện không nhận đóng góp");
        }

        Apartment apartment = apartmentRepository.findById(request.getApartmentId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Không tìm thấy căn hộ với ID: " + request.getApartmentId()));

        Contribution contribution = Contribution.builder()
                .campaign(campaign)
                .apartment(apartment)
                .amount(request.getAmount())
                .status(ContributionStatus.PENDING)
                .build();

        return toResponseDTO(contributionRepository.save(contribution));
    }

    @Transactional(readOnly = true)
    public List<ContributionResponseDTO> getContributions(Long campaignId, Long apartmentId) {
        List<Contribution> contributions;
        if (campaignId != null && apartmentId != null) {
            contributions = contributionRepository
                    .findByCampaign_IdAndApartment_IdOrderByCreatedAtDesc(campaignId, apartmentId);
        } else if (campaignId != null) {
            contributions = contributionRepository.findByCampaign_IdOrderByCreatedAtDesc(campaignId);
        } else if (apartmentId != null) {
            contributions = contributionRepository.findByApartment_IdOrderByCreatedAtDesc(apartmentId);
        } else {
            contributions = contributionRepository.findAllByOrderByCreatedAtDesc();
        }
        return contributions.stream().map(this::toResponseDTO).toList();
    }

        @Transactional(readOnly = true)
        public List<ContributionResponseDTO> getMyContributions(String username) {
        var user = userRepository.findByUsername(username)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.UNAUTHORIZED, "Tài khoản không hợp lệ"));
        if (user.getPerson() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                "Tài khoản chưa được liên kết với hồ sơ cư dân");
        }
        List<Long> apartmentIds = residentRepository
            .findByPerson_IdAndValidToIsNullAndResidenceStatusNot(
                user.getPerson().getId(), com.example.demo.entity.ResidenceStatus.MOVED_OUT)
            .stream()
            .map(residency -> residency.getApartment().getId())
            .distinct()
            .toList();
        if (apartmentIds.isEmpty()) {
            return List.of();
        }
        return contributionRepository.findByApartment_IdInOrderByCreatedAtDesc(apartmentIds)
            .stream()
            .map(this::toResponseDTO)
            .toList();
        }

    @Transactional(readOnly = true)
    public ContributionResponseDTO getContribution(Long id) {
        Contribution contribution = contributionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Không tìm thấy khoản đóng góp với ID: " + id));
        return toResponseDTO(contribution);
    }

    @Transactional
    public ContributionResponseDTO updateContributionStatus(Long id, ContributionStatus status) {
        if (status == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Trạng thái không được để trống");
        }

        Contribution contribution = contributionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Không tìm thấy khoản đóng góp với ID: " + id));

        if (!isAllowedTransition(contribution.getStatus(), status)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Không thể chuyển trạng thái từ " + contribution.getStatus() + " sang " + status);
        }

        contribution.setStatus(status);
        return toResponseDTO(contributionRepository.save(contribution));
    }

    private boolean isAllowedTransition(ContributionStatus current, ContributionStatus next) {
        if (current == next) {
            return true;
        }
        return switch (current) {
            case PENDING -> next == ContributionStatus.PARTIAL
                    || next == ContributionStatus.PAID
                    || next == ContributionStatus.CANCELLED;
            case PARTIAL -> next == ContributionStatus.PAID
                    || next == ContributionStatus.CANCELLED;
            case PAID, CANCELLED -> false;
        };
    }

    private ContributionResponseDTO toResponseDTO(Contribution contribution) {
        return ContributionResponseDTO.builder()
                .id(contribution.getId())
                .campaignId(contribution.getCampaign().getId())
                .apartmentId(contribution.getApartment().getId())
                .amount(contribution.getAmount())
                .status(contribution.getStatus())
                .createdAt(contribution.getCreatedAt())
                .build();
    }
}