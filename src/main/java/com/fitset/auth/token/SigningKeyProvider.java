package com.fitset.auth.token;

import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;

public interface SigningKeyProvider {

    RSAPrivateKey privateKey();

    RSAPublicKey publicKey();

    String keyId();
}
