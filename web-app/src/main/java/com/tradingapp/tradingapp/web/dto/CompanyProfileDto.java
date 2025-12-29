package com.tradingapp.tradingapp.web.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CompanyProfileDto {

    private Long id;

    @NotBlank(message = "Името на фирмата е задължително")
    private String companyName;

    @NotBlank(message = "Булстат е задължителен")
    private String bulstat;

    private String vatNumber;

    private String address;
}

