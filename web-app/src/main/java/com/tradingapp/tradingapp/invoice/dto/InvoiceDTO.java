package com.tradingapp.tradingapp.invoice.dto;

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
    private UUID orderId;
    private String eik;
    private String customerName;
    private String customerAddress;
    private String customerVatNumber;
    private String sellerName;
    private String sellerBulstat;
    private String sellerVatNumber;
    private String sellerAddress;
    private BigDecimal totalAmount;
    private LocalDateTime issuedOn;
    private List<InvoiceItemDTO> items;
}
