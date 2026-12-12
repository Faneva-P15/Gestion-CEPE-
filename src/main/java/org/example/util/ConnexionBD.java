package org.example.util;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/** Connexion SQLite : la base est un fichier créé automatiquement au premier lancement. */
public class ConnexionBD {

    public static final Path DOSSIER_DONNEES =
            Paths.get(System.getProperty("user.home"), ".gestioncepe");

    private static Connection connection;

    public static Connection getConnection() {
        if (connection == null) {
            try {
                Files.createDirectories(DOSSIER_DONNEES);
                Connection c = DriverManager.getConnection(
                        "jdbc:sqlite:" + DOSSIER_DONNEES.resolve("cepe.db"));
                initialiser(c);
                connection = c;
            } catch (Exception e) {
                System.err.println("Erreur de connexion : " + e.getMessage());
            }
        }
        return connection;
    }

    private static void initialiser(Connection c) throws SQLException {
        try (Statement s = c.createStatement()) {
            s.execute("PRAGMA foreign_keys = ON");
            s.execute("CREATE TABLE IF NOT EXISTS ecole ("
                    + "numEcole TEXT PRIMARY KEY, design TEXT NOT NULL, adresse TEXT)");
            s.execute("CREATE TABLE IF NOT EXISTS eleve ("
                    + "numEleve TEXT PRIMARY KEY, numEcole TEXT NOT NULL REFERENCES ecole(numEcole), "
                    + "nom TEXT NOT NULL, prenom TEXT NOT NULL, dateNaissance TEXT)");
            s.execute("CREATE TABLE IF NOT EXISTS matiere ("
                    + "numMat TEXT PRIMARY KEY, designMat TEXT NOT NULL, coef INTEGER NOT NULL)");
            s.execute("CREATE TABLE IF NOT EXISTS note ("
                    + "anneeScolaire TEXT NOT NULL, numEleve TEXT NOT NULL REFERENCES eleve(numEleve), "
                    + "numMat TEXT NOT NULL REFERENCES matiere(numMat), note REAL NOT NULL, "
                    + "PRIMARY KEY (anneeScolaire, numEleve, numMat))");
            s.execute("CREATE TABLE IF NOT EXISTS utilisateur ("
                    + "login TEXT PRIMARY KEY, motDePasse TEXT NOT NULL, nom TEXT NOT NULL, photo TEXT)");
            // Premier compte, créé seulement s'il n'existe aucun utilisateur
            s.execute("INSERT INTO utilisateur (login, motDePasse, nom) "
                    + "SELECT 'admin', 'admin', 'Administrateur' "
                    + "WHERE NOT EXISTS (SELECT 1 FROM utilisateur)");
        }
    }

    public static void closeConnection() {
        if (connection != null) {
            try {
                connection.close();
                connection = null;
            } catch (SQLException e) {
                System.err.println("Erreur lors de la fermeture : " + e.getMessage());
            }
        }
    }
}
