package net.furizon.backend.infrastructure.http.client;

import org.apache.commons.lang3.tuple.Pair;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.http.HttpHeaders;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

public interface HttpConfig {
    @NotNull
    String getBaseUrl();

    @NotNull
    default MultiValueMap<@NotNull String, @NotNull String> headers() {
        return new LinkedMultiValueMap<>();
    }
    @NotNull HttpHeaders httpHeaders();

    @NotNull
    default String getBasePath() {
        return "";
    }

    @Nullable
    default Pair<String, String> basicAuth() {
        return null;
    }

    default int getConnectionTimeout() {
        return 20 * 1000; //It's in ms!
    }
}
