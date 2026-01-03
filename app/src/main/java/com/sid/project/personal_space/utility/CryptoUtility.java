package com.sid.project.personal_space.utility;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.security.SecureRandom;
import java.security.spec.KeySpec;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

public class CryptoUtility {

    // --- AndroidKeyStore constants ---
    private static final String ALGORITHM = KeyProperties.KEY_ALGORITHM_AES;
    private static final String BLOCK_MODE = KeyProperties.BLOCK_MODE_GCM;
    private static final String PADDING = KeyProperties.ENCRYPTION_PADDING_NONE;
    private static final String TRANSFORMATION = ALGORITHM + "/" + BLOCK_MODE + "/" + PADDING;

    private static final String KEY_ALIAS_PREFIX = "PersonalSpaceSecretKey_";
    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";

    // --- Common constants ---
    private static final int GCM_IV_LENGTH = 12; // in bytes
    private static final int GCM_TAG_LENGTH = 128; // in bits

    // --- PBKDF2 (Export/Import) constants ---
    private static final String EXPORT_ALGORITHM = "AES";
    private static final String EXPORT_TRANSFORMATION = "AES/GCM/NoPadding";
    private static final String PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final int SALT_LENGTH = 16; // in bytes
    private static final int ITERATION_COUNT = 65536;
    private static final int KEY_LENGTH = 256; // in bits

    // --- AndroidKeyStore methods (On-device encryption) ---

    public static String encrypt(String dataToEncrypt, String userId) throws Exception {
        SecretKey secretKey = getOrCreateSecretKey(userId);

        final Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, secretKey);

        byte[] iv = cipher.getIV();
        byte[] encryptedBytes = cipher.doFinal(dataToEncrypt.getBytes(StandardCharsets.UTF_8));

        byte[] combined = new byte[iv.length + encryptedBytes.length];
        System.arraycopy(iv, 0, combined, 0, iv.length);
        System.arraycopy(encryptedBytes, 0, combined, iv.length, encryptedBytes.length);

        return Base64.encodeToString(combined, Base64.DEFAULT);
    }

    public static String decrypt(String dataToDecrypt, String userId) throws Exception {
        SecretKey secretKey = getOrCreateSecretKey(userId);
        byte[] decodedData = Base64.decode(dataToDecrypt, Base64.DEFAULT);

        GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH, decodedData, 0, GCM_IV_LENGTH);

        final Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.DECRYPT_MODE, secretKey, spec);

        byte[] decryptedBytes = cipher.doFinal(decodedData, GCM_IV_LENGTH, decodedData.length - GCM_IV_LENGTH);

        return new String(decryptedBytes, StandardCharsets.UTF_8);
    }

    private static SecretKey getOrCreateSecretKey(String userId) throws Exception {
        KeyStore keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
        keyStore.load(null);

        String keyAlias = KEY_ALIAS_PREFIX + userId;

        if (!keyStore.containsAlias(keyAlias)) {
            final KeyGenerator keyGenerator = KeyGenerator.getInstance(ALGORITHM, ANDROID_KEYSTORE);

            final KeyGenParameterSpec parameterSpec = new KeyGenParameterSpec.Builder(
                    keyAlias,
                    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(BLOCK_MODE)
                    .setEncryptionPaddings(PADDING)
                    .setRandomizedEncryptionRequired(true)
                    .build();

            keyGenerator.init(parameterSpec);
            return keyGenerator.generateKey();
        }

        return ((KeyStore.SecretKeyEntry) keyStore.getEntry(keyAlias, null)).getSecretKey();
    }

    // --- PBKDF2 methods (Export/Import) ---

    public static String encryptExport(String dataToEncrypt, String password) throws Exception {
        byte[] salt = new byte[SALT_LENGTH];
        new SecureRandom().nextBytes(salt);

        SecretKeyFactory factory = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM);
        KeySpec spec = new PBEKeySpec(password.toCharArray(), salt, ITERATION_COUNT, KEY_LENGTH);
        SecretKey secretKey = new SecretKeySpec(factory.generateSecret(spec).getEncoded(), EXPORT_ALGORITHM);

        Cipher cipher = Cipher.getInstance(EXPORT_TRANSFORMATION);
        byte[] iv = new byte[GCM_IV_LENGTH];
        new SecureRandom().nextBytes(iv);
        GCMParameterSpec parameterSpec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, parameterSpec);

        byte[] encryptedBytes = cipher.doFinal(dataToEncrypt.getBytes(StandardCharsets.UTF_8));

        byte[] combined = new byte[salt.length + iv.length + encryptedBytes.length];
        System.arraycopy(salt, 0, combined, 0, salt.length);
        System.arraycopy(iv, 0, combined, salt.length, iv.length);
        System.arraycopy(encryptedBytes, 0, combined, salt.length + iv.length, encryptedBytes.length);

        return Base64.encodeToString(combined, Base64.DEFAULT);
    }

    public static String decryptImport(String dataToDecrypt, String password) throws Exception {
        byte[] decodedData = Base64.decode(dataToDecrypt, Base64.DEFAULT);

        byte[] salt = new byte[SALT_LENGTH];
        System.arraycopy(decodedData, 0, salt, 0, SALT_LENGTH);

        SecretKeyFactory factory = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM);
        KeySpec spec = new PBEKeySpec(password.toCharArray(), salt, ITERATION_COUNT, KEY_LENGTH);
        SecretKey secretKey = new SecretKeySpec(factory.generateSecret(spec).getEncoded(), EXPORT_ALGORITHM);

        Cipher cipher = Cipher.getInstance(EXPORT_TRANSFORMATION);
        GCMParameterSpec parameterSpec = new GCMParameterSpec(GCM_TAG_LENGTH, decodedData, SALT_LENGTH, GCM_IV_LENGTH);
        cipher.init(Cipher.DECRYPT_MODE, secretKey, parameterSpec);

        int encryptedDataOffset = SALT_LENGTH + GCM_IV_LENGTH;
        byte[] decryptedBytes = cipher.doFinal(decodedData, encryptedDataOffset, decodedData.length - encryptedDataOffset);

        return new String(decryptedBytes, StandardCharsets.UTF_8);
    }
}
