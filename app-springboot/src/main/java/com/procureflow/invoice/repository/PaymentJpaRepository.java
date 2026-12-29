package com.procureflow.invoice.repository;

import com.procureflow.invoice.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Spring Data JPA does the real persistence work; {@link JpaPaymentRepositoryAdapter}
 * exposes it as invoice-component's plain PaymentRepository.
 */
public interface PaymentJpaRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByInvoiceId(Long invoiceId);
}
