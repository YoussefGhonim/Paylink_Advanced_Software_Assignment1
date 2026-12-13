package com.paylink.billers.application;

import com.paylink.billers.domain.Biller;
import com.paylink.billers.domain.BillerCategory;
import com.paylink.billers.domain.BillerProtocol;
import com.paylink.billers.domain.CatalogStatus;

import java.util.List;

/** A biller as the admin sees it, with every service and status. */
public record AdminBillerView(
        Long id,
        String code,
        String name,
        BillerCategory category,
        BillerProtocol protocol,
        CatalogStatus status,
        List<AdminServiceView> services) {

    static AdminBillerView from(Biller biller) {

        return new AdminBillerView(
                biller.getId(),
                biller.getCode(),
                biller.getName(),
                biller.getCategory(),
                biller.getProtocol(),
                biller.getStatus(),
                biller.getServices().stream().map(AdminServiceView::from).toList());
    }
}
