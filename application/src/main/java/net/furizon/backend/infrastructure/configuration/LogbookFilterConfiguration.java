package net.furizon.backend.infrastructure.configuration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.zalando.logbook.BodyFilter;

import java.util.Set;

import static org.zalando.logbook.json.JsonBodyFilters.replaceJsonStringProperty;

@Configuration
public class LogbookFilterConfiguration {
    // NOTICE: All passwords needs to be named "password", and all login tokens "accessToken", to be
    // mathced by net.furizon.backend.infrastructure.configuration.LogbookFilterConfiguration
    // and be hidden in logs
    //
    // Don't name this bean "bodyFilter": since version 4, logbook always registers its own default filter with
    // that name. All the BodyFilter beans are applied, so there's no need to merge the default one here
    @Bean
    public BodyFilter credentialsBodyFilter() {
        return replaceJsonStringProperty(Set.of("password", "accessToken"), "XXX");
    }
}
