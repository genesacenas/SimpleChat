package com.bainamigo.simplechat;

import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;

import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

// BLOCK 5: ENCRYPTION (v2)
// Input : plain text + shared passphrase
// Output: "ENC1:" + Base64(salt + iv + ciphertext)
// The relay only ever sees ciphertext. Both phones must use the
// same passphrase; a wrong passphrase fails loudly, never silently.
public class Crypto {
    private static final int SALT_LEN = 16;
    private static final int IV_LEN = 12;
    private static final int ITERATIONS = 120000;

    public static boolean isEncrypted(String text) {
        return text != null && text.startsWith("ENC1:");
    }

    public static String encrypt(String plain, String passphrase) throws Exception {
        SecureRandom rnd = new SecureRandom();
        byte[] salt = new byte[SALT_LEN];
        byte[] iv = new byte[IV_LEN];
        rnd.nextBytes(salt);
        rnd.nextBytes(iv);
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE, key(passphrase, salt), new GCMParameterSpec(128, iv));
        byte[] ct = c.doFinal(plain.getBytes(StandardCharsets.UTF_8));
        byte[] out = new byte[SALT_LEN + IV_LEN + ct.length];
        System.arraycopy(salt, 0, out, 0, SALT_LEN);
        System.arraycopy(iv, 0, out, SALT_LEN, IV_LEN);
        System.arraycopy(ct, 0, out, SALT_LEN + IV_LEN, ct.length);
        return "ENC1:" + Base64.encodeToString(out, Base64.NO_WRAP);
    }

    public static String decrypt(String wire, String passphrase) throws Exception {
        byte[] raw = Base64.decode(wire.substring(5), Base64.NO_WRAP);
        byte[] salt = new byte[SALT_LEN];
        byte[] iv = new byte[IV_LEN];
        System.arraycopy(raw, 0, salt, 0, SALT_LEN);
        System.arraycopy(raw, SALT_LEN, iv, 0, IV_LEN);
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE, key(passphrase, salt), new GCMParameterSpec(128, iv));
        byte[] pt = c.doFinal(raw, SALT_LEN + IV_LEN, raw.length - SALT_LEN - IV_LEN);
        return new String(pt, StandardCharsets.UTF_8);
    }

    private static SecretKeySpec key(String passphrase, byte[] salt) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(passphrase.toCharArray(), salt, ITERATIONS, 256);
        byte[] k = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec).getEncoded();
        return new SecretKeySpec(k, "AES");
    }
}
