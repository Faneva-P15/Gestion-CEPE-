package org.example.dao;


import org.example.model.Note;
import org.example.util.ConnexionBD;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class NoteDAO {

    public void create(Note note) {
        String sql = "INSERT INTO note (anneeScolaire, numEleve, numMat, note) VALUES (?, ?, ?, ?)";
        try (PreparedStatement stmt = ConnexionBD.getConnection().prepareStatement(sql)) {
            stmt.setString(1, note.getAnneeScolaire());
            stmt.setString(2, note.getNumEleve());
            stmt.setString(3, note.getNumMat());
            stmt.setDouble(4, note.getNote());
            stmt.executeUpdate();
            System.out.println("Note ajoutée avec succès.");
        } catch (SQLException e) {
            System.err.println("Erreur lors de l'ajout de la note : " + e.getMessage());
        }
    }

    public List<Note> findAll() {
        List<Note> notes = new ArrayList<>();
        String sql = "SELECT * FROM note";
        try (Statement stmt = ConnexionBD.getConnection().createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                notes.add(new Note(
                        rs.getString("anneeScolaire"),
                        rs.getString("numEleve"),
                        rs.getString("numMat"),
                        rs.getDouble("note")
                ));
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la récupération des notes : " + e.getMessage());
        }
        return notes;
    }

    // Toutes les notes d'un élève pour une année donnée (utile pour le relevé PDF)
    public List<Note> findByEleveEtAnnee(String numEleve, String anneeScolaire) {
        List<Note> notes = new ArrayList<>();
        String sql = "SELECT * FROM note WHERE numEleve = ? AND anneeScolaire = ?";
        try (PreparedStatement stmt = ConnexionBD.getConnection().prepareStatement(sql)) {
            stmt.setString(1, numEleve);
            stmt.setString(2, anneeScolaire);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                notes.add(new Note(
                        rs.getString("anneeScolaire"),
                        rs.getString("numEleve"),
                        rs.getString("numMat"),
                        rs.getDouble("note")
                ));
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la récupération des notes : " + e.getMessage());
        }
        return notes;
    }

    public void update(Note note) {
        String sql = "UPDATE note SET note = ? WHERE anneeScolaire = ? AND numEleve = ? AND numMat = ?";
        try (PreparedStatement stmt = ConnexionBD.getConnection().prepareStatement(sql)) {
            stmt.setDouble(1, note.getNote());
            stmt.setString(2, note.getAnneeScolaire());
            stmt.setString(3, note.getNumEleve());
            stmt.setString(4, note.getNumMat());
            stmt.executeUpdate();
            System.out.println("Note modifiée avec succès.");
        } catch (SQLException e) {
            System.err.println("Erreur lors de la modification de la note : " + e.getMessage());
        }
    }

    public void delete(String anneeScolaire, String numEleve, String numMat) {
        String sql = "DELETE FROM note WHERE anneeScolaire = ? AND numEleve = ? AND numMat = ?";
        try (PreparedStatement stmt = ConnexionBD.getConnection().prepareStatement(sql)) {
            stmt.setString(1, anneeScolaire);
            stmt.setString(2, numEleve);
            stmt.setString(3, numMat);
            stmt.executeUpdate();
            System.out.println("Note supprimée avec succès.");
        } catch (SQLException e) {
            System.err.println("Erreur lors de la suppression de la note : " + e.getMessage());
        }
    }

    /** Vérifie si une note existe déjà pour cet élève / matière / année. */
    public boolean exists(String anneeScolaire, String numEleve, String numMat) {
        String sql = "SELECT 1 FROM note WHERE anneeScolaire = ? AND numEleve = ? AND numMat = ? LIMIT 1";
        try (PreparedStatement stmt = ConnexionBD.getConnection().prepareStatement(sql)) {
            stmt.setString(1, anneeScolaire);
            stmt.setString(2, numEleve);
            stmt.setString(3, numMat);
            ResultSet rs = stmt.executeQuery();
            return rs.next();
        } catch (SQLException e) {
            System.err.println("Erreur exists note : " + e.getMessage());
            return false;
        }
    }

    /** Crée ou met à jour la note (pratique pour la saisie groupée par élève). */
    public void saveOrUpdate(Note note) {
        if (exists(note.getAnneeScolaire(), note.getNumEleve(), note.getNumMat())) {
            update(note);
        } else {
            create(note);
        }
    }

    /** Supprime toutes les notes d'un élève pour une année. */
    public void deleteByEleveEtAnnee(String numEleve, String anneeScolaire) {
        String sql = "DELETE FROM note WHERE numEleve = ? AND anneeScolaire = ?";
        try (PreparedStatement stmt = ConnexionBD.getConnection().prepareStatement(sql)) {
            stmt.setString(1, numEleve);
            stmt.setString(2, anneeScolaire);
            stmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Erreur suppression notes élève : " + e.getMessage());
        }
    }
}
