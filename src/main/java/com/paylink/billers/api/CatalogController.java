package com.paylink.billers.api;

import com.paylink.billers.application.BillInquiryService;
import com.paylink.billers.application.BillQuote;
import com.paylink.billers.application.BillerView;
import com.paylink.billers.application.CatalogService;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** What customers and agents see before paying: the catalog (FR-7) and bill inquiry (FR-8). */
@RestController
@RequestMapping("/api/billers")
public class CatalogController {

    private final CatalogService catalogService;
    private final BillInquiryService inquiryService;

    public CatalogController(CatalogService catalogService, BillInquiryService inquiryService) {
        this.catalogService = catalogService;
        this.inquiryService = inquiryService;
    }

    @GetMapping
    public List<BillerView> catalog() {
        return catalogService.customerCatalog();
    }

    @PostMapping("/inquiry")
    public BillQuote inquire(@Valid @RequestBody BillInquiryRequest request) {
        return inquiryService.inquire(request.serviceId(), request.inputData(), request.amount());
    }
}
