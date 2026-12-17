package com.paylink.apidocs;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Title and login method of the generated API documentation.
 * springdoc finds every controller by itself; open /swagger-ui.html to see and try all endpoints.
 */
@Configuration
public class OpenApiConfig {

    public static final String BASIC_AUTH = "basicAuth";

    @Bean
    public OpenAPI paylinkOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("PayLink API")
                        .version("Phase 2")
                        .description("Digital wallet and bill payment system. Log in with HTTP Basic "
                                + "(phone + password). State-changing calls also need the X-XSRF-TOKEN header "
                                + "from GET /api/csrf."))
                .components(new Components().addSecuritySchemes(BASIC_AUTH,
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("basic")))
                .addSecurityItem(new SecurityRequirement().addList(BASIC_AUTH));
    }
}
