package org.example.dao;

import org.example.model.Utilisateur;
import org.example.util.ConnexionBD;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class UtilisateurDAO {

    // Vérifie les identifiants ; retourne l'utilisateur si valide, sinon null
    public Utilisateur verifierIdentifiants(String login, String motDePasse) {
        String sql = "SELECT * FROM utilisateur WHERE login = ? AND motDePasse = ?";
        try (PreparedStatement stmt = ConnexionBD.getConnection().prepareStatement(sql)) {
            stmt.setString(1, login);
            stmt.setString(2, motDePasse);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return mapper(rs);
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la vérification des identifiants : " + e.getMessage());
        }
        return null;
    }

    public void create(Utilisateur utilisateur) {
        String sql = "INSERT INTO utilisateur (login, motDePasse, nom, photo) VALUES (?, ?, ?, ?)";
        try (PreparedStatement stmt = ConnexionBD.getConnection().prepareStatement(sql)) {
            stmt.setString(1, utilisateur.getLogin());
            stmt.setString(2, utilisateur.getMotDePasse());
            stmt.setString(3, utilisateur.getNom());
            stmt.setString(4, utilisateur.getPhoto());
            stmt.executeUpdate();
            System.out.println("Utilisateur ajouté avec succès.");
        } catch (SQLException e) {
            throw new RuntimeException(e.getMessage());
        }
    }

    public List<Utilisateur> findAll() {
        List<Utilisateur> utilisateurs = new ArrayList<>();
        String sql = "SELECT * FROM utilisateur";
        try (Statement stmt = ConnexionBD.getConnection().createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                utilisateurs.add(mapper(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la récupération des utilisateurs : " + e.getMessage());
        }
        return utilisateurs;
    }

    public void update(Utilisateur utilisateur) {
        String sql = "UPDATE utilisateur SET motDePasse = ?, nom = ?, photo = ? WHERE login = ?";
        try (PreparedStatement stmt = ConnexionBD.getConnection().prepareStatement(sql)) {
            stmt.setString(1, utilisateur.getMotDePasse());
            stmt.setString(2, utilisateur.getNom());
            stmt.setString(3, utilisateur.getPhoto());
            stmt.setString(4, utilisateur.getLogin());
            stmt.executeUpdate();
            System.out.println("Utilisateur modifié avec succès.");
        } catch (SQLException e) {
            throw new RuntimeException(e.getMessage());
        }
    }

    /**
     * Met à jour uniquement le nom affiché et/ou la photo de profil d'un utilisateur,
     * sans toucher au mot de passe. Utilisé par l'écran principal (profil en bas de la sidebar).
     */
    public void updateProfil(String login, String nouveauNom, String nouveauCheminPhoto) {
        String sql = "UPDATE utilisateur SET nom = ?, photo = ? WHERE login = ?";
        try (PreparedStatement stmt = ConnexionBD.getConnection().prepareStatement(sql)) {
            stmt.setString(1, nouveauNom);
            stmt.setString(2, nouveauCheminPhoto);
            stmt.setString(3, login);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e.getMessage());
        }
    }

    public void delete(String login) {
        String sql = "DELETE FROM utilisateur WHERE login = ?";
        try (PreparedStatement stmt = ConnexionBD.getConnection().prepareStatement(sql)) {
            stmt.setString(1, login);
            stmt.executeUpdate();
            System.out.println("Utilisateur supprimé avec succès.");
        } catch (SQLException e) {
            throw new RuntimeException(e.getMessage());
        }
    }

    // Construit un Utilisateur à partir d'une ligne de résultat.
    private Utilisateur mapper(ResultSet rs) throws SQLException {
        String photo = null;
        try {
            photo = rs.getString("photo");
        } catch (SQLException ignored) {
            // La colonne "photo" n'existe pas encore dans la base : exécuter la migration fournie.
        }
        return new Utilisateur(
                rs.getString("login"),
                rs.getString("motDePasse"),
                rs.getString("nom"),
                photo
        );
    }
}
