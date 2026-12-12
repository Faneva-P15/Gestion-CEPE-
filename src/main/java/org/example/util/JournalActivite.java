package org.example.util;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;

/**
 * Journal en mémoire des dernières actions effectuées dans l'application
 * (ajouts, modifications, suppressions, générations de documents...).
 *
 * Utilisé par le tableau de bord pour afficher la carte "Dernière action"
 * à la place de l'ancien bloc "Informations" (qui répétait les mêmes
 * chiffres que la carte "Résultats délibération").
 *
 * Le journal n'est pas persistant : il est réinitialisé à chaque
 * redémarrage de l'application (aucune table d'historique en base
 * pour l'instant).
 */
public final class JournalActivite {

    public static final String COULEUR_AJOUT = "#0D9488";
    public static final String COULEUR_MODIFICATION = "#3F8EDB";
    public static final String COULEUR_SUPPRESSION = "#EF4444";
    public static final String COULEUR_GENERATION = "#8B5CF6";

    private static final int LIMITE = 30;
    private static final LinkedList<Entree> journal = new LinkedList<>();

    private JournalActivite() {
    }

    public static synchronized void enregistrer(String titre, String detail, String couleur) {
        journal.addFirst(new Entree(titre, detail, couleur, LocalDateTime.now()));
        while (journal.size() > LIMITE) {
            journal.removeLast();
        }
    }

    public static synchronized List<Entree> dernieres(int n) {
        int taille = Math.min(n, journal.size());
        return Collections.unmodifiableList(new ArrayList<>(journal.subList(0, taille)));
    }

    public static final class Entree {
        public final String titre;
        public final String detail;
        public final String couleur;
        public final LocalDateTime horodatage;

        public Entree(String titre, String detail, String couleur, LocalDateTime horodatage) {
            this.titre = titre;
            this.detail = detail;
            this.couleur = couleur;
            this.horodatage = horodatage;
        }

        /** Texte relatif façon "Il y a 5 min", "Hier, 16:20", etc. */
        public String texteRelatif() {
            LocalDateTime maintenant = LocalDateTime.now();
            Duration ecart = Duration.between(horodatage, maintenant);
            long secondes = Math.max(0, ecart.getSeconds());

            if (secondes < 60) {
                return "À l'instant";
            }
            long minutes = secondes / 60;
            if (minutes < 60) {
                return "Il y a " + minutes + " min";
            }
            boolean memeJour = horodatage.toLocalDate().equals(maintenant.toLocalDate());
            long heures = minutes / 60;
            if (memeJour) {
                return "Il y a " + heures + " h";
            }
            boolean hier = horodatage.toLocalDate().equals(maintenant.toLocalDate().minusDays(1));
            if (hier) {
                return "Hier, " + horodatage.format(DateTimeFormatter.ofPattern("HH:mm"));
            }
            return horodatage.format(DateTimeFormatter.ofPattern("dd/MM, HH:mm"));
        }
    }
}
