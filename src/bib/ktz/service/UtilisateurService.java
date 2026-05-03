package bib.ktz.service;

import java.util.List;

import bib.ktz.dao.UtilisateurDAO;
import bib.ktz.model.Utilisateur;
import bib.ktz.util.HashUtil;
import bib.ktz.util.ValidationUtil;


public class UtilisateurService {

    private UtilisateurDAO utilisateurDAO;

    public UtilisateurService() {
        this.utilisateurDAO = new UtilisateurDAO();
    }
    
    public Utilisateur inscrireUtilisateur(Utilisateur utilisateur, 
            String motDePasse) 
            throws Exception {
// Etape 1 : vérifier que l'email n'existe pas déjà
    	if (!ValidationUtil.emailValide(utilisateur.getEmail())) {
    		throw new Exception("L'adresse email '" + utilisateur.getEmail() + "' n'est pas valide.");
    	}
		if (motDePasse == null || motDePasse.length() < 6) {
			throw new Exception("Le mot de passe doit contenir au moins 6 caractères.");
		}
		if (utilisateurDAO.trouverParEmail(utilisateur.getEmail()) != null) {
			throw new Exception("Un compte avec cet email existe déjà.");
		}

// Etape 2 : hasher le mot de passe
		utilisateur.setMotDePasse(HashUtil.hasher(motDePasse));

// Etape 3 : sauvegarder
		utilisateurDAO.ajouter(utilisateur);
		

    	return utilisateur;
    }

    public Utilisateur connecter(String identifiant, String motDePasse) throws Exception {
        // Étape 1 : Chercher l'utilisateur par identifiant
        Utilisateur utilisateur = utilisateurDAO.trouverParIdentifiant(identifiant);
        if (utilisateur == null) {
            return null; // Identifiant inexistant
        }

        // Étape 2 : Vérifier le mot de passe en le comparant au hash
        if (HashUtil.verifier(motDePasse, utilisateur.getMotDePasse())) {
            return utilisateur; // Connexion réussie
        }
        return null; // Mot de passe incorrect
    }

    public List<Utilisateur> getTousLesUtilisateurs() throws Exception {
        return utilisateurDAO.trouverTous();
    }

    public void modifierUtilisateur(Utilisateur utilisateur) throws Exception {
        if (!ValidationUtil.emailValide(utilisateur.getEmail())) {
            throw new Exception("Email invalide.");
        }
        utilisateurDAO.modifier(utilisateur);
    }

    public void supprimerUtilisateur(int id) throws Exception {
        utilisateurDAO.supprimer(id);
    }
    public Utilisateur creerCompte(Utilisateur utilisateur, String motDePasseBrut) throws Exception {
        if (!ValidationUtil.emailValide(utilisateur.getEmail())) {
            throw new Exception("L'adresse email '" + utilisateur.getEmail() + "' n'est pas valide.");
        }
        if (motDePasseBrut == null || motDePasseBrut.length() < 6) {
            throw new Exception("Le mot de passe doit contenir au moins 6 caractères.");
        }

        // Hasher le mot de passe avant stockage
        utilisateur.setMotDePasse(HashUtil.hasher(motDePasseBrut));

        return utilisateurDAO.ajouter(utilisateur);
    }
}
