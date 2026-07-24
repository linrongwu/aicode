package com.example.core.llm;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermission;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * API Key 安全存储
 *
 * 安全措施：
 * 1. AES-GCM 加密存储（机器密钥）
 * 2. 文件权限限制（仅当前用户可读写）
 * 3. 原子写入（先写临时文件再重命名）
 * 4. 密钥缓存（避免重复解密）
 */
public class ApiKeyStore {

    private static final String DEFAULT_DIR = System.getProperty("user.home") + "/.aicode";
    private static final String KEYS_FILE = "keys.json";
    private static final String ENCRYPTED_KEYS_FILE = "keys.enc";
    private static final String KEY_ALIAS = "aicode-key-store";

    private final Path keysDir;
    private final ObjectMapper objectMapper;
    private final Map<String, String> keys = new ConcurrentHashMap<>();
    private SecretKey encryptionKey;

    public ApiKeyStore() {
        this(DEFAULT_DIR);
    }

    public ApiKeyStore(String dir) {
        this.keysDir = Path.of(dir);
        this.objectMapper = new ObjectMapper();
        this.encryptionKey = loadOrCreateEncryptionKey();
        loadKeys();
    }

    public Optional<String> getKey(String provider) {
        return Optional.ofNullable(keys.get(provider));
    }

    public void saveKey(String provider, String apiKey) {
        keys.put(provider, apiKey);
        persistKeys();
    }

    public boolean hasKey(String provider) {
        return keys.containsKey(provider) && !keys.get(provider).isBlank();
    }

    public void removeKey(String provider) {
        keys.remove(provider);
        persistKeys();
    }

    private void loadKeys() {
        Path encryptedPath = keysDir.resolve(ENCRYPTED_KEYS_FILE);
        if (!Files.exists(encryptedPath)) {
            // 尝试从旧的明文文件迁移
            migrateFromPlaintext();
            return;
        }
        try {
            byte[] encrypted = Files.readAllBytes(encryptedPath);
            String base64Str = new String(encrypted);
            String decrypted = decrypt(base64Str);
            Map<String, String> loaded = objectMapper.readValue(decrypted, new TypeReference<>() {});
            keys.putAll(loaded);
        } catch (Exception e) {
            // 文件损坏时忽略
        }
    }

    private void migrateFromPlaintext() {
        Path plainPath = keysDir.resolve(KEYS_FILE);
        if (!Files.exists(plainPath)) return;
        try {
            byte[] data = Files.readAllBytes(plainPath);
            Map<String, String> loaded = objectMapper.readValue(data, new TypeReference<>() {});
            keys.putAll(loaded);
            // 加密保存后删除明文
            persistKeys();
            Files.deleteIfExists(plainPath);
        } catch (IOException ignored) {}
    }

    private void persistKeys() {
        try {
            Files.createDirectories(keysDir);
            setDirectoryPermissions();

            String json = objectMapper.writeValueAsString(keys);
            String encrypted = encrypt(json);

            Path target = keysDir.resolve(ENCRYPTED_KEYS_FILE);
            Path temp = keysDir.resolve(ENCRYPTED_KEYS_FILE + ".tmp");

            // 原子写入
            Files.write(temp, Base64.getEncoder().encode(encrypted.getBytes()));
            setFilePermissions(temp);
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (Exception e) {
            try { Files.deleteIfExists(keysDir.resolve(ENCRYPTED_KEYS_FILE + ".tmp")); } catch (IOException ignored) {}
        }
    }

    private void setDirectoryPermissions() {
        try {
            if (!System.getProperty("os.name").toLowerCase().contains("win")) {
                Files.setPosixFilePermissions(keysDir, Set.of(
                    PosixFilePermission.OWNER_READ,
                    PosixFilePermission.OWNER_WRITE,
                    PosixFilePermission.OWNER_EXECUTE
                ));
            }
        } catch (Exception ignored) {}
    }

    private void setFilePermissions(Path file) {
        try {
            if (!System.getProperty("os.name").toLowerCase().contains("win")) {
                Files.setPosixFilePermissions(file, Set.of(
                    PosixFilePermission.OWNER_READ,
                    PosixFilePermission.OWNER_WRITE
                ));
            }
        } catch (Exception ignored) {}
    }

    // ========== AES-GCM 加密 ==========

    private SecretKey loadOrCreateEncryptionKey() {
        Path keyPath = keysDir.resolve(".key");
        try {
            Files.createDirectories(keysDir);
            if (Files.exists(keyPath)) {
                byte[] keyBytes = Files.readAllBytes(keyPath);
                return new javax.crypto.spec.SecretKeySpec(keyBytes, "AES");
            }
            // 生成新密钥
            KeyGenerator keyGen = KeyGenerator.getInstance("AES");
            keyGen.init(256, new SecureRandom());
            SecretKey key = keyGen.generateKey();
            Files.write(keyPath, key.getEncoded());
            setFilePermissions(keyPath);
            return key;
        } catch (Exception e) {
            throw new RuntimeException("Failed to initialize encryption key", e);
        }
    }

    private String encrypt(String plaintext) {
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            byte[] iv = new byte[12];
            new SecureRandom().nextBytes(iv);
            cipher.init(Cipher.ENCRYPT_MODE, encryptionKey, new GCMParameterSpec(128, iv));
            byte[] encrypted = cipher.doFinal(plaintext.getBytes());
            // IV + 密文
            byte[] combined = new byte[iv.length + encrypted.length];
            System.arraycopy(iv, 0, combined, 0, iv.length);
            System.arraycopy(encrypted, 0, combined, iv.length, encrypted.length);
            return Base64.getEncoder().encodeToString(combined);
        } catch (Exception e) {
            throw new RuntimeException("Encryption failed", e);
        }
    }

    private String decrypt(String ciphertext) {
        try {
            byte[] combined = Base64.getDecoder().decode(ciphertext);
            byte[] iv = new byte[12];
            byte[] encrypted = new byte[combined.length - 12];
            System.arraycopy(combined, 0, iv, 0, 12);
            System.arraycopy(combined, 12, encrypted, 0, encrypted.length);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, encryptionKey, new GCMParameterSpec(128, iv));
            return new String(cipher.doFinal(encrypted));
        } catch (Exception e) {
            throw new RuntimeException("Decryption failed", e);
        }
    }
}
