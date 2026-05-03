package bib.ktz.dao;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;


public final class DatabaseConnection {

    private static DatabaseConnection instance;
    private Connection connection;

    private String url;
    private String login;
    private String password;

    private DatabaseConnection() {
        chargerConfiguration();
        connecter();
    }

    public static DatabaseConnection getInstance() {
        if (instance == null) {
            instance = new DatabaseConnection();
        }
        return instance;
    }

    private void chargerConfiguration() {
        Properties config = new Properties();
        try (InputStream inputStream = getClass().getClassLoader().getResourceAsStream("FichierConfig.properties")) {
            if (inputStream == null) {
                throw new IOException("FichierConfig.properties non trouvé dans le classpath");
            }
            config.load(inputStream);
            this.url = config.getProperty("jdbc.url");
            this.login = config.getProperty("jdbc.login");
            this.password = config.getProperty("jdbc.password");
            // Charger le driver MySQL
            Class.forName(config.getProperty("pilote"));
        } catch (IOException e) {
            throw new RuntimeException("Impossible de lire FichierConfig.properties : " + e.getMessage());
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("Driver MySQL introuvable. Vérifiez le fichier JAR dans /lib : " + e.getMessage());
        }
    }

 
    private void connecter() {
        try {
            this.connection = DriverManager.getConnection(url, login, password);
            System.out.println("✓ Connexion à la base de données établie avec succès.");
        } catch (SQLException e) {
            throw new RuntimeException("Échec de connexion à MySQL. Vérifiez que le serveur est démarré.\n"
                    + "Détail : " + e.getMessage());
        }
    }

    
    public Connection getConnection() {
        try {
            // Vérifie si la connexion est encore valide (timeout au bout de 5 secondes)
            if (connection == null || !connection.isValid(5)) {
                System.out.println("⚠ Connexion perdue, reconnexion en cours...");
                connecter();
            }
        } catch (SQLException e) {
            connecter(); // Tentative de reconnexion
        }
        return connection;
    }

    
    public void fermer() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                System.out.println("✓ Connexion à la base de données fermée.");
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la fermeture de la connexion : " + e.getMessage());
        }
    }
}
