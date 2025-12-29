package org.example.invoiceservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InvoiceDTO {

    private UUID id;

    private Long invoiceNumber;

    @NotNull(message = "Order ID is required")
    private UUID orderId;

    @NotBlank(message = "EIK cannot be blank")
    private String eik;

    @NotBlank(message = "Customer name cannot be blank")
    private String customerName;

    private String customerAddress;

    private String customerVatNumber;

    @NotBlank(message = "Seller name cannot be blank")
    private String sellerName;

    @NotBlank(message = "Seller BULSTAT cannot be blank")
    private String sellerBulstat;

    private String sellerVatNumber;

    private String sellerAddress;

    @NotNull(message = "Total amount is required")
    @Positive(message = "Total amount must be positive")
    private BigDecimal totalAmount;

    private LocalDateTime issuedOn;

    private List<InvoiceItemDTO> items;
}
