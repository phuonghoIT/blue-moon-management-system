package com.example.demo.service;

import com.example.demo.dto.CampaignRequestDTO;
import com.example.demo.dto.CampaignResponseDTO;
import com.example.demo.entity.Campaign;
import com.example.demo.entity.CampaignStatus;
import com.example.demo.repository.CampaignRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CampaignService {
    private final CampaignRepository campaignRepository;

    @Transactional
    public CampaignResponseDTO createCampaign(CampaignRequestDTO request) {
        if (request.getEndDate().isBefore(request.getStartDate())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Ngày kết thúc phải từ ngày bắt đầu trở đi");
        }

        Campaign campaign = Campaign.builder()
                .name(request.getName().trim())
                .description(request.getDescription())
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .suggestedAmount(request.getSuggestedAmount())
                .status(CampaignStatus.OPEN)
                .build();

        Campaign savedCampaign = campaignRepository.save(campaign);
        return toResponseDTO(savedCampaign);
    }

    @Transactional(readOnly = true)
    public CampaignResponseDTO getCampaign(Long id) {
        Campaign campaign = campaignRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Không tìm thấy đợt vận động với ID: " + id));
        return toResponseDTO(campaign);
    }

    @Transactional(readOnly = true)
    public List<CampaignResponseDTO> getCampaigns(CampaignStatus status) {
        List<Campaign> campaigns = status == null
                ? campaignRepository.findAll(Sort.by(Sort.Direction.DESC, "startDate"))
                : campaignRepository.findByStatusOrderByStartDateDesc(status);
        return campaigns.stream()
                .map(this::toResponseDTO)
                .toList();
    }

    @Transactional
    public CampaignResponseDTO updateCampaignStatus(Long id, CampaignStatus status) {
        if (status == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Trạng thái không được để trống");
        }

        Campaign campaign = campaignRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Không tìm thấy đợt vận động với ID: " + id));
        campaign.setStatus(status);
        return toResponseDTO(campaignRepository.save(campaign));
    }

    private CampaignResponseDTO toResponseDTO(Campaign campaign) {
        return CampaignResponseDTO.builder()
                .id(campaign.getId())
                .name(campaign.getName())
                .description(campaign.getDescription())
                .startDate(campaign.getStartDate())
                .endDate(campaign.getEndDate())
                .suggestedAmount(campaign.getSuggestedAmount())
                .status(campaign.getStatus())
                .build();
    }


    
}
