package com.fitset.global.security;

import com.fitset.global.error.FitsetInitializationException;
import com.fitset.global.error.InitializationErrorCode;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.RSAPublicKeySpec;
import java.util.Base64;
import org.apache.commons.lang3.StringUtils;
import org.springframework.core.env.Environment;

public class RsaKeyProvider {

    private static final int EPHEMERAL_KEY_SIZE = 2048;
    private static final String EPHEMERAL_KEY_ID = "ephemeral";

    private final RSAPrivateKey privateKey;
    private final RSAPublicKey publicKey;
    private final String keyId;

    public RsaKeyProvider(TokenProperties properties, Environment environment) {
        String privateKeyPem = properties.privateKey();
        String keyId = properties.keyId();
        if (environment.matchesProfiles("dev | prod")) {
            if (StringUtils.isBlank(privateKeyPem)) {
                throw new FitsetInitializationException(InitializationErrorCode.JWT_PRIVATE_KEY_EMPTY);
            }
            if (StringUtils.isBlank(keyId)) {
                throw new FitsetInitializationException(InitializationErrorCode.JWT_KEY_ID_EMPTY);
            }
        }
        if (StringUtils.isNotBlank(privateKeyPem)) {
            RSAPrivateCrtKey loaded = loadPrivateKey(privateKeyPem);
            this.privateKey = loaded;
            this.publicKey = derivePublicKey(loaded);
            this.keyId = StringUtils.defaultIfBlank(keyId, "fitset");
        } else {
            // 로컬·테스트: 개인키 주입이 없으면 기동 시 키페어를 생성한다(재시작 시 기존 토큰 무효).
            KeyPair generated = generateKeyPair();
            this.privateKey = (RSAPrivateKey) generated.getPrivate();
            this.publicKey = (RSAPublicKey) generated.getPublic();
            this.keyId = EPHEMERAL_KEY_ID;
        }
    }

    public RSAPrivateKey privateKey() {
        return privateKey;
    }

    public RSAPublicKey publicKey() {
        return publicKey;
    }

    public String keyId() {
        return keyId;
    }

    private static RSAPrivateCrtKey loadPrivateKey(String pem) {
        String base64 = pem
                .replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replaceAll("\\s", "");
        try {
            byte[] der = Base64.getDecoder().decode(base64);
            return (RSAPrivateCrtKey) KeyFactory.getInstance("RSA")
                    .generatePrivate(new PKCS8EncodedKeySpec(der));
        } catch (Exception e) {
            throw new FitsetInitializationException(InitializationErrorCode.JWT_PRIVATE_KEY_INVALID, e);
        }
    }

    // PKCS#8 RSA 개인키(CRT)는 공개 지수를 포함하므로 공개키를 파생할 수 있다.
    private static RSAPublicKey derivePublicKey(RSAPrivateCrtKey privateKey) {
        try {
            return (RSAPublicKey) KeyFactory.getInstance("RSA").generatePublic(
                    new RSAPublicKeySpec(privateKey.getModulus(), privateKey.getPublicExponent()));
        } catch (Exception e) {
            throw new FitsetInitializationException(InitializationErrorCode.JWT_PUBLIC_KEY_DERIVATION_FAILED, e);
        }
    }

    private static KeyPair generateKeyPair() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(EPHEMERAL_KEY_SIZE);
            return generator.generateKeyPair();
        } catch (NoSuchAlgorithmException e) {
            throw new FitsetInitializationException(InitializationErrorCode.JWT_KEY_PAIR_GENERATION_FAILED, e);
        }
    }
}
