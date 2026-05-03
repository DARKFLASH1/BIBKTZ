package bib.ktz.util;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;


public class HashUtil {

    
    public static String hasher(String motDePasse) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(motDePasse.getBytes());

            // Convertir les bytes en hexadécimal lisible
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();

        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Algorithme SHA-256 non disponible : " + e.getMessage());
        }
    }

   
    public static boolean verifier(String motDePasseBrut, String hashStocke) {
        return hasher(motDePasseBrut).equals(hashStocke);
    }
}
