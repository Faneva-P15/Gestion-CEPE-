package org.example.util;

import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.util.Duration;

/**
 * Petits utilitaires de retour visuel réutilisés dans tous les écrans de formulaire :
 * - secouer(champ) : petite animation de "secousse" pour signaler un champ invalide
 * - afficherErreur(label, texte) : message rouge temporaire
 * - afficherSucces(label, texte) : message vert temporaire
 */
public final class UiFeedback {

    private UiFeedback() {
    }

    /**
     * Fait vibrer légèrement un champ (ou n'importe quel Node) pour signaler une erreur de saisie,
     * et lui ajoute un contour rouge temporaire.
     */
    public static void secouer(Node champ) {
        if (champ == null) return;

        if (!champ.getStyleClass().contains("champ-erreur")) {
            champ.getStyleClass().add("champ-erreur");
        }

        double amplitude = 8;
        Timeline timeline = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(champ.translateXProperty(), 0)),
                new KeyFrame(Duration.millis(60), new KeyValue(champ.translateXProperty(), -amplitude)),
                new KeyFrame(Duration.millis(120), new KeyValue(champ.translateXProperty(), amplitude)),
                new KeyFrame(Duration.millis(180), new KeyValue(champ.translateXProperty(), -amplitude * 0.6)),
                new KeyFrame(Duration.millis(240), new KeyValue(champ.translateXProperty(), amplitude * 0.6)),
                new KeyFrame(Duration.millis(300), new KeyValue(champ.translateXProperty(), 0))
        );
        timeline.play();

        PauseTransition retirerBordure = new PauseTransition(Duration.seconds(2.5));
        retirerBordure.setOnFinished(e -> champ.getStyleClass().remove("champ-erreur"));
        retirerBordure.play();
    }

    /**
     * Affiche plusieurs messages d'erreur à la fois (un par ligne), utile quand plusieurs champs
     * sont invalides en même temps.
     */
    public static void afficherErreurs(Label label, java.util.List<String> messages) {
        if (messages == null || messages.isEmpty()) return;
        String texte = messages.size() == 1
                ? messages.get(0)
                : messages.stream().map(m -> "• " + m).collect(java.util.stream.Collectors.joining("\n"));
        afficherErreur(label, texte);
    }

    /**
     * Affiche un message d'erreur rouge dans le label fourni, qui disparaît tout seul après
     * quelques secondes.
     */
    public static void afficherErreur(Label label, String texte) {
        afficherMessage(label, texte, "message-erreur", "message-succes");
    }

    /**
     * Affiche un message de succès vert dans le label fourni, qui disparaît tout seul après
     * quelques secondes.
     */
    public static void afficherSucces(Label label, String texte) {
        afficherMessage(label, texte, "message-succes", "message-erreur");
    }

    private static void afficherMessage(Label label, String texte, String classeAAjouter, String classeAEnlever) {
        if (label == null) return;

        label.getStyleClass().remove(classeAEnlever);
        if (!label.getStyleClass().contains(classeAAjouter)) {
            label.getStyleClass().add(classeAAjouter);
        }
        label.setText(texte);
        label.setVisible(true);
        label.setManaged(true);

        PauseTransition masquer = new PauseTransition(Duration.seconds(texte.contains("\n") ? 6 : 4));
        masquer.setOnFinished(e -> {
            label.setVisible(false);
            label.setManaged(false);
        });
        masquer.play();
    }

    // ---------- Validations réutilisables ----------

    /** Vrai si le texte représente un nombre entier négatif (ex: "-5", "-12"). */
    public static boolean estNombreNegatif(String texte) {
        if (texte == null) return false;
        String t = texte.trim();
        if (t.isEmpty()) return false;
        try {
            double valeur = Double.parseDouble(t.replace(',', '.'));
            return valeur < 0;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /** Vrai si le texte contient au moins un chiffre (utilisé pour interdire les chiffres dans un nom). */
    public static boolean contientChiffre(String texte) {
        return texte != null && texte.chars().anyMatch(Character::isDigit);
    }

    // ---------- Capitalisation automatique (à l'enregistrement) ----------

    /**
     * Première lettre en majuscule, le reste inchangé (minuscules normalisées).
     * Ex. : "fianarantsoa" → "Fianarantsoa", "école" → "École"
     */
    public static String capitaliserPremiereLettre(String texte) {
        if (texte == null) return "";
        String t = texte.trim();
        if (t.isEmpty()) return t;
        return t.substring(0, 1).toUpperCase(java.util.Locale.FRENCH)
                + (t.length() > 1 ? t.substring(1).toLowerCase(java.util.Locale.FRENCH) : "");
    }

    /**
     * Chaque mot commence par une majuscule (désignation d'école, etc.).
     * Ex. : "école saint joseph" → "École Saint Joseph"
     */
    public static String capitaliserChaqueMot(String texte) {
        if (texte == null) return "";
        String t = texte.trim();
        if (t.isEmpty()) return t;
        String[] mots = t.split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < mots.length; i++) {
            if (i > 0) sb.append(' ');
            sb.append(capitaliserPremiereLettre(mots[i]));
        }
        return sb.toString();
    }

    /**
     * Tout le texte en majuscules (noms de famille).
     * Ex. : "rakoto" → "RAKOTO"
     */
    public static String toutEnMajuscules(String texte) {
        if (texte == null) return "";
        return texte.trim().toUpperCase(java.util.Locale.FRENCH);
    }
}
