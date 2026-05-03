package bib.ktz.model;

public class Livre {

    private int id;
    private String titre;
    private String auteur;
    private String edition;
    private String isbn;            
    private String categorie;
    private String langue;
    private int anneePublication;   

    public Livre() {}

    public Livre(int id, String titre, String auteur, String edition,
                 String isbn, String categorie, String langue, int anneePublication) {
        this.id = id;
        this.titre = titre;
        this.auteur = auteur;
        this.edition = edition;
        this.isbn = isbn;
        this.categorie = categorie;
        this.langue = langue;
        this.anneePublication = anneePublication;
    }


    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getTitre() { return titre; }
    public void setTitre(String titre) { 
    	if (titre == null || titre.trim().isEmpty() || titre.length() > 255) {
			throw new IllegalArgumentException("Le titre du livre ne peut pas être vide.");
		}
    	this.titre = titre;
    	}

    public String getAuteur() { return auteur; }
    public void setAuteur(String auteur) { this.auteur = auteur; }

    public String getEdition() { return edition; }
    public void setEdition(String edition) { this.edition = edition; }

    public String getIsbn() { return isbn; }
    public void setIsbn(String isbn) { this.isbn = isbn; }

    public String getCategorie() { return categorie; }
    public void setCategorie(String categorie) { this.categorie = categorie; }

    public String getLangue() { return langue; }
    public void setLangue(String langue) { this.langue = langue; }

    public int getAnneePublication() { return anneePublication; }
    public void setAnneePublication(int anneePublication) { this.anneePublication = anneePublication; }

    @Override
    public String toString() {
        return "Livre{id=" + id + ", titre='" + titre + "', auteur='" + auteur
                + "', isbn='" + isbn + "'}";
    }
}
