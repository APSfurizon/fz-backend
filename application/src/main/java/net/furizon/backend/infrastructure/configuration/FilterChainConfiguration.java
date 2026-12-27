package net.furizon.backend.infrastructure.configuration;

import jakarta.servlet.Filter;
import net.furizon.backend.infrastructure.web.filter.CorrelationIdFilter;
import net.furizon.backend.infrastructure.web.filter.MdcFilter;
import org.jetbrains.annotations.NotNull;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.PriorityOrdered;

@Configuration
public class FilterChainConfiguration {
    @Bean
    public FilterRegistrationBean<@NotNull CorrelationIdFilter> correlationIdFilter() {
        return createFilterRegistrationBean(new CorrelationIdFilter());
    }

    @Bean
    public FilterRegistrationBean<@NotNull MdcFilter> mdcFilter() {
        return createFilterRegistrationBean(new MdcFilter());
    }

    private <T extends Filter & PriorityOrdered> FilterRegistrationBean<@NotNull T> createFilterRegistrationBean(
            T filter
    ) {
        final var registration = new FilterRegistrationBean<@NotNull T>();
        registration.setFilter(filter);
        registration.addUrlPatterns("/*");
        registration.setName(filter.getClass().getCanonicalName());
        registration.setOrder(filter.getOrder());

        return registration;
    }
}
