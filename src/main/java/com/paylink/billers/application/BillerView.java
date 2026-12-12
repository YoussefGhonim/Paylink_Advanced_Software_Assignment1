package com.paylink.billers.application;

import com.paylink.billers.domain.Biller;
import com.paylink.billers.domain.BillerCategory;
import com.paylink.billers.domain.BillerService;

import java.util.List;

/** A biller and the services customers can pay, as shown in the catalog (FR-7). */
public record BillerView(String code, String name, BillerCategory category, List<ServiceView> services) {

    /** Only the biller's active services are shown to customers. */
    static BillerView withActiveServices(Biller biller) {

        List<ServiceView> services = biller.getServices().stream()
                .filter(BillerService::isActive)
                .map(ServiceView::from)
                .toList();

        return new BillerView(biller.getCode(), biller.getName(), biller.getCategory(), services);
    }
}
