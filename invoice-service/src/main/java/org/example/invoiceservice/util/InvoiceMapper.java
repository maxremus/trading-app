package org.example.invoiceservice.util;

import org.example.invoiceservice.dto.InvoiceDTO;
import org.example.invoiceservice.dto.InvoiceItemDTO;
import org.example.invoiceservice.entity.Invoice;
import org.example.invoiceservice.entity.InvoiceItem;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class InvoiceMapper {

    public Invoice toEntity(InvoiceDTO dto) {

        if (dto == null) return null;
        Invoice invoice = Invoice.builder()
                .id(dto.getId())
                .invoiceNumber(dto.getInvoiceNumber())
                .orderId(dto.getOrderId())
                .eik(dto.getEik())
                .customerName(dto.getCustomerName())
                .customerAddress(dto.getCustomerAddress())
                .customerVatNumber(dto.getCustomerVatNumber())
                .sellerName(dto.getSellerName())
                .sellerBulstat(dto.getSellerBulstat())
                .sellerVatNumber(dto.getSellerVatNumber())
                .sellerAddress(dto.getSellerAddress())
                .totalAmount(dto.getTotalAmount())
                .issuedOn(dto.getIssuedOn() != null ? dto.getIssuedOn() : LocalDateTime.now())
                .build();

        if (dto.getItems() != null) {
            List<InvoiceItem> items = dto.getItems().stream()
                    .map(i -> toItemEntity(i, invoice))
                    .collect(Collectors.toCollection(ArrayList::new));
            invoice.setItems(items);
        }

        return invoice;
    }

    public InvoiceDTO toDto(Invoice entity) {

        if (entity == null) return null;
        InvoiceDTO.InvoiceDTOBuilder builder = InvoiceDTO.builder()
                .id(entity.getId())
                .invoiceNumber(entity.getInvoiceNumber())
                .orderId(entity.getOrderId())
                .eik(entity.getEik())
                .customerName(entity.getCustomerName())
                .customerAddress(entity.getCustomerAddress())
                .customerVatNumber(entity.getCustomerVatNumber())
                .sellerName(entity.getSellerName())
                .sellerBulstat(entity.getSellerBulstat())
                .sellerVatNumber(entity.getSellerVatNumber())
                .sellerAddress(entity.getSellerAddress())
                .totalAmount(entity.getTotalAmount())
                .issuedOn(entity.getIssuedOn());

        if (entity.getItems() != null) {
            builder.items(entity.getItems().stream()
                    .map(this::toItemDto)
                    .collect(Collectors.toList()));
        }

        return builder.build();
    }

    private InvoiceItem toItemEntity(InvoiceItemDTO dto, Invoice invoice) {
        if (dto == null) return null;
        return InvoiceItem.builder()
                .id(dto.getId())
                .invoice(invoice)
                .description(dto.getDescription())
                .quantity(dto.getQuantity())
                .unitPrice(dto.getUnitPrice())
                .lineTotal(dto.getLineTotal())
                .build();
    }

    private InvoiceItemDTO toItemDto(InvoiceItem entity) {
        if (entity == null) return null;
        return InvoiceItemDTO.builder()
                .id(entity.getId())
                .description(entity.getDescription())
                .quantity(entity.getQuantity())
                .unitPrice(entity.getUnitPrice())
                .lineTotal(entity.getLineTotal())
                .build();
    }
}
