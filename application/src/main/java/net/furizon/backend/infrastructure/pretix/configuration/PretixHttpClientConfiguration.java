package net.furizon.backend.infrastructure.pretix.configuration;

import net.furizon.backend.infrastructure.http.client.HttpClient;
import net.furizon.backend.infrastructure.http.client.RestClientFactory;
import net.furizon.backend.infrastructure.http.client.SimpleHttpClient;
import net.furizon.backend.infrastructure.pretix.PretixConfig;
import org.apache.hc.client5.http.impl.classic.HttpClientBuilder;
import org.jetbrains.annotations.NotNull;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static net.furizon.backend.infrastructure.pretix.PretixConst.PRETIX_HTTP_CLIENT;

@Configuration
@EnableConfigurationProperties(PretixConfig.class)
public class PretixHttpClientConfiguration {
    @Bean(PRETIX_HTTP_CLIENT)
    HttpClient pretixHttpClient(
        @NotNull final HttpClientBuilder httpClientBuilder,
        @NotNull final JsonMapper jsonMapper,
        @NotNull final PretixConfig config
    ) {
        return new SimpleHttpClient(
            RestClientFactory.create(httpClientBuilder, jsonMapper, config.getConnectionTimeout()),
            List.of(config)
        );
    }
}
