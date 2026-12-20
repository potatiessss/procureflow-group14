package com.procureflow.invoice.impl;

import com.procureflow.invoice.Invoice;
import com.procureflow.invoice.InvoiceStatus;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public class InMemoryInvoiceRepository implements InvoiceRepository {

    private final Map<Long, Invoice> store = new ConcurrentHashMap<>();
    private final AtomicLong idSequence = new AtomicLong(0);

    @Override
    public Invoice save(Invoice invoice) {
        if (invoice.getId() == null) {
            invoice.setId(idSequence.incrementAndGet());
        }
        store.put(invoice.getId(), invoice);
        return invoice;
    }

    @Override
    public Optional<Invoice> findById(Long id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public Optional<Invoice> findByInvoiceNumber(String invoiceNumber) {
        return store.values().stream()
                .filter(invoice -> invoiceNumber != null && invoiceNumber.equals(invoice.getInvoiceNumber()))
                .findFirst();
    }

    @Override
    public List<Invoice> findByStatus(InvoiceStatus status) {
        return store.values().stream()
                .filter(invoice -> invoice.getStatus() == status)
                .toList();
    }

    @Override
    public List<Invoice> findAll() {
        return List.copyOf(store.values());
    }
}
