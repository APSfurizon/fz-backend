package net.furizon.backend.infrastructure.http.client;

import org.apache.commons.lang3.tuple.Pair;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.http.HttpHeaders;

public interface HttpConfig {
    @NotNull
    String getBaseUrl();

    @NotNull
    default HttpHeaders httpHeaders() {
        return new HttpHeaders();
    }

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
