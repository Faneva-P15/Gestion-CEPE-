package org.example.dao;

import org.example.model.Eleve;
import org.example.util.ConnexionBD;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class EleveDAO {

    public void create(Eleve eleve) {
        String sql = "INSERT INTO eleve (numEleve, numEcole, nom, prenom, dateNaissance) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement stmt = ConnexionBD.getConnection().prepareStatement(sql)) {
            stmt.setString(1, eleve.getNumEleve());
            stmt.setString(2, eleve.getNumEcole());
            stmt.setString(3, eleve.getNom());
            stmt.setString(4, eleve.getPrenom());
            if (eleve.getDateNaissance() != null) {
                stmt.setString(5, eleve.getDateNaissance().toString());
            } else {
                stmt.setNull(5, java.sql.Types.VARCHAR);
            }
            stmt.executeUpdate();
            System.out.println("Élève ajouté avec succès.");
        } catch (SQLException e) {
            // Fallback si la colonne dateNaissance n'existe pas encore
            try {
                String sql2 = "INSERT INTO eleve (numEleve, numEcole, nom, prenom) VALUES (?, ?, ?, ?)";
                try (PreparedStatement stmt = ConnexionBD.getConnection().prepareStatement(sql2)) {
                    stmt.setString(1, eleve.getNumEleve());
                    stmt.setString(2, eleve.getNumEcole());
                    stmt.setString(3, eleve.getNom());
                    stmt.setString(4, eleve.getPrenom());
                    stmt.executeUpdate();
                }
            } catch (SQLException e2) {
                System.err.println("Erreur lors de l'ajout de l'élève : " + e2.getMessage());
            }
        }
    }

    public List<Eleve> findAll() {
        List<Eleve> eleves = new ArrayList<>();
        String sql = "SELECT * FROM eleve";
        try (Statement stmt = ConnexionBD.getConnection().createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                String dn = null;
                try { dn = rs.getString("dateNaissance"); } catch (SQLException ignored) {}
                eleves.add(new Eleve(
                        rs.getString("numEleve"),
                        rs.getString("numEcole"),
                        rs.getString("nom"),
                        rs.getString("prenom"),
                        dn != null ? java.time.LocalDate.parse(dn) : null
                ));
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la récupération des élèves : " + e.getMessage());
        }
        return eleves;
    }

    public Eleve findById(String numEleve) {
        String sql = "SELECT * FROM eleve WHERE numEleve = ?";
        try (PreparedStatement stmt = ConnexionBD.getConnection().prepareStatement(sql)) {
            stmt.setString(1, numEleve);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                String dn = null;
                try { dn = rs.getString("dateNaissance"); } catch (SQLException ignored) {}
                return new Eleve(
                        rs.getString("numEleve"),
                        rs.getString("numEcole"),
                        rs.getString("nom"),
                        rs.getString("prenom"),
                        dn != null ? java.time.LocalDate.parse(dn) : null
                );
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la recherche de l'élève : " + e.getMessage());
        }
        return null;
    }

    /** Tous les élèves d'une école donnée (pour la saisie groupée des notes). */
    public List<Eleve> findByEcole(String numEcole) {
        List<Eleve> eleves = new ArrayList<>();
        String sql = "SELECT * FROM eleve WHERE numEcole = ? ORDER BY nom, prenom";
        try (PreparedStatement stmt = ConnexionBD.getConnection().prepareStatement(sql)) {
            stmt.setString(1, numEcole);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                String dn = null;
                try { dn = rs.getString("dateNaissance"); } catch (SQLException ignored) {}
                eleves.add(new Eleve(
                        rs.getString("numEleve"),
                        rs.getString("numEcole"),
                        rs.getString("nom"),
                        rs.getString("prenom"),
                        dn != null ? java.time.LocalDate.parse(dn) : null
                ));
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la récupération des élèves par école : " + e.getMessage());
        }
        return eleves;
    }

    // Recherche par nom OU prénom avec LIKE %...%
    public List<Eleve> rechercherParNomOuPrenom(String motCle) {
        List<Eleve> eleves = new ArrayList<>();
        String sql = "SELECT * FROM eleve WHERE nom LIKE ? OR prenom LIKE ?";
        try (PreparedStatement stmt = ConnexionBD.getConnection().prepareStatement(sql)) {
            String recherche = "%" + motCle + "%";
            stmt.setString(1, recherche);
            stmt.setString(2, recherche);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                String dn = null;
                try { dn = rs.getString("dateNaissance"); } catch (SQLException ignored) {}
                eleves.add(new Eleve(
                        rs.getString("numEleve"),
                        rs.getString("numEcole"),
                        rs.getString("nom"),
                        rs.getString("prenom"),
                        dn != null ? java.time.LocalDate.parse(dn) : null
                ));
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la recherche : " + e.getMessage());
        }
        return eleves;
    }

    public void update(String ancienNumEleve, Eleve eleve) {
        try {
            var conn = ConnexionBD.getConnection();
            boolean numChange = ancienNumEleve != null && !ancienNumEleve.equals(eleve.getNumEleve());

            if (numChange) {
                // 1) Insérer le nouvel élève
                try (PreparedStatement ins = conn.prepareStatement(
                        "INSERT INTO eleve (numEleve, numEcole, nom, prenom, dateNaissance) VALUES (?, ?, ?, ?, ?)")) {
                    ins.setString(1, eleve.getNumEleve());
                    ins.setString(2, eleve.getNumEcole());
                    ins.setString(3, eleve.getNom());
                    ins.setString(4, eleve.getPrenom());
                    if (eleve.getDateNaissance() != null) {
                        ins.setString(5, eleve.getDateNaissance().toString());
                    } else {
                        ins.setNull(5, java.sql.Types.VARCHAR);
                    }
                    ins.executeUpdate();
                }
                // 2) Basculer les notes
                try (PreparedStatement stmtNotes = conn.prepareStatement(
                        "UPDATE note SET numEleve = ? WHERE numEleve = ?")) {
                    stmtNotes.setString(1, eleve.getNumEleve());
                    stmtNotes.setString(2, ancienNumEleve);
                    stmtNotes.executeUpdate();
                }
                // 3) Supprimer l'ancien élève
                try (PreparedStatement del = conn.prepareStatement(
                        "DELETE FROM eleve WHERE numEleve = ?")) {
                    del.setString(1, ancienNumEleve);
                    del.executeUpdate();
                }
            } else {
                try (PreparedStatement stmt = conn.prepareStatement(
                        "UPDATE eleve SET numEcole = ?, nom = ?, prenom = ?, dateNaissance = ? WHERE numEleve = ?")) {
                    stmt.setString(1, eleve.getNumEcole());
                    stmt.setString(2, eleve.getNom());
                    stmt.setString(3, eleve.getPrenom());
                    if (eleve.getDateNaissance() != null) {
                        stmt.setString(4, eleve.getDateNaissance().toString());
                    } else {
                        stmt.setNull(4, java.sql.Types.VARCHAR);
                    }
                    stmt.setString(5, ancienNumEleve);
                    stmt.executeUpdate();
                }
            }
            System.out.println("Élève modifié avec succès.");
        } catch (SQLException e) {
            System.err.println("Erreur lors de la modification de l'élève : " + e.getMessage());
            throw new RuntimeException("Impossible de modifier l'élève : " + e.getMessage(), e);
        }
    }

    /** @deprecated utiliser update(ancienNumEleve, eleve) */
    public void update(Eleve eleve) {
        update(eleve.getNumEleve(), eleve);
    }


    public void delete(String numEleve) {
        String sql = "DELETE FROM eleve WHERE numEleve = ?";
        try (PreparedStatement stmt = ConnexionBD.getConnection().prepareStatement(sql)) {
            stmt.setString(1, numEleve);
            stmt.executeUpdate();
            System.out.println("Élève supprimé avec succès.");
        } catch (SQLException e) {
            System.err.println("Erreur lors de la suppression de l'élève : " + e.getMessage());
        }
    }
}
