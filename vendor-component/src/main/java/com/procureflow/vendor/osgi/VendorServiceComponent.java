package com.procureflow.vendor.osgi;

import com.procureflow.vendor.Vendor;
import com.procureflow.vendor.VendorPerformanceReport;
import com.procureflow.vendor.VendorRequest;
import com.procureflow.vendor.VendorService;
import com.procureflow.vendor.impl.InMemoryVendorRepository;
import com.procureflow.vendor.impl.VendorServiceImpl;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;

import java.util.List;

/**
 * OSGi-only wiring. Felix's Declarative Services runtime instantiates this
 * and publishes it as a {@link VendorService} in the service registry; it
 * is never seen by Spring. Delegates every call to the plain implementation.
 */
@Component(service = VendorService.class)
public class VendorServiceComponent implements VendorService {

    private VendorServiceImpl delegate;

    @Activate
    protected void activate() {
        this.delegate = new VendorServiceImpl(new InMemoryVendorRepository());
    }

    @Override
    public Vendor registerVendor(VendorRequest request) {
        return delegate.registerVendor(request);
    }

    @Override
    public Vendor approveVendor(Long id) {
        return delegate.approveVendor(id);
    }

    @Override
    public Vendor rejectVendor(Long id, String reason) {
        return delegate.rejectVendor(id, reason);
    }

    @Override
    public Vendor rateVendor(Long id, int score) {
        return delegate.rateVendor(id, score);
    }

    @Override
    public Vendor suspendVendor(Long id, String reason) {
        return delegate.suspendVendor(id, reason);
    }

    @Override
    public Vendor reinstateVendor(Long id) {
        return delegate.reinstateVendor(id);
    }

    @Override
    public Vendor blacklistVendor(Long id, String reason) {
        return delegate.blacklistVendor(id, reason);
    }

    @Override
    public Vendor getVendor(Long id) {
        return delegate.getVendor(id);
    }

    @Override
    public List<Vendor> listVendors() {
        return delegate.listVendors();
    }

    @Override
    public VendorPerformanceReport getPerformanceReport(Long id) {
        return delegate.getPerformanceReport(id);
    }
}
