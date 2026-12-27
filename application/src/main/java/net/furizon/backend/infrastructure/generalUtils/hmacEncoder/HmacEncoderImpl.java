package net.furizon.backend.infrastructure.generalUtils.hmacEncoder;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

@Component
@RequiredArgsConstructor
public class HmacEncoderImpl implements HmacEncoder {
    private static final String ALGORITHM = "HmacSHA256";

    @NotNull
    private final ObjectMapper mapper;

    @Override
    public HmacResponseBytes encode(@NotNull String data, @NotNull String key) {
        byte[] dataBytes = data.getBytes(StandardCharsets.UTF_8);
        return new HmacResponseBytes(dataBytes, encode(dataBytes, key));
    }

    @Override
    public HmacResponseString encode(@NotNull Object object, @NotNull String key) throws JacksonException {
        String data = mapper.writeValueAsString(object);
        return new HmacResponseString(data, encode(data.getBytes(StandardCharsets.UTF_8), key));
    }

    @Override
    public byte[] encode(byte[] dataBytes, @NotNull String key) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), ALGORITHM));
            return mac.doFinal(dataBytes);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Could not compute the hmac", e);
        }
    }


    @Override
    public <T> HmacVerifyResultObject<T> verifyAndGetObject(byte[] hmacBytes,
                                                            byte[] dataBytes,
                                                            @NotNull String key,
                                                            @NotNull Class<T> clazz) throws JacksonException {
        var res = verify(hmacBytes, dataBytes, key);
        T object = null;
        if (res.isValid()) {
            object = mapper.readValue(new String(dataBytes, StandardCharsets.UTF_8), clazz);
        }
        return new HmacVerifyResultObject<>(res.isValid(), res.hmacOut(), object);
    }

    @Override
    public HmacVerifyResult verify(byte[] hmacBytes, byte[] dataBytes, @NotNull String key) {
        byte[] hmacOut = encode(dataBytes, key);
        //Compares in constant time, so the correct hmac can't be guessed by measuring the response time
        return new HmacVerifyResult(MessageDigest.isEqual(hmacBytes, hmacOut), hmacOut);
    }

}
