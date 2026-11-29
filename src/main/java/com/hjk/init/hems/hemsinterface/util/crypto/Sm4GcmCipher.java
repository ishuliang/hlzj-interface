package com.hjk.init.hems.hemsinterface.util.crypto;

import com.hjk.init.hems.hemsinterface.exceptions.integration.SecurityFailure;
import java.security.GeneralSecurityException;
import java.security.Provider;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

public final class Sm4GcmCipher {
    private final Provider provider;

    public Sm4GcmCipher() {
        try {
            provider = (Provider) Class.forName("org.bouncycastle.jce.provider.BouncyCastleProvider")
                    .getDeclaredConstructor().newInstance();
            Cipher.getInstance("SM4/GCM/NoPadding", provider);
        } catch (ReflectiveOperationException | GeneralSecurityException failure) {
            throw new IllegalStateException("启用 SM4-GCM 需要 Bouncy Castle，请使用安全构建入口", failure);
        }
    }

    public byte[] transform(boolean encrypt, byte[] key, byte[] nonce, byte[] aad, byte[] input) {
        try {
            Cipher cipher = Cipher.getInstance("SM4/GCM/NoPadding", provider);
            cipher.init(encrypt ? Cipher.ENCRYPT_MODE : Cipher.DECRYPT_MODE,
                    new SecretKeySpec(key, "SM4"), new GCMParameterSpec(128, nonce));
            cipher.updateAAD(aad);
            return cipher.doFinal(input);
        } catch (GeneralSecurityException failure) {
            throw SecurityFailure.crypto();
        }
    }
}
