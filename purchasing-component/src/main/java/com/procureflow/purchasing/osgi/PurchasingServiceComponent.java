package com.procureflow.purchasing.osgi;

import com.procureflow.purchasing.PurchasingService;
import com.procureflow.purchasing.impl.InMemoryPurchasingRepository;
import com.procureflow.purchasing.impl.PurchasingServiceImpl;
import com.procureflow.vendor.VendorService;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

@Component(service = PurchasingService.class, immediate = true)
public class PurchasingServiceComponent extends PurchasingServiceImpl {

    @Activate
    public PurchasingServiceComponent(
            @Reference VendorService vendorService) {

        super(new InMemoryPurchasingRepository(), vendorService);
    }
}