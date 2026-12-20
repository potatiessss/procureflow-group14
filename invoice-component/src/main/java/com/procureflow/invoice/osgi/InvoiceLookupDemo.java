package com.procureflow.invoice.osgi;

import com.procureflow.invoice.InvoiceService;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

import java.util.logging.Logger;

/**
 * Demonstrates OSGi service discovery live: Felix resolves the @Reference
 * below against whatever is currently registered for InvoiceService (here,
 * {@link InvoiceServiceComponent}) purely through the service registry -
 * this class never references that implementation class directly.
 */
@Component(immediate = true)
public class InvoiceLookupDemo {

    private static final Logger log = Logger.getLogger(InvoiceLookupDemo.class.getName());

    @Reference
    private InvoiceService invoiceService;

    @Activate
    protected void activate() {
        log.info("InvoiceLookupDemo found InvoiceService via the OSGi service registry. "
                + "Invoices: " + invoiceService.listInvoices().size()
                + ", Payments: " + invoiceService.listPayments().size());
    }
}
