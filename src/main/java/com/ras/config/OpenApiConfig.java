package com.ras.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** OpenAPI document served at /v3/api-docs, Swagger UI at /swagger-ui.html. */
@Configuration(proxyBeanMethods = false)
public class OpenApiConfig {

    private static final String BASIC = "basicAuth";

    @Bean
    OpenAPI rasOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("RAS RADIUS Management API")
                        .version("v1")
                        .description("""
                                CRUD over the FreeRADIUS MySQL schema (nas, radcheck, radreply, radgroupcheck,
                                radgroupreply, radusergroup) and read-only access to radacct / radpostauth.
                                Authenticate with HTTP Basic using an admin-portal account.
                                GET requires VIEWER or ADMIN; every write requires ADMIN.""")
                        .license(new License().name("Proprietary")))
                .components(new Components().addSecuritySchemes(BASIC,
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("basic")))
                .addSecurityItem(new SecurityRequirement().addList(BASIC));
    }
}
