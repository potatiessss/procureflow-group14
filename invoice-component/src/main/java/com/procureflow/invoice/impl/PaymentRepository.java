package com.procureflow.invoice.impl;

import com.procureflow.invoice.Payment;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository {

    Payment save(Payment payment);

    Optional<Payment> findById(Long id);

    Optional<Payment> findByInvoiceId(Long invoiceId);

    List<Payment> findAll();
}
