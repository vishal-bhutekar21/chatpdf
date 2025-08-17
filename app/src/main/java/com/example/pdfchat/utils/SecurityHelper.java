package com.example.pdfchat.utils;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import android.util.Log;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.IvParameterSpec;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;

/**
 * Helper class for securely storing and retrieving the API key using Android Keystore
 */
public class SecurityHelper {
    
    private static final String TAG = "SecurityHelper";
    private static final String KEYSTORE_PROVIDER = "AndroidKeyStore";
    private static final String KEY_ALIAS = "ChatPdfApiKey";
    private static final String TRANSFORMATION = "AES/CBC/PKCS7Padding";
    private static final String SHARED_PREFS_FILE = "secure_prefs";
    private static final String ENCRYPTED_API_KEY = "encrypted_api_key";
    private static final String IV_KEY = "iv_key";
    
    private final Context context;
    private final SharedPreferences sharedPreferences;
    
    public SecurityHelper(Context context) {
        this.context = context;
        this.sharedPreferences = context.getSharedPreferences(SHARED_PREFS_FILE, Context.MODE_PRIVATE);
    }
    
    /**
     * Encrypts and stores the API key
     */
    public boolean saveApiKey(String apiKey) {
        try {
            SecretKey secretKey = getOrCreateSecretKey();
            
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey);
            
            byte[] iv = cipher.getIV();
            byte[] encryptedData = cipher.doFinal(apiKey.getBytes(StandardCharsets.UTF_8));
            
            String encryptedApiKey = Base64.encodeToString(encryptedData, Base64.DEFAULT);
            String ivString = Base64.encodeToString(iv, Base64.DEFAULT);
            
            sharedPreferences.edit()
                    .putString(ENCRYPTED_API_KEY, encryptedApiKey)
                    .putString(IV_KEY, ivString)
                    .apply();
            
            return true;
        } catch (Exception e) {
            Log.e(TAG, "Error encrypting API key", e);
            return false;
        }
    }
    
    /**
     * Retrieves and decrypts the API key
     */
    public String getApiKey() {
        try {
            String encryptedApiKey = sharedPreferences.getString(ENCRYPTED_API_KEY, null);
            String ivString = sharedPreferences.getString(IV_KEY, null);
            
            if (encryptedApiKey == null || ivString == null) {
                return null;
            }
            
            SecretKey secretKey = getOrCreateSecretKey();
            
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            IvParameterSpec ivParameterSpec = new IvParameterSpec(Base64.decode(ivString, Base64.DEFAULT));
            cipher.init(Cipher.DECRYPT_MODE, secretKey, ivParameterSpec);
            
            byte[] decryptedData = cipher.doFinal(Base64.decode(encryptedApiKey, Base64.DEFAULT));
            return new String(decryptedData, StandardCharsets.UTF_8);
            
        } catch (Exception e) {
            Log.e(TAG, "Error decrypting API key", e);
            return null;
        }
    }
    
    /**
     * Checks if an API key is stored
     */
    public boolean hasApiKey() {
        return sharedPreferences.contains(ENCRYPTED_API_KEY) && 
               sharedPreferences.contains(IV_KEY);
    }
    
    /**
     * Clears the stored API key
     */
    public void clearApiKey() {
        sharedPreferences.edit()
                .remove(ENCRYPTED_API_KEY)
                .remove(IV_KEY)
                .apply();
    }
    
    /**
     * Gets or creates a secret key in the Android Keystore
     */
    private SecretKey getOrCreateSecretKey() throws Exception {
        KeyStore keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER);
        keyStore.load(null);
        
        if (!keyStore.containsAlias(KEY_ALIAS)) {
            KeyGenerator keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER);
            
            KeyGenParameterSpec keyGenParameterSpec = new KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_CBC)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_PKCS7)
                    .setUserAuthenticationRequired(false)
                    .build();
            
            keyGenerator.init(keyGenParameterSpec);
            keyGenerator.generateKey();
        }
        
        return (SecretKey) keyStore.getKey(KEY_ALIAS, null);
    }
    
    /**
     * Validates if the provided string looks like a valid API key
     */
    public static boolean isValidApiKey(String apiKey) {
        if (apiKey == null || apiKey.trim().isEmpty()) {
            return false;
        }
        
        // Basic validation for Gemini API key format
        String trimmedKey = apiKey.trim();
        return trimmedKey.length() >= 30 && trimmedKey.matches("^[A-Za-z0-9_-]+$");
    }
}
