package org.example.dao;

import org.example.model.Ecole;
import org.example.util.ConnexionBD;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class EcoleDAO {

    // CREATE
    public void create(Ecole ecole) {
        String sql = "INSERT INTO ecole (numEcole, design, adresse) VALUES (?, ?, ?)";
        try (PreparedStatement stmt = ConnexionBD.getConnection().prepareStatement(sql)) {
            stmt.setString(1, ecole.getNumEcole());
            stmt.setString(2, ecole.getDesign());
            stmt.setString(3, ecole.getAdresse());
            stmt.executeUpdate();
            System.out.println("École ajoutée avec succès.");
        } catch (SQLException e) {
            System.err.println("Erreur lors de l'ajout de l'école : " + e.getMessage());
        }
    }

    // READ - tous
    public List<Ecole> findAll() {
        List<Ecole> ecoles = new ArrayList<>();
        String sql = "SELECT * FROM ecole";
        try (Statement stmt = ConnexionBD.getConnection().createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                Ecole ecole = new Ecole(
                        rs.getString("numEcole"),
                        rs.getString("design"),
                        rs.getString("adresse")
                );
                ecoles.add(ecole);
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la récupération des écoles : " + e.getMessage());
        }
        return ecoles;
    }

    // READ - par id
    public Ecole findById(String numEcole) {
        String sql = "SELECT * FROM ecole WHERE numEcole = ?";
        try (PreparedStatement stmt = ConnexionBD.getConnection().prepareStatement(sql)) {
            stmt.setString(1, numEcole);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return new Ecole(
                        rs.getString("numEcole"),
                        rs.getString("design"),
                        rs.getString("adresse")
                );
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la recherche de l'école : " + e.getMessage());
        }
        return null;
    }

    // UPDATE (ancienNumEcole = clé actuelle en base ; ecole contient éventuellement un nouveau numéro)
    public void update(String ancienNumEcole, Ecole ecole) {
        try {
            var conn = ConnexionBD.getConnection();
            boolean numChange = ancienNumEcole != null && !ancienNumEcole.equals(ecole.getNumEcole());

            if (numChange) {
                // 1) Créer la nouvelle ligne école (pour satisfaire la FK des élèves)
                try (PreparedStatement ins = conn.prepareStatement(
                        "INSERT INTO ecole (numEcole, design, adresse) VALUES (?, ?, ?)")) {
                    ins.setString(1, ecole.getNumEcole());
                    ins.setString(2, ecole.getDesign());
                    ins.setString(3, ecole.getAdresse());
                    ins.executeUpdate();
                }
                // 2) Basculer les élèves vers le nouveau numéro
                try (PreparedStatement stmtEleves = conn.prepareStatement(
                        "UPDATE eleve SET numEcole = ? WHERE numEcole = ?")) {
                    stmtEleves.setString(1, ecole.getNumEcole());
                    stmtEleves.setString(2, ancienNumEcole);
                    stmtEleves.executeUpdate();
                }
                // 3) Supprimer l'ancienne ligne école
                try (PreparedStatement del = conn.prepareStatement(
                        "DELETE FROM ecole WHERE numEcole = ?")) {
                    del.setString(1, ancienNumEcole);
                    del.executeUpdate();
                }
            } else {
                // Même numéro : simple mise à jour design / adresse
                try (PreparedStatement stmt = conn.prepareStatement(
                        "UPDATE ecole SET design = ?, adresse = ? WHERE numEcole = ?")) {
                    stmt.setString(1, ecole.getDesign());
                    stmt.setString(2, ecole.getAdresse());
                    stmt.setString(3, ancienNumEcole);
                    stmt.executeUpdate();
                }
            }
            System.out.println("École modifiée avec succès.");
        } catch (SQLException e) {
            System.err.println("Erreur lors de la modification de l'école : " + e.getMessage());
            throw new RuntimeException("Impossible de modifier l'école : " + e.getMessage(), e);
        }
    }

    /** @deprecated utiliser update(ancienNumEcole, ecole) */
    public void update(Ecole ecole) {
        update(ecole.getNumEcole(), ecole);
    }

    // DELETE
    public void delete(String numEcole) {
        String sql = "DELETE FROM ecole WHERE numEcole = ?";
        try (PreparedStatement stmt = ConnexionBD.getConnection().prepareStatement(sql)) {
            stmt.setString(1, numEcole);
            stmt.executeUpdate();
            System.out.println("École supprimée avec succès.");
        } catch (SQLException e) {
            System.err.println("Erreur lors de la suppression de l'école : " + e.getMessage());
        }
    }
}
