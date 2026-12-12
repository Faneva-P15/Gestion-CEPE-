package org.example.view;

import org.example.util.ConfirmOverlay;


import javafx.animation.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.Duration;

import org.example.dao.EcoleDAO;
import org.example.dao.EleveDAO;
import org.example.dao.MatiereDAO;
import org.example.dao.NoteDAO;
import org.example.model.Ecole;
import org.example.model.Eleve;
import org.example.model.Matiere;
import org.example.model.Note;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Écran de saisie des notes — design optimisé :
 * 1. Choisir une école → liste des élèves
 * 2. Sélectionner un élève → notes pré-remplies si déjà saisies
 * 3. Remplir / enregistrer toutes les notes en un clic
 * Les noms des matières sont toujours visibles.
 */
public class NoteView extends StackPane {

    private static final List<String> PHRASES_ANIMATION = List.of(
            "Sélectionnez une école, puis un élève pour saisir toutes ses notes.",
            "Les notes sont enregistrées matière par matière en un seul clic.",
            "Plus besoin de chercher l'élève à chaque matière."
    );
    private static final double DUREE_SAISIE_MS = 2800;
    private static final double DUREE_PAUSE_SECONDES = 2.2;

    private final EcoleDAO ecoleDAO = new EcoleDAO();
    private final EleveDAO eleveDAO = new EleveDAO();
    private final MatiereDAO matiereDAO = new MatiereDAO();
    private final NoteDAO noteDAO = new NoteDAO();

    private final ComboBox<Ecole> comboEcole = new ComboBox<>();
    private final TextField champAnnee = new TextField("2022-2023");
    private final ListView<Eleve> listeEleves = new ListView<>();
    private final ObservableList<Eleve> elevesData = FXCollections.observableArrayList();

    private final Label labelEleveSelectionne = new Label("Aucun élève sélectionné");
    private final Label labelEcoleEleve = new Label("");
    private final VBox panneauNotes = new VBox(6);
    private final Map<String, TextField> champsNotes = new HashMap<>();
    private final Map<String, Label> labelsErreurNotes = new HashMap<>();
    private final Map<String, VBox> blocsLignesNotes = new HashMap<>();

    private final Label sousTitre = new Label();
    private int indexPhrase = 0;

    private List<Matiere> matieres = List.of();

    // Toast de succès (même style que École / Élève)
    private final HBox toast = new HBox();
    private final ConfirmOverlay confirmOverlay = new ConfirmOverlay();
    private final Label toastTexte = new Label();

    public NoteView() {
        VBox contenuPrincipal = new VBox(16);
        contenuPrincipal.setPadding(new Insets(4));

        Label titre = new Label("Notes");
        titre.getStyleClass().add("screen-title");

        sousTitre.getStyleClass().add("screen-subtitle");

        VBox zoneGauche = construireZoneGauche();
        zoneGauche.setPrefWidth(340);
        zoneGauche.setMinWidth(300);

        VBox zoneDroite = construireZoneDroite();
        HBox.setHgrow(zoneDroite, Priority.ALWAYS);

        HBox corps = new HBox(18, zoneGauche, zoneDroite);
        VBox.setVgrow(corps, Priority.ALWAYS);

        contenuPrincipal.getChildren().addAll(titre, sousTitre, corps);

        construireToast();

        getChildren().addAll(contenuPrincipal, toast, confirmOverlay);
        StackPane.setAlignment(toast, Pos.BOTTOM_CENTER);
        StackPane.setMargin(toast, new Insets(0, 0, 24, 0));
        StackPane.setAlignment(confirmOverlay, Pos.CENTER);

        chargerEcoles();
        chargerMatieres();
        construireLignesMatieres(null); // affiche déjà les noms des matières
        demarrerAnimationSousTitre();
    }

    private VBox construireZoneGauche() {
        Label lblEcole = new Label("Sélectionner une école");
        lblEcole.getStyleClass().add("section-title");

        comboEcole.setMaxWidth(Double.MAX_VALUE);
        comboEcole.setPromptText("Choisir une école…");
        comboEcole.setOnAction(e -> onEcoleChangee());

        Label lblAnnee = new Label("Année scolaire");
        lblAnnee.getStyleClass().add("form-label");
        champAnnee.setPromptText("2022-2023");
        champAnnee.setMaxWidth(Double.MAX_VALUE);

        Label lblEleves = new Label("Liste des Élèves");
        lblEleves.getStyleClass().add("section-title");

        listeEleves.setItems(elevesData);
        listeEleves.setPlaceholder(new Label("Choisissez d'abord une école."));
        listeEleves.getStyleClass().add("data-table");
        listeEleves.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Eleve item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    setText(item.getNumEleve() + " - " + item.getNom() + " " + item.getPrenom());
                }
            }
        });
        listeEleves.getSelectionModel().selectedItemProperty().addListener((obs, old, neu) -> {
            if (neu != null) {
                afficherNotesEleve(neu);
            }
        });
        VBox.setVgrow(listeEleves, Priority.ALWAYS);

        VBox carte = new VBox(10,
                lblEcole, comboEcole,
                lblAnnee, champAnnee,
                lblEleves, listeEleves
        );
        carte.setPadding(new Insets(16));
        carte.getStyleClass().add("card-liste-tinte");
        VBox.setVgrow(carte, Priority.ALWAYS);
        return carte;
    }

    private VBox construireZoneDroite() {
        Label lblTitre = new Label("Notes de l'Élève");
        lblTitre.getStyleClass().add("section-title");

        /* Pas de classe screen-title ici (évite la ligne verte sous le nom d'élève) */
        labelEleveSelectionne.getStyleClass().add("note-eleve-nom");
        labelEcoleEleve.getStyleClass().add("form-label");

        VBox enTeteEleve = new VBox(4, labelEleveSelectionne, labelEcoleEleve);
        enTeteEleve.setPadding(new Insets(0, 0, 8, 0));

        HBox enTeteTable = new HBox(10);
        enTeteTable.setAlignment(Pos.CENTER_LEFT);
        enTeteTable.setPadding(new Insets(8, 10, 8, 10));
        enTeteTable.getStyleClass().add("note-table-header");

        Label hMat = new Label("Matière");
        hMat.getStyleClass().add("note-table-header-label");
        hMat.setPrefWidth(180);
        Label hCoef = new Label("Coef.");
        hCoef.getStyleClass().add("note-table-header-label");
        hCoef.setPrefWidth(60);
        Label hNote = new Label("Note / 20");
        hNote.getStyleClass().add("note-table-header-label");
        hNote.setPrefWidth(110);
        enTeteTable.getChildren().addAll(hMat, hCoef, hNote);

        panneauNotes.setPadding(new Insets(4, 0, 4, 0));
        ScrollPane scrollNotes = new ScrollPane(panneauNotes);
        scrollNotes.setFitToWidth(true);
        scrollNotes.setPrefHeight(340);
        scrollNotes.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        VBox.setVgrow(scrollNotes, Priority.ALWAYS);

        HBox boutons = construireBoutons();

        VBox carte = new VBox(12, lblTitre, enTeteEleve, enTeteTable, scrollNotes, boutons);
        carte.setPadding(new Insets(16));
        carte.getStyleClass().add("card-formulaire-tinte");
        VBox.setVgrow(carte, Priority.ALWAYS);
        return carte;
    }

    private HBox construireBoutons() {
        Button btnEnregistrer = new Button("Enregistrer");
        btnEnregistrer.getStyleClass().add("btn-primary");
        btnEnregistrer.setOnAction(e -> enregistrerNotes(false));

        Button btnModifier = new Button("Modifier");
        btnModifier.getStyleClass().add("btn-modifier-vert");
        btnModifier.setOnAction(e -> enregistrerNotes(true));

        Button btnSupprimer = new Button("Supprimer les notes");
        btnSupprimer.getStyleClass().add("btn-danger");
        btnSupprimer.setOnAction(e -> supprimerNotesEleve());

        Button btnVider = new Button("Vider");
        btnVider.getStyleClass().add("btn-vider-neutre");
        btnVider.setOnAction(e -> viderChampsNotes());

        return new HBox(10, btnEnregistrer, btnModifier, btnSupprimer, btnVider);
    }

    private void construireToast() {
        toastTexte.getStyleClass().add("toast-succes-texte");
        toast.getChildren().add(toastTexte);
        toast.getStyleClass().add("toast-succes");
        toast.setAlignment(Pos.CENTER);
        toast.setMouseTransparent(true);
        toast.setOpacity(0);
        toast.setVisible(false);
        toast.setManaged(false);
        toast.setMaxWidth(Region.USE_PREF_SIZE);
        toast.setMaxHeight(Region.USE_PREF_SIZE);
    }

    private void afficherToastSucces(String message) {
        afficherToast(message, "toast-succes");
    }

    private void afficherToastModification(String message) {
        afficherToast(message, "toast-modification");
    }

    private void afficherToastSuppression(String message) {
        afficherToast(message, "toast-suppression");
    }

    private void afficherToastErreur(String message) {
        afficherToast(message, "toast-erreur");
    }

    private void afficherToast(String message, String styleClass) {
        toast.getStyleClass().removeAll("toast-succes", "toast-modification", "toast-suppression", "toast-erreur");
        if (!toast.getStyleClass().contains(styleClass)) {
            toast.getStyleClass().add(styleClass);
        }
        toastTexte.setText(message);
        toast.setVisible(true);
        toast.setManaged(true);
        toast.setTranslateY(16);
        toast.setOpacity(0);

        FadeTransition fondu = new FadeTransition(Duration.millis(220), toast);
        fondu.setToValue(1);
        TranslateTransition glissement = new TranslateTransition(Duration.millis(220), toast);
        glissement.setToY(0);
        ParallelTransition apparition = new ParallelTransition(fondu, glissement);

        PauseTransition pause = new PauseTransition(Duration.seconds(2.4));

        FadeTransition fonduSortie = new FadeTransition(Duration.millis(220), toast);
        fonduSortie.setToValue(0);
        TranslateTransition glissementSortie = new TranslateTransition(Duration.millis(220), toast);
        glissementSortie.setToY(16);
        ParallelTransition disparition = new ParallelTransition(fonduSortie, glissementSortie);
        disparition.setOnFinished(e -> {
            toast.setVisible(false);
            toast.setManaged(false);
        });

        SequentialTransition sequence = new SequentialTransition(apparition, pause, disparition);
        sequence.play();
    }

    private void chargerEcoles() {
        comboEcole.setItems(FXCollections.observableArrayList(ecoleDAO.findAll()));
    }

    private void chargerMatieres() {
        matieres = matiereDAO.findAll();
    }

    private void onEcoleChangee() {
        Ecole ecole = comboEcole.getValue();
        elevesData.clear();
        listeEleves.getSelectionModel().clearSelection();
        labelEleveSelectionne.setText("Aucun élève sélectionné");
        labelEcoleEleve.setText("");
        construireLignesMatieres(null);

        if (ecole != null) {
            elevesData.addAll(eleveDAO.findByEcole(ecole.getNumEcole()));
            if (elevesData.isEmpty()) {
                listeEleves.setPlaceholder(new Label("Aucun élève dans cette école."));
            }
        }
    }

    /**
     * Construit les lignes Matière | Coef | Note.
     * Si eleve == null : champs vides (mais noms de matières visibles).
     * Sinon : pré-remplit avec les notes existantes.
     */
    private void construireLignesMatieres(Eleve eleve) {
        panneauNotes.getChildren().clear();
        champsNotes.clear();

        Map<String, Double> notesExistantes = new HashMap<>();
        if (eleve != null) {
            String annee = champAnnee.getText().trim().isEmpty() ? "2022-2023" : champAnnee.getText().trim();
            for (Note n : noteDAO.findByEleveEtAnnee(eleve.getNumEleve(), annee)) {
                notesExistantes.put(n.getNumMat(), n.getNote());
            }
        }

        labelsErreurNotes.clear();
        blocsLignesNotes.clear();

        if (matieres.isEmpty()) {
            Label vide = new Label("Aucune matière définie. Ajoutez-en dans l'onglet Matières.");
            vide.getStyleClass().add("note-vide-label");
            panneauNotes.getChildren().add(vide);
            return;
        }

        boolean alterne = false;
        for (Matiere m : matieres) {
            HBox ligne = new HBox(10);
            ligne.setAlignment(Pos.CENTER_LEFT);
            ligne.setPadding(new Insets(8, 10, 8, 10));
            ligne.getStyleClass().add(alterne ? "note-row-alt" : "note-row");
            alterne = !alterne;

            Label lblMat = new Label(m.getDesignMat());
            lblMat.setPrefWidth(180);
            lblMat.getStyleClass().add("note-matiere-label");

            Label lblCoef = new Label(String.valueOf(m.getCoef()));
            lblCoef.setPrefWidth(60);
            lblCoef.getStyleClass().add("note-coef-label");

            TextField tf = new TextField();
            tf.setPrefWidth(110);
            tf.setPromptText("0 – 20");
            tf.setEditable(eleve != null);
            tf.setFocusTraversable(eleve != null);
            if (eleve == null) {
                tf.getStyleClass().add("note-field-disabled");
            }
            if (notesExistantes.containsKey(m.getNumMat())) {
                double val = notesExistantes.get(m.getNumMat());
                if (val == Math.floor(val)) {
                    tf.setText(String.valueOf((int) val));
                } else {
                    tf.setText(String.valueOf(val));
                }
            }
            champsNotes.put(m.getNumMat(), tf);

            Label lblErreur = new Label();
            lblErreur.getStyleClass().add("note-erreur-label");
            lblErreur.setVisible(false);
            lblErreur.setManaged(false);
            lblErreur.setWrapText(true);
            labelsErreurNotes.put(m.getNumMat(), lblErreur);

            // Effacer l'erreur dès que l'utilisateur modifie le champ
            tf.textProperty().addListener((obs, old, neu) -> {
                lblErreur.setText("");
                lblErreur.setVisible(false);
                lblErreur.setManaged(false);
                tf.getStyleClass().remove("note-field-erreur");
                tf.getStyleClass().remove("champ-erreur");
            });

            ligne.getChildren().addAll(lblMat, lblCoef, tf);

            VBox blocLigne = new VBox(2, ligne, lblErreur);
            blocsLignesNotes.put(m.getNumMat(), blocLigne);
            panneauNotes.getChildren().add(blocLigne);
        }
    }

    private void afficherErreurNote(String numMat, String message) {
        Label lblErreur = labelsErreurNotes.get(numMat);
        TextField tf = champsNotes.get(numMat);
        if (lblErreur != null) {
            lblErreur.setText(message);
            lblErreur.setVisible(true);
            lblErreur.setManaged(true);
        }
        // Secousse + contour rouge uniquement sur le champ Note (pas toute la ligne)
        if (tf != null) {
            if (!tf.getStyleClass().contains("note-field-erreur")) {
                tf.getStyleClass().add("note-field-erreur");
            }
            org.example.util.UiFeedback.secouer(tf);
        }
    }

    private void effacerErreursNotes() {
        for (Label lbl : labelsErreurNotes.values()) {
            lbl.setText("");
            lbl.setVisible(false);
            lbl.setManaged(false);
        }
        for (TextField tf : champsNotes.values()) {
            tf.getStyleClass().remove("note-field-erreur");
            tf.getStyleClass().remove("champ-erreur");
        }
    }

    private void afficherNotesEleve(Eleve eleve) {
        labelEleveSelectionne.setText(eleve.getNom() + " " + eleve.getPrenom());
        Ecole ecole = comboEcole.getValue();
        labelEcoleEleve.setText(ecole != null
                ? ecole.getDesign() + "  •  " + eleve.getNumEleve()
                : eleve.getNumEleve());
        construireLignesMatieres(eleve);
    }

    private void viderChampsNotes() {
        for (TextField tf : champsNotes.values()) {
            tf.clear();
        }
    }

    private void enregistrerNotes(boolean estModification) {
        Eleve eleve = listeEleves.getSelectionModel().getSelectedItem();
        if (eleve == null) {
            afficherAlerte("Veuillez sélectionner un élève dans la liste.");
            return;
        }
        String annee = champAnnee.getText().trim();
        if (annee.isEmpty()) {
            annee = "2022-2023";
            champAnnee.setText(annee);
        }

        effacerErreursNotes();

        // 1) Validation complète : aucune sauvegarde tant qu'il reste une erreur
        boolean hasErreur = false;
        boolean hasChampVide = false;
        Map<String, Double> notesValides = new HashMap<>();

        for (Map.Entry<String, TextField> entry : champsNotes.entrySet()) {
            String numMat = entry.getKey();
            TextField tf = entry.getValue();
            String texte = tf.getText().trim();

            if (texte.isEmpty()) {
                hasChampVide = true;
                continue;
            }

            try {
                double valeur = Double.parseDouble(texte.replace(',', '.'));
                boolean tropPetit = valeur < 0;
                boolean tropGrand = valeur > 20;

                if (tropPetit || tropGrand) {
                    hasErreur = true;
                    StringBuilder msg = new StringBuilder();
                    if (tropPetit) {
                        msg.append("La note ne peut pas être négative.");
                    }
                    if (tropGrand) {
                        if (msg.length() > 0) msg.append(" ");
                        msg.append("La note ne peut pas dépasser 20.");
                    }
                    msg.append(" Veuillez saisir une note entre 0 et 20.");
                    afficherErreurNote(numMat, msg.toString().trim());
                } else {
                    notesValides.put(numMat, valeur);
                }
            } catch (NumberFormatException ex) {
                hasErreur = true;
                afficherErreurNote(numMat, "Format invalide. Veuillez saisir une note entre 0 et 20.");
            }
        }

        // Erreurs de plage / format → bloquer l'enregistrement (messages rouges déjà sous les cadres)
        if (hasErreur) {
            return;
        }

        // Champs manquants → demander de tout remplir
        if (hasChampVide || notesValides.size() < champsNotes.size()) {
            afficherToastErreur("Veuillez remplir toutes les notes.");
            return;
        }

        // 2) Tout est valide et complet → enregistrer
        for (Map.Entry<String, Double> entry : notesValides.entrySet()) {
            Note n = new Note(annee, eleve.getNumEleve(), entry.getKey(), entry.getValue());
            noteDAO.saveOrUpdate(n);
        }

        int nbOk = notesValides.size();
        if (estModification) {
            afficherToastModification(nbOk + " note(s) modifiée(s) avec succès pour "
                    + eleve.getNom() + " " + eleve.getPrenom());
            org.example.util.JournalActivite.enregistrer("Notes modifiées",
                    nbOk + " note(s) — " + eleve.getNom() + " " + eleve.getPrenom(),
                    org.example.util.JournalActivite.COULEUR_MODIFICATION);
        } else {
            afficherToastSucces(nbOk + " note(s) enregistrée(s) pour "
                    + eleve.getNom() + " " + eleve.getPrenom());
            org.example.util.JournalActivite.enregistrer("Notes ajoutées",
                    nbOk + " note(s) — " + eleve.getNom() + " " + eleve.getPrenom(),
                    org.example.util.JournalActivite.COULEUR_AJOUT);
        }
    }

    private void supprimerNotesEleve() {
        Eleve eleve = listeEleves.getSelectionModel().getSelectedItem();
        if (eleve == null) {
            afficherAlerte("Veuillez sélectionner un élève.");
            return;
        }
        String annee = champAnnee.getText().trim().isEmpty() ? "2022-2023" : champAnnee.getText().trim();

        confirmOverlay.show(
                "toutes les notes de \"" + eleve.getNom() + " " + eleve.getPrenom() + "\" pour l'année " + annee,
                () -> {
                    noteDAO.deleteByEleveEtAnnee(eleve.getNumEleve(), annee);
                    viderChampsNotes();
                    afficherToastSuppression("Notes de " + eleve.getNom() + " supprimées");
                    org.example.util.JournalActivite.enregistrer("Notes supprimées",
                            eleve.getNom() + " " + eleve.getPrenom() + " — année " + annee,
                            org.example.util.JournalActivite.COULEUR_SUPPRESSION);
                }
        );
    }

    private void afficherAlerte(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Attention");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void demarrerAnimationSousTitre() {
        String phrase = PHRASES_ANIMATION.get(indexPhrase);
        sousTitre.setText("");
        double dureeParCaractere = Math.max(DUREE_SAISIE_MS / Math.max(phrase.length(), 1), 15);

        Timeline timelineSaisie = new Timeline();
        for (int i = 1; i <= phrase.length(); i++) {
            String texteAffiche = phrase.substring(0, i);
            timelineSaisie.getKeyFrames().add(
                    new KeyFrame(Duration.millis(dureeParCaractere * i), e -> sousTitre.setText(texteAffiche))
            );
        }
        timelineSaisie.setOnFinished(e -> {
            PauseTransition pause = new PauseTransition(Duration.seconds(DUREE_PAUSE_SECONDES));
            pause.setOnFinished(ev -> {
                indexPhrase = (indexPhrase + 1) % PHRASES_ANIMATION.size();
                demarrerAnimationSousTitre();
            });
            pause.play();
        });
        timelineSaisie.play();
    }
}
