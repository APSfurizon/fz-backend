package net.furizon.backend.infrastructure.configuration;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.ssl.pem.PemContent;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import java.io.IOException;
import java.nio.file.Path;
import java.security.PrivateKey;
import java.util.Objects;

@Slf4j
@Data
@Configuration
@ConfigurationProperties(prefix = "pretix.autocart")
public class AutocartPrivKeyConfiguration {
    private String privKeyPath;
    private String privKeyPassword;

    //Generate key with:
    // `openssl genrsa -out priv-key-autocart.rsa 1024`
    // `openssl rsa -in priv-key-autocart.rsa -pubout -out pub-key-autocart.rsa`


    @Bean
    @Primary
    PrivateKey privateRSAKeyConfiguration() throws IOException {
        log.info("Loading private RSA key from file '{}'. Cwd: '{}'", privKeyPath, System.getProperty("user.dir"));

        return Objects.requireNonNull(
            PemContent.load(Path.of(privKeyPath)).getPrivateKey(privKeyPassword),
            "No private key found in the autocart key file"
        );
    }
}
