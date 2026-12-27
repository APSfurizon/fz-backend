package net.furizon.backend.feature.gallery;

import net.furizon.backend.infrastructure.configuration.GalleryConfig;
import net.furizon.backend.infrastructure.http.client.HttpClient;
import net.furizon.backend.infrastructure.http.client.RestClientFactory;
import net.furizon.backend.infrastructure.http.client.SimpleHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClientBuilder;
import org.jetbrains.annotations.NotNull;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

@Configuration
@EnableConfigurationProperties(GalleryConfig.class)
public class GalleryProcessorHttpClient {
    public static final String GALLERY_HTTP_CLIENT = "gallery-http-client";

    @Bean(GALLERY_HTTP_CLIENT)
    HttpClient galleryHttpClient(
            @NotNull final HttpClientBuilder httpClientBuilder,
            @NotNull final JsonMapper jsonMapper,
            @NotNull final GalleryConfig config
    ) {
        return new SimpleHttpClient(
                RestClientFactory.create(httpClientBuilder, jsonMapper, config.getConnectionTimeout()),
                List.of(config)
        );
    }
}
