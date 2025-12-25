package com.example.bankcards.util;

import lombok.extern.slf4j.Slf4j;
import org.jasypt.util.text.AES256TextEncryptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Random;

@Component
@Slf4j
public class EncryptionUtil {

    private final AES256TextEncryptor encryptor;

    public EncryptionUtil(@Value("${app.encryption.key}") String encryptionKey) {
        this.encryptor = new AES256TextEncryptor();
        this.encryptor.setPassword(encryptionKey);
    }

    public String encrypt(String plainText) {
        try {
            return encryptor.encrypt(plainText);
        } catch (Exception e) {
            log.error("Error encrypting text", e);
            throw new RuntimeException("Encryption failed");
        }
    }

    public String decrypt(String encryptedText) {
        try {
            return encryptor.decrypt(encryptedText);
        } catch (Exception e) {
            log.error("Error decrypting text", e);
            throw new RuntimeException("Decryption failed");
        }
    }

    public static String generateHash(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            throw new RuntimeException("Error generating hash", e);
        }
    }

    public static String maskCardNumber(String cardNumber) {
        if (cardNumber == null || cardNumber.length() < 4) {
            return "****";
        }
        String lastFour = cardNumber.substring(cardNumber.length() - 4);
        return "**** **** **** " + lastFour;
    }

    public static String generateCardNumber() {
        // Генерация валидного номера карты
        Random random = new Random();
        StringBuilder sb = new StringBuilder();

        // Начинаем с 4 (Visa) или 5 (MasterCard)
        int firstDigit = random.nextBoolean() ? 4 : 5;
        sb.append(firstDigit);

        // Генерируем следующие 14 цифр
        for (int i = 0; i < 14; i++) {
            sb.append(random.nextInt(10));
        }

        // Добавляем контрольную цифру
        String number = sb.toString();
        int sum = 0;
        boolean alternate = false;
        for (int i = number.length() - 1; i >= 0; i--) {
            int n = Integer.parseInt(number.substring(i, i + 1));
            if (alternate) {
                n *= 2;
                if (n > 9) {
                    n = (n % 10) + 1;
                }
            }
            sum += n;
            alternate = !alternate;
        }

        int checkDigit = (10 - (sum % 10)) % 10;
        return number + checkDigit;
    }
}