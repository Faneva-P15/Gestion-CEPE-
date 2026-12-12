package org.example.service;

import org.example.dao.EleveDAO;
import org.example.dao.MatiereDAO;
import org.example.dao.NoteDAO;
import org.example.model.Eleve;
import org.example.model.Matiere;
import org.example.model.Note;

import java.util.*;

public class DeliberationService {

    private final EleveDAO eleveDAO = new EleveDAO();
    private final MatiereDAO matiereDAO = new MatiereDAO();
    private final NoteDAO noteDAO = new NoteDAO();

    private static final double SEUIL_REUSSITE = 9.75;
    private static final double SEUIL_ADMISSION_6E = 12.0;

    // Calcule la moyenne pondérée d'un élève pour une année donnée
    public double calculerMoyenne(String numEleve, String anneeScolaire) {
        List<Note> notes = noteDAO.findByEleveEtAnnee(numEleve, anneeScolaire);
        if (notes.isEmpty()) {
            return 0.0;
        }

        double sommeNotesPonderees = 0;
        double sommeCoefficients = 0;

        for (Note note : notes) {
            Matiere matiere = matiereDAO.findById(note.getNumMat());
            if (matiere != null) {
                sommeNotesPonderees += note.getNote() * matiere.getCoef();
                sommeCoefficients += matiere.getCoef();
            }
        }

        if (sommeCoefficients == 0) {
            return 0.0;
        }

        return sommeNotesPonderees / sommeCoefficients;
    }

    // Retourne une Map élève -> moyenne, pour tous les élèves, pour une année donnée
    public Map<Eleve, Double> calculerMoyennesTousLesEleves(String anneeScolaire) {
        Map<Eleve, Double> resultats = new LinkedHashMap<>();
        List<Eleve> eleves = eleveDAO.findAll();
        for (Eleve eleve : eleves) {
            double moyenne = calculerMoyenne(eleve.getNumEleve(), anneeScolaire);
            resultats.put(eleve, moyenne);
        }
        return resultats;
    }

    // Liste des élèves ayant réussi (moyenne >= 9,75)
    public List<Map.Entry<Eleve, Double>> listeReussite(String anneeScolaire) {
        Map<Eleve, Double> moyennes = calculerMoyennesTousLesEleves(anneeScolaire);
        List<Map.Entry<Eleve, Double>> reussis = new ArrayList<>();
        for (Map.Entry<Eleve, Double> entry : moyennes.entrySet()) {
            if (entry.getValue() >= SEUIL_REUSSITE) {
                reussis.add(entry);
            }
        }
        return reussis;
    }

    // Liste des élèves ayant échoué (moyenne < 9,75)
    public List<Map.Entry<Eleve, Double>> listeEchec(String anneeScolaire) {
        Map<Eleve, Double> moyennes = calculerMoyennesTousLesEleves(anneeScolaire);
        List<Map.Entry<Eleve, Double>> echoues = new ArrayList<>();
        for (Map.Entry<Eleve, Double> entry : moyennes.entrySet()) {
            if (entry.getValue() < SEUIL_REUSSITE) {
                echoues.add(entry);
            }
        }
        return echoues;
    }

    // Liste des élèves admis en 6e (moyenne > 12)
    public List<Map.Entry<Eleve, Double>> listeAdmisEn6e(String anneeScolaire) {
        Map<Eleve, Double> moyennes = calculerMoyennesTousLesEleves(anneeScolaire);
        List<Map.Entry<Eleve, Double>> admis = new ArrayList<>();
        for (Map.Entry<Eleve, Double> entry : moyennes.entrySet()) {
            if (entry.getValue() > SEUIL_ADMISSION_6E) {
                admis.add(entry);
            }
        }
        return admis;
    }

    // Classement par ordre de mérite (du plus grand au plus petit)
    public List<Map.Entry<Eleve, Double>> classementParMerite(String anneeScolaire) {
        Map<Eleve, Double> moyennes = calculerMoyennesTousLesEleves(anneeScolaire);
        List<Map.Entry<Eleve, Double>> classement = new ArrayList<>(moyennes.entrySet());
        classement.sort((a, b) -> Double.compare(b.getValue(), a.getValue())); // décroissant
        return classement;
    }
}
