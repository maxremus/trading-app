package org.example.invoiceservice.repository;

import org.example.invoiceservice.entity.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface InvoiceRepository extends JpaRepository<Invoice, UUID> {

    List<Invoice> findByCustomerName(String customerName);

    Optional<Invoice> findTopByOrderByInvoiceNumberDesc();
}
