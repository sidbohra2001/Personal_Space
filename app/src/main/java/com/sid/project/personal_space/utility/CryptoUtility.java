package com.sid.project.personal_space.utility;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

public class CryptoUtility {

    private static final String ALGORITHM = KeyProperties.KEY_ALGORITHM_AES;
    private static final String BLOCK_MODE = KeyProperties.BLOCK_MODE_GCM;
    private static final String PADDING = KeyProperties.ENCRYPTION_PADDING_NONE;
    private static final String TRANSFORMATION = ALGORITHM + "/" + BLOCK_MODE + "/" + PADDING;

    private static final String KEY_ALIAS_PREFIX = "PersonalSpaceSecretKey_";
    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";

    private static final int GCM_IV_LENGTH = 12; // GCM Recommended IV length
    private static final int GCM_TAG_LENGTH = 128; // GCM Recommended Auth Tag length

    /**
     * Encrypts the given string using a user-specific key from the Android Keystore.
     *
     * @param dataToEncrypt The string to encrypt.
     * @param userId The ID of the user, to generate a unique key alias.
     * @return A Base64 encoded string containing the IV and the encrypted data.
     * @throws Exception if encryption fails.
     */
    public static String encrypt(String dataToEncrypt, String userId) throws Exception {
        SecretKey secretKey = getOrCreateSecretKey(userId);

        final Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, secretKey);

        byte[] iv = cipher.getIV();
        byte[] encryptedBytes = cipher.doFinal(dataToEncrypt.getBytes(StandardCharsets.UTF_8));

        // Prepend the IV to the encrypted data for storage
        byte[] combined = new byte[iv.length + encryptedBytes.length];
        System.arraycopy(iv, 0, combined, 0, iv.length);
        System.arraycopy(encryptedBytes, 0, combined, iv.length, encryptedBytes.length);

        return Base64.encodeToString(combined, Base64.DEFAULT);
    }

    /**
     * Decrypts the given string using a user-specific key from the Android Keystore.
     *
     * @param dataToDecrypt The Base64 encoded string (IV + encrypted data).
     * @param userId The ID of the user, to retrieve the correct key alias.
     * @return The original decrypted string.
     * @throws Exception if decryption fails.
     */
    public static String decrypt(String dataToDecrypt, String userId) throws Exception {
        SecretKey secretKey = getOrCreateSecretKey(userId);
        byte[] decodedData = Base64.decode(dataToDecrypt, Base64.DEFAULT);

        // Extract the IV from the beginning of the data
        GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH, decodedData, 0, GCM_IV_LENGTH);

        final Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.DECRYPT_MODE, secretKey, spec);

        // Decrypt the data part (after the IV)
        byte[] decryptedBytes = cipher.doFinal(decodedData, GCM_IV_LENGTH, decodedData.length - GCM_IV_LENGTH);

        return new String(decryptedBytes, StandardCharsets.UTF_8);
    }

    /**
     * Retrieves the secret key for a specific user from the Android Keystore. If it doesn't exist, it creates a new one.
     *
     * @param userId The ID of the user to create a unique alias.
     * @return The SecretKey for encryption/decryption.
     * @throws Exception if key retrieval or generation fails.
     */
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
                    .setRandomizedEncryptionRequired(true) // Ensures a new IV is used for each encryption
                    .build();

            keyGenerator.init(parameterSpec);
            return keyGenerator.generateKey();
        }

        return ((KeyStore.SecretKeyEntry) keyStore.getEntry(keyAlias, null)).getSecretKey();
    }
}
