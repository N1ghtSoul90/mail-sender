package ru.course.mailer;

import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;

@Component
public class CredentialsStore {

    private static final int SALT_LEN = 16;
    private static final int IV_LEN = 12;
    private static final int ITERATIONS = 210_000;
    private static final int KEY_BITS = 256;
    private static final int TAG_BITS = 128;
    private static final SecureRandom RANDOM = new SecureRandom();

    public record Credentials(String login, String password) {
    }

    public void save(Path file, Credentials credentials, char[] masterPassword)
            throws GeneralSecurityException, IOException {
        byte[] salt = new byte[SALT_LEN];
        byte[] iv = new byte[IV_LEN];
        RANDOM.nextBytes(salt);
        RANDOM.nextBytes(iv);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, deriveKey(masterPassword, salt), new GCMParameterSpec(TAG_BITS, iv));
        String plain = credentials.login() + "\n" + credentials.password();
        byte[] encrypted = cipher.doFinal(plain.getBytes(StandardCharsets.UTF_8));

        ByteBuffer buffer = ByteBuffer.allocate(SALT_LEN + IV_LEN + encrypted.length);
        buffer.put(salt).put(iv).put(encrypted);

        Path parent = file.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.writeString(file, Base64.getEncoder().encodeToString(buffer.array()), StandardCharsets.UTF_8);
    }

    public Credentials load(Path file, char[] masterPassword)
            throws GeneralSecurityException, IOException {
        byte[] data = Base64.getDecoder().decode(Files.readString(file, StandardCharsets.UTF_8).trim());
        if (data.length <= SALT_LEN + IV_LEN) {
            throw new GeneralSecurityException("Файл с учётными данными повреждён");
        }
        byte[] salt = new byte[SALT_LEN];
        byte[] iv = new byte[IV_LEN];
        ByteBuffer buffer = ByteBuffer.wrap(data);
        buffer.get(salt).get(iv);
        byte[] encrypted = new byte[buffer.remaining()];
        buffer.get(encrypted);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, deriveKey(masterPassword, salt), new GCMParameterSpec(TAG_BITS, iv));
        byte[] plain;
        try {
            plain = cipher.doFinal(encrypted);
        } catch (GeneralSecurityException e) {
            throw new GeneralSecurityException("Неверный мастер-пароль или файл повреждён", e);
        }

        String[] parts = new String(plain, StandardCharsets.UTF_8).split("\n", 2);
        if (parts.length != 2) {
            throw new GeneralSecurityException("Неверный формат учётных данных");
        }
        return new Credentials(parts[0], parts[1]);
    }

    private SecretKey deriveKey(char[] masterPassword, byte[] salt) throws GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(masterPassword, salt, ITERATIONS, KEY_BITS);
        try {
            byte[] key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            return new SecretKeySpec(key, "AES");
        } finally {
            spec.clearPassword();
        }
    }
}
