package org.example.dao;


import org.example.model.Matiere;
import org.example.util.ConnexionBD;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class MatiereDAO {

    public void create(Matiere matiere) {
        String sql = "INSERT INTO matiere (numMat, designMat, coef) VALUES (?, ?, ?)";
        try (PreparedStatement stmt = ConnexionBD.getConnection().prepareStatement(sql)) {
            stmt.setString(1, matiere.getNumMat());
            stmt.setString(2, matiere.getDesignMat());
            stmt.setInt(3, matiere.getCoef());
            stmt.executeUpdate();
            System.out.println("Matière ajoutée avec succès.");
        } catch (SQLException e) {
            System.err.println("Erreur lors de l'ajout de la matière : " + e.getMessage());
        }
    }

    public List<Matiere> findAll() {
        List<Matiere> matieres = new ArrayList<>();
        String sql = "SELECT * FROM matiere";
        try (Statement stmt = ConnexionBD.getConnection().createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                matieres.add(new Matiere(
                        rs.getString("numMat"),
                        rs.getString("designMat"),
                        rs.getInt("coef")
                ));
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la récupération des matières : " + e.getMessage());
        }
        return matieres;
    }

    public Matiere findById(String numMat) {
        String sql = "SELECT * FROM matiere WHERE numMat = ?";
        try (PreparedStatement stmt = ConnexionBD.getConnection().prepareStatement(sql)) {
            stmt.setString(1, numMat);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return new Matiere(
                        rs.getString("numMat"),
                        rs.getString("designMat"),
                        rs.getInt("coef")
                );
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la recherche de la matière : " + e.getMessage());
        }
        return null;
    }

    public void update(String ancienNumMat, Matiere matiere) {
        try {
            var conn = ConnexionBD.getConnection();
            boolean numChange = ancienNumMat != null && !ancienNumMat.equals(matiere.getNumMat());

            if (numChange) {
                try (PreparedStatement ins = conn.prepareStatement(
                        "INSERT INTO matiere (numMat, designMat, coef) VALUES (?, ?, ?)")) {
                    ins.setString(1, matiere.getNumMat());
                    ins.setString(2, matiere.getDesignMat());
                    ins.setInt(3, matiere.getCoef());
                    ins.executeUpdate();
                }
                try (PreparedStatement stmtNotes = conn.prepareStatement(
                        "UPDATE note SET numMat = ? WHERE numMat = ?")) {
                    stmtNotes.setString(1, matiere.getNumMat());
                    stmtNotes.setString(2, ancienNumMat);
                    stmtNotes.executeUpdate();
                }
                try (PreparedStatement del = conn.prepareStatement(
                        "DELETE FROM matiere WHERE numMat = ?")) {
                    del.setString(1, ancienNumMat);
                    del.executeUpdate();
                }
            } else {
                try (PreparedStatement stmt = conn.prepareStatement(
                        "UPDATE matiere SET designMat = ?, coef = ? WHERE numMat = ?")) {
                    stmt.setString(1, matiere.getDesignMat());
                    stmt.setInt(2, matiere.getCoef());
                    stmt.setString(3, ancienNumMat);
                    stmt.executeUpdate();
                }
            }
            System.out.println("Matière modifiée avec succès.");
        } catch (SQLException e) {
            System.err.println("Erreur lors de la modification de la matière : " + e.getMessage());
            throw new RuntimeException("Impossible de modifier la matière : " + e.getMessage(), e);
        }
    }

    /** @deprecated utiliser update(ancienNumMat, matiere) */
    public void update(Matiere matiere) {
        update(matiere.getNumMat(), matiere);
    }


    /** Supprime toutes les matières (et les notes associées). */
    public void deleteAll() {
        try {
            var conn = ConnexionBD.getConnection();
            try (var stmt = conn.createStatement()) {
                stmt.executeUpdate("DELETE FROM note");
                stmt.executeUpdate("DELETE FROM matiere");
            }
            System.out.println("Toutes les matières (et notes liées) ont été supprimées.");
        } catch (SQLException e) {
            throw new RuntimeException("Impossible de tout supprimer : " + e.getMessage(), e);
        }
    }

    public void delete(String numMat) {
        try {
            var conn = ConnexionBD.getConnection();
            // Supprimer d'abord les notes liées à cette matière
            try (PreparedStatement stmtNotes = conn.prepareStatement("DELETE FROM note WHERE numMat = ?")) {
                stmtNotes.setString(1, numMat);
                stmtNotes.executeUpdate();
            }
            try (PreparedStatement stmt = conn.prepareStatement("DELETE FROM matiere WHERE numMat = ?")) {
                stmt.setString(1, numMat);
                stmt.executeUpdate();
            }
            System.out.println("Matière supprimée avec succès.");
        } catch (SQLException e) {
            throw new RuntimeException(e.getMessage());
        }
    }

}
