package com.paylink.billers.application;

import com.paylink.billers.domain.BillerCategory;

import java.util.List;

/** A biller and the services customers can pay, as shown in the catalog (FR-7). */
public record BillerView(String code, String name, BillerCategory category, List<ServiceView> services) {
}
