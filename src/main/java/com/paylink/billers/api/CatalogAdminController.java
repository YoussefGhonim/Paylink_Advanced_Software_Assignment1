package com.paylink.billers.api;

import com.paylink.billers.application.AdminBillerView;
import com.paylink.billers.application.AdminServiceView;
import com.paylink.billers.application.CatalogAdminService;
import com.paylink.billers.application.NewInputField;
import com.paylink.payments.api.CurrentUserProvider;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Admin screens for the biller catalog (FR-6). Admins only (BillerSecurityConfig). */
@RestController
@RequestMapping("/api/admin")
public class CatalogAdminController {

    private final CatalogAdminService adminService;
    private final CurrentUserProvider currentUserProvider;

    public CatalogAdminController(CatalogAdminService adminService, CurrentUserProvider currentUserProvider) {
        this.adminService = adminService;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping("/billers")
    public List<AdminBillerView> billers() {
        return adminService.allBillers();
    }

    @PostMapping("/billers")
    public ResponseEntity<AdminBillerView> createBiller(
            @Valid @RequestBody NewBillerRequest request, Authentication authentication) {

        AdminBillerView biller = adminService.createBiller(
                adminId(authentication), request.code(), request.name(), request.category(), request.protocol());

        return ResponseEntity.status(HttpStatus.CREATED).body(biller);
    }

    @PutMapping("/billers/{code}")
    public AdminBillerView editBiller(
            @PathVariable String code, @Valid @RequestBody EditBillerRequest request, Authentication authentication) {

        return adminService.editBiller(
                adminId(authentication), code, request.name(), request.category(), request.protocol());
    }

    @PostMapping("/billers/{code}/disable")
    public AdminBillerView disableBiller(@PathVariable String code, Authentication authentication) {
        return adminService.setBillerActive(adminId(authentication), code, false);
    }

    @PostMapping("/billers/{code}/enable")
    public AdminBillerView enableBiller(@PathVariable String code, Authentication authentication) {
        return adminService.setBillerActive(adminId(authentication), code, true);
    }

    @PostMapping("/billers/{code}/services")
    public ResponseEntity<AdminServiceView> addService(
            @PathVariable String code, @Valid @RequestBody ServiceRequest request, Authentication authentication) {

        AdminServiceView service = adminService.addService(adminId(authentication), code,
                request.name(), request.minAmount(), request.maxAmount(), request.inputFields());

        return ResponseEntity.status(HttpStatus.CREATED).body(service);
    }

    @PutMapping("/services/{id}")
    public AdminServiceView editService(
            @PathVariable Long id, @Valid @RequestBody ServiceRequest request, Authentication authentication) {

        return adminService.editService(
                adminId(authentication), id, request.name(), request.minAmount(), request.maxAmount());
    }

    @PostMapping("/services/{id}/fields")
    public AdminServiceView addInputField(
            @PathVariable Long id, @RequestBody NewInputField field, Authentication authentication) {
        return adminService.addInputField(adminId(authentication), id, field);
    }

    @PostMapping("/services/{id}/disable")
    public AdminServiceView disableService(@PathVariable Long id, Authentication authentication) {
        return adminService.setServiceActive(adminId(authentication), id, false);
    }

    @PostMapping("/services/{id}/enable")
    public AdminServiceView enableService(@PathVariable Long id, Authentication authentication) {
        return adminService.setServiceActive(adminId(authentication), id, true);
    }

    private Long adminId(Authentication authentication) {
        return currentUserProvider.current(authentication).userId();
    }
}
