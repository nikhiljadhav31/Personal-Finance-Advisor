package com.financeadvisor;

import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.config.annotation.CorsRegistry;

import static org.assertj.core.api.Assertions.assertThat;

class FinanceAdvisorApplicationTest {

    /** Exposes the registered configurations, which {@link CorsRegistry} keeps protected. */
    private static class InspectableCorsRegistry extends CorsRegistry {
        @Override
        protected java.util.Map<String, org.springframework.web.cors.CorsConfiguration> getCorsConfigurations() {
            return super.getCorsConfigurations();
        }
    }

    @Test
    void corsConfigurerRegistersFrontendOriginForAllPaths() {
        InspectableCorsRegistry registry = new InspectableCorsRegistry();

        new FinanceAdvisorApplication().corsConfigurer().addCorsMappings(registry);

        var configurations = registry.getCorsConfigurations();
        assertThat(configurations).containsKey("/**");
        var configuration = configurations.get("/**");
        assertThat(configuration.getAllowedOrigins()).containsExactly("http://localhost:4200");
        assertThat(configuration.getAllowedMethods()).containsExactly("GET", "POST", "PUT", "DELETE", "OPTIONS");
        assertThat(configuration.getAllowCredentials()).isTrue();
        assertThat(configuration.getMaxAge()).isEqualTo(3600L);
    }
}
