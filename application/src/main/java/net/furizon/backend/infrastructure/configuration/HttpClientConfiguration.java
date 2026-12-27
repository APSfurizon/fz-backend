package net.furizon.backend.infrastructure.configuration;

import net.furizon.backend.infrastructure.http.client.HttpClient;
import net.furizon.backend.infrastructure.http.client.HttpConfig;
import net.furizon.backend.infrastructure.http.client.RestClientFactory;
import net.furizon.backend.infrastructure.http.client.SimpleHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClientBuilder;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

import java.util.Collections;
import java.util.List;

@Configuration
public class HttpClientConfiguration {
    @Bean
    public HttpClient httpClient(
        @NotNull final HttpClientBuilder httpClientBuilder,
        @NotNull final JsonMapper jsonMapper,
        @Nullable final List<HttpConfig> configs
    ) {
        return new SimpleHttpClient(
            RestClientFactory.create(httpClientBuilder, jsonMapper, null),
            configs != null
                ? configs
                : Collections.emptyList()
        );
    }
}
