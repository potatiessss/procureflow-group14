package com.procureflow.invoice.repository;

import com.procureflow.invoice.Invoice;
import com.procureflow.invoice.InvoiceStatus;
import com.procureflow.invoice.impl.InvoiceRepository;

import java.util.List;
import java.util.Optional;

public class JpaInvoiceRepositoryAdapter implements InvoiceRepository {

    private final InvoiceJpaRepository jpaRepository;

    public JpaInvoiceRepositoryAdapter(InvoiceJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Invoice save(Invoice invoice) {
        return jpaRepository.save(invoice);
    }

    @Override
    public Optional<Invoice> findById(Long id) {
        return jpaRepository.findById(id);
    }

    @Override
    public Optional<Invoice> findByInvoiceNumber(String invoiceNumber) {
        return jpaRepository.findByInvoiceNumber(invoiceNumber);
    }

    @Override
    public List<Invoice> findByStatus(InvoiceStatus status) {
        return jpaRepository.findByStatus(status);
    }

    @Override
    public List<Invoice> findAll() {
        return jpaRepository.findAll();
    }
}
