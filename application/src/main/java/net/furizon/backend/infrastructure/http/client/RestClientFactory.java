package net.furizon.backend.infrastructure.http.client;

import org.apache.hc.client5.http.config.ConnectionConfig;
import org.apache.hc.client5.http.impl.classic.HttpClientBuilder;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.core5.util.Timeout;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

public class RestClientFactory {
    /**
     * Creates a RestClient which (de)serializes json with the application's own mapper.
     * Without it, RestClient would use a default Jackson 3 mapper, which has different rules
     * (eg: it refuses null values for primitive fields)
     *
     * @param connectTimeoutMs Max time, in ms, to establish a connection. Null for the http client's default.
     *                         Spring 7 removed HttpComponentsClientHttpRequestFactory#setConnectTimeout, so it has
     *                         to be set on the connection manager. Note that setConnectionRequestTimeout is NOT the
     *                         same thing: it's the time spent waiting for a free connection from the pool
     */
    @NotNull
    public static RestClient create(
            @NotNull final HttpClientBuilder httpClientBuilder,
            @NotNull final JsonMapper jsonMapper,
            @Nullable final Integer connectTimeoutMs
    ) {
        if (connectTimeoutMs != null) {
            httpClientBuilder.setConnectionManager(
                PoolingHttpClientConnectionManagerBuilder.create()
                    .setDefaultConnectionConfig(
                        ConnectionConfig.custom()
                            .setConnectTimeout(Timeout.ofMilliseconds(connectTimeoutMs))
                            .build()
                    )
                    .build()
            );
        }

        return RestClient.builder()
            .requestFactory(new HttpComponentsClientHttpRequestFactory(httpClientBuilder.build()))
            .configureMessageConverters(converters ->
                converters.registerDefaults().withJsonConverter(new JacksonJsonHttpMessageConverter(jsonMapper))
            )
            .build();
    }
}
