package com.paylink.apidocs;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.SecurityScheme;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpenApiConfigTest {

    private final OpenAPI api = new OpenApiConfig().paylinkOpenApi();

    @Test
    void documentationHasTheApiTitleAndVersion() {
        assertEquals("PayLink API", api.getInfo().getTitle());
        assertEquals("Phase 2", api.getInfo().getVersion());
        assertTrue(api.getInfo().getDescription().contains("X-XSRF-TOKEN"));
    }

    @Test
    void everyEndpointIsDocumentedWithHttpBasicLogin() {
        SecurityScheme basic = api.getComponents().getSecuritySchemes().get(OpenApiConfig.BASIC_AUTH);

        assertEquals(SecurityScheme.Type.HTTP, basic.getType());
        assertEquals("basic", basic.getScheme());
        assertTrue(api.getSecurity().get(0).containsKey(OpenApiConfig.BASIC_AUTH));
    }
}
