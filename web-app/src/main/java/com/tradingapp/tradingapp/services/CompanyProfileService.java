package com.tradingapp.tradingapp.services;

import com.tradingapp.tradingapp.entities.CompanyProfile;
import com.tradingapp.tradingapp.repositories.CompanyProfileRepository;
import com.tradingapp.tradingapp.web.dto.CompanyProfileDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class CompanyProfileService {

    private final CompanyProfileRepository repository;

    public CompanyProfileService(CompanyProfileRepository repository) {
        this.repository = repository;
    }

    public Optional<CompanyProfileDto> getProfile() {
        return repository.findTopByOrderByIdAsc().map(this::mapToDto);
    }

    public CompanyProfile requireProfile() {
        return repository.findTopByOrderByIdAsc()
                .orElseThrow(() -> new IllegalStateException("Добавете данни за фирмата преди издаване на фактури."));
    }

    @Transactional
    public CompanyProfile saveProfile(CompanyProfileDto dto) {
        CompanyProfile profile = repository.findTopByOrderByIdAsc().orElse(new CompanyProfile());
        profile.setCompanyName(dto.getCompanyName());
        profile.setBulstat(dto.getBulstat());
        profile.setVatNumber(dto.getVatNumber());
        profile.setAddress(dto.getAddress());
        return repository.save(profile);
    }

    private CompanyProfileDto mapToDto(CompanyProfile entity) {
        return CompanyProfileDto.builder()
                .id(entity.getId())
                .companyName(entity.getCompanyName())
                .bulstat(entity.getBulstat())
                .vatNumber(entity.getVatNumber())
                .address(entity.getAddress())
                .build();
    }
}

