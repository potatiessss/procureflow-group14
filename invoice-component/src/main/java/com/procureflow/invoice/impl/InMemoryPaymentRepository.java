package com.procureflow.invoice.impl;

import com.procureflow.invoice.Payment;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public class InMemoryPaymentRepository implements PaymentRepository {

    private final Map<Long, Payment> store = new ConcurrentHashMap<>();
    private final AtomicLong idSequence = new AtomicLong(0);

    @Override
    public Payment save(Payment payment) {
        if (payment.getId() == null) {
            payment.setId(idSequence.incrementAndGet());
        }
        store.put(payment.getId(), payment);
        return payment;
    }

    @Override
    public Optional<Payment> findById(Long id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public Optional<Payment> findByInvoiceId(Long invoiceId) {
        return store.values().stream()
                .filter(payment -> invoiceId != null && invoiceId.equals(payment.getInvoiceId()))
                .findFirst();
    }

    @Override
    public List<Payment> findAll() {
        return List.copyOf(store.values());
    }
}
