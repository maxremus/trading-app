package com.tradingapp.tradingapp.repositories;

import com.tradingapp.tradingapp.entities.CompanyProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CompanyProfileRepository extends JpaRepository<CompanyProfile, Long> {

    Optional<CompanyProfile> findTopByOrderByIdAsc();
}

