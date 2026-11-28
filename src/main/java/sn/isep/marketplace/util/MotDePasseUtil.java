package sn.isep.marketplace.util;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.KeySpec;
import java.util.Base64;

public final class MotDePasseUtil {
    private static final int ITERATIONS = 65536;
    private static final int KEY_LENGTH = 256;
    private static final SecureRandom RANDOM = new SecureRandom();

    private MotDePasseUtil() {}

    public static String hacher(String motDePasse) {
        byte[] sel = new byte[16];
        RANDOM.nextBytes(sel);
        byte[] hash = pbkdf2(motDePasse.toCharArray(), sel);
        return Base64.getEncoder().encodeToString(sel) + ":" + Base64.getEncoder().encodeToString(hash);
    }

    public static boolean verifier(String motDePasse, String stockage) {
        if (motDePasse == null || stockage == null || !stockage.contains(":")) {
            return false;
        }
        String[] parts = stockage.split(":", 2);
        byte[] sel = Base64.getDecoder().decode(parts[0]);
        byte[] attendu = Base64.getDecoder().decode(parts[1]);
        byte[] actuel = pbkdf2(motDePasse.toCharArray(), sel);
        if (attendu.length != actuel.length) {
            return false;
        }
        int diff = 0;
        for (int i = 0; i < attendu.length; i++) {
            diff |= attendu[i] ^ actuel[i];
        }
        return diff == 0;
    }

    private static byte[] pbkdf2(char[] password, byte[] salt) {
        try {
            KeySpec spec = new PBEKeySpec(password, salt, ITERATIONS, KEY_LENGTH);
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return factory.generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("Erreur hachage PBKDF2", e);
        }
    }
}
