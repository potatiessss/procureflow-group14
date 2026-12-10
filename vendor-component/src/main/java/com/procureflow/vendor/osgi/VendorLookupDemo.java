package com.procureflow.vendor.osgi;

import com.procureflow.vendor.VendorRequest;
import com.procureflow.vendor.VendorService;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

import java.util.logging.Logger;

/**
 * Demonstrates OSGi service discovery live: Felix resolves the @Reference
 * below against whatever is currently registered for VendorService (here,
 * {@link VendorServiceComponent}) purely through the service registry -
 * this class never references that implementation class directly.
 */
@Component(immediate = true)
public class VendorLookupDemo {

    private static final Logger log = Logger.getLogger(VendorLookupDemo.class.getName());

    @Reference
    private VendorService vendorService;

    @Activate
    protected void activate() {
        vendorService.registerVendor(
                new VendorRequest("Demo Vendor", "REG-DEMO", "demo@example.com", "0100000000"));
        log.info("VendorLookupDemo found VendorService via the OSGi service registry. Vendors: "
                + vendorService.listVendors());
    }
}
