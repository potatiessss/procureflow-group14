package com.procureflow.invoice.repository;

import com.procureflow.invoice.Payment;
import com.procureflow.invoice.impl.PaymentRepository;

import java.util.List;
import java.util.Optional;

/**
 * Bridges invoice-component's plain PaymentRepository interface to Spring Data JPA + PostgreSQL.
 */
public class JpaPaymentRepositoryAdapter implements PaymentRepository {

    private final PaymentJpaRepository jpaRepository;

    public JpaPaymentRepositoryAdapter(PaymentJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Payment save(Payment payment) {
        return jpaRepository.save(payment);
    }

    @Override
    public Optional<Payment> findById(Long id) {
        return jpaRepository.findById(id);
    }

    @Override
    public Optional<Payment> findByInvoiceId(Long invoiceId) {
        return jpaRepository.findByInvoiceId(invoiceId);
    }

    @Override
    public List<Payment> findAll() {
        return jpaRepository.findAll();
    }
}
