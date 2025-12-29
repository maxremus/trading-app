package org.example.invoiceservice.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "invoices")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Invoice {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "invoice_number", unique = true, nullable = false)
    private Long invoiceNumber;

    @Column(nullable = false)
    private UUID orderId;

    @Column(nullable = false)
    private String eik;

    @Column(nullable = false)
    private String customerName;

    private String customerAddress;

    private String customerVatNumber;

    @Column
    private String sellerName;

    @Column
    private String sellerBulstat;

    private String sellerVatNumber;

    private String sellerAddress;

    @Column(nullable = false)
    private BigDecimal totalAmount;

    @Column(nullable = false)
    private LocalDateTime issuedOn;

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<InvoiceItem> items = new ArrayList<>();
}
