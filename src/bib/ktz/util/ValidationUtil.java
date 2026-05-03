package bib.ktz.util;

public class ValidationUtil {

    public static boolean emailValide(String email) {
        if (email == null || email.isEmpty()) return false;
        return email.matches("^[\\w.-]+@[\\w.-]+\\.[a-zA-Z]{2,}$");
    }

    public static boolean nonVide(String valeur) {
        return valeur != null && !valeur.trim().isEmpty();
    }

    public static boolean estNonNulle(Object obj) {
		return obj != null;
	}
    public static boolean isbnValide(String isbn) {
        if (isbn == null) return false;
        // On supprime les tirets pour la vérification de longueur
        String chiffres = isbn.replace("-", "");
        return chiffres.length() == 10 || chiffres.length() == 13;
    }
}
