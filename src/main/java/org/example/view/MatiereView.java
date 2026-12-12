package org.example.view;

import javafx.animation.FadeTransition;
import javafx.animation.KeyFrame;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import org.example.dao.MatiereDAO;
import org.example.model.Matiere;
import org.example.util.ConfirmOverlay;
import org.example.util.UiFeedback;

import java.util.List;
import java.util.regex.Pattern;

public class MatiereView extends StackPane {

    // Format attendu du numéro de matière : "M" + 1 ou 2 chiffres (ex: M1, M12)
    private static final Pattern FORMAT_NUM_MAT = Pattern.compile("^M\\d{1,2}$");

    // Phrases affichées en boucle sous le titre, avec effet "machine à écrire"
    private static final List<String> PHRASES_ANIMATION = List.of(
            "Définir les matières évaluées et leurs coefficients.",
            "Ajouter une nouvelle matière.",
            "Modifier le coefficient d'une matière.",
            "Supprimer une matière existante."
    );
    private static final double DUREE_SAISIE_MS = 3000;
    private static final double DUREE_PAUSE_SECONDES = 2;

    private final MatiereDAO matiereDAO = new MatiereDAO();
    private final TableView<Matiere> table = new TableView<>();
    private final ObservableList<Matiere> data = FXCollections.observableArrayList();

    private final TextField champNumMat = new TextField();
    private final TextField champDesignMat = new TextField();
    private final TextField champCoef = new TextField();

    private final Label erreurNumMat = creerLabelErreur();
    private final Label erreurDesignMat = creerLabelErreur();
    private final Label erreurCoef = creerLabelErreur();

    private final ConfirmOverlay confirmOverlay = new ConfirmOverlay();
    private final Label sousTitre = new Label();
    private int indexPhrase = 0;

    // Notification flottante ("toast") affichée en bas, par-dessus le contenu — même
    // modèle que l'écran École (vert = ajout, bleu = modification, rouge = suppression).
    private final HBox toast = new HBox();
    private final Label toastTexte = new Label();

    public MatiereView() {
        /* spacing on contenuPrincipal */

        Label titre = new Label("Matières");
        titre.getStyleClass().add("screen-title");

        sousTitre.getStyleClass().add("screen-subtitle");

        construireTable();
        VBox carteTable = new VBox(12, creerEnteteSection("Liste des matières"), table);
        carteTable.setPadding(new Insets(16));
        carteTable.getStyleClass().add("card-liste-tinte");

        VBox carteFormulaire = new VBox(14, creerEnteteSection("Fiche matière"), construireFormulaire(), construireBoutons());
        carteFormulaire.setPadding(new Insets(16));
        carteFormulaire.getStyleClass().add("card-formulaire-tinte");

        VBox contenuPrincipal = new VBox(18);


        contenuPrincipal.setPadding(new Insets(4));


        contenuPrincipal.getChildren().addAll(titre, sousTitre, carteTable, carteFormulaire);

        construireToast();

        getChildren().addAll(contenuPrincipal, toast, confirmOverlay);


        StackPane.setAlignment(toast, Pos.BOTTOM_CENTER);
        StackPane.setMargin(toast, new Insets(0, 0, 24, 0));
        StackPane.setAlignment(confirmOverlay, Pos.CENTER);

        chargerDonnees();
        demarrerAnimationSousTitre();
    }

    /**
     * Construit la petite pilule flottante affichée en bas de l'écran après une action réussie
     * (ajout, modification, suppression) — même modèle que l'écran École.
     */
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

    private void afficherToast(String message, String styleClass) {
        toast.getStyleClass().removeAll("toast-succes", "toast-modification", "toast-suppression");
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

    /**
     * Anime le sous-titre en effet "machine à écrire", identique à l'écran École.
     */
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

    private static Label creerLabelErreur() {
        Label label = new Label();
        label.getStyleClass().add("message-erreur");
        label.setWrapText(true);
        label.setVisible(false);
        label.setManaged(false);
        return label;
    }

    private Label creerEnteteSection(String texte) {
        Label label = new Label(texte);
        label.getStyleClass().add("section-title");
        return label;
    }

    private void construireTable() {
        table.getStyleClass().add("data-table");
        table.setPlaceholder(new Label("Aucune matière enregistrée."));

        TableColumn<Matiere, String> colNum = new TableColumn<>("N° Matière");
        colNum.setCellValueFactory(new PropertyValueFactory<>("numMat"));

        TableColumn<Matiere, String> colDesign = new TableColumn<>("Désignation");
        colDesign.setCellValueFactory(new PropertyValueFactory<>("designMat"));

        TableColumn<Matiere, Integer> colCoef = new TableColumn<>("Coefficient");
        colCoef.setCellValueFactory(new PropertyValueFactory<>("coef"));

        table.getColumns().addAll(colNum, colDesign, colCoef);
        table.setItems(data);
        // Hauteur agrandie pour accueillir les ~7 matières par défaut sans défilement ;
        // la barre de défilement (même style que l'écran École) n'apparaît qu'au-delà.
        table.setFixedCellSize(32);
        table.setPrefHeight(300);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        table.getSelectionModel().selectedItemProperty().addListener((obs, ancienneSelection, nouvelleSelection) -> {
            if (nouvelleSelection != null) {
                champNumMat.setText(nouvelleSelection.getNumMat());
                champDesignMat.setText(nouvelleSelection.getDesignMat());
                champCoef.setText(String.valueOf(nouvelleSelection.getCoef()));
            }
        });
    }

    private GridPane construireFormulaire() {
        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(4);

        champNumMat.setPromptText("M1");
        champDesignMat.setPromptText("Nom de la matière");
        champCoef.setPromptText("2");

        grid.add(creerLabelChamp("N° Matière"), 0, 0);
        grid.add(champNumMat, 1, 0);
        grid.add(erreurNumMat, 1, 1);

        grid.add(creerLabelChamp("Désignation"), 0, 2);
        grid.add(champDesignMat, 1, 2);
        grid.add(erreurDesignMat, 1, 3);

        grid.add(creerLabelChamp("Coefficient"), 0, 4);
        grid.add(champCoef, 1, 4);
        grid.add(erreurCoef, 1, 5);

        for (TextField champ : new TextField[]{champNumMat, champDesignMat, champCoef}) {
            GridPane.setHgrow(champ, Priority.ALWAYS);
            champ.setMaxWidth(Double.MAX_VALUE);
        }

        return grid;
    }

    private Label creerLabelChamp(String texte) {
        Label label = new Label(texte);
        label.getStyleClass().add("form-label");
        return label;
    }

    private HBox construireBoutons() {
        Button btnAjouter = new Button("Ajouter");
        btnAjouter.getStyleClass().add("btn-primary");

        Button btnModifier = new Button("Modifier");
        btnModifier.getStyleClass().add("btn-secondary");

        Button btnSupprimer = new Button("Supprimer");
        btnSupprimer.getStyleClass().add("btn-danger");

        Button btnVider = new Button("Vider le formulaire");
        btnVider.getStyleClass().add("btn-ghost");

        btnAjouter.setOnAction(e -> ajouter());
        btnModifier.setOnAction(e -> modifier());
        btnSupprimer.setOnAction(e -> supprimer());
        btnVider.setOnAction(e -> viderFormulaire());

        return new HBox(10, btnAjouter, btnModifier, btnSupprimer, btnVider);
    }

    private void chargerDonnees() {
        data.clear();
        data.addAll(matiereDAO.findAll());
    }

    private void masquerToutesLesErreurs() {
        for (Label l : new Label[]{erreurNumMat, erreurDesignMat, erreurCoef}) {
            l.setVisible(false);
            l.setManaged(false);
        }
    }

    private Integer validerFormulaireEtObtenirCoef() {
        masquerToutesLesErreurs();
        boolean valide = true;

        // m2 → M2 automatiquement (avant le contrôle de format)
        if (!champNumMat.getText().isBlank()) {
            String numMaj = champNumMat.getText().trim().toUpperCase(java.util.Locale.ROOT);
            champNumMat.setText(numMaj);
        }

        if (champNumMat.getText().isBlank()) {
            UiFeedback.secouer(champNumMat);
            UiFeedback.afficherErreur(erreurNumMat, "Le N° Matière est obligatoire.");
            valide = false;
        } else if (!FORMAT_NUM_MAT.matcher(champNumMat.getText().trim()).matches()) {
            UiFeedback.secouer(champNumMat);
            UiFeedback.afficherErreur(erreurNumMat, "Format attendu : M suivi d'1 ou 2 chiffres, ex : M1.");
            valide = false;
        }

        if (champDesignMat.getText().isBlank()) {
            UiFeedback.secouer(champDesignMat);
            UiFeedback.afficherErreur(erreurDesignMat, "La désignation est obligatoire.");
            valide = false;
        }

        Integer coef = null;
        if (champCoef.getText().isBlank()) {
            UiFeedback.secouer(champCoef);
            UiFeedback.afficherErreur(erreurCoef, "Le coefficient est obligatoire.");
            valide = false;
        } else if (UiFeedback.estNombreNegatif(champCoef.getText())) {
            UiFeedback.secouer(champCoef);
            UiFeedback.afficherErreur(erreurCoef, "Ne peut pas être négatif.");
            valide = false;
        } else {
            try {
                coef = Integer.parseInt(champCoef.getText().trim());
            } catch (NumberFormatException e) {
                UiFeedback.secouer(champCoef);
                UiFeedback.afficherErreur(erreurCoef, "Doit être un nombre entier.");
                valide = false;
            }
        }

        return valide ? coef : null;
    }

    private void ajouter() {
        Integer coef = validerFormulaireEtObtenirCoef();
        if (coef == null) return;

        // Désignation matière : première lettre en majuscule
        String design = UiFeedback.capitaliserPremiereLettre(champDesignMat.getText());
        Matiere matiere = new Matiere(champNumMat.getText().trim(), design, coef);
        matiereDAO.create(matiere);
        chargerDonnees();
        viderFormulaire();
        afficherToastSucces("Matière ajoutée avec succès.");
    }

    private void modifier() {
        Matiere selection = table.getSelectionModel().getSelectedItem();
        if (selection == null) {
            afficherAlerte("Veuillez sélectionner une matière dans le tableau.");
            return;
        }
        Integer coef = validerFormulaireEtObtenirCoef();
        if (coef == null) return;

        String ancienNum = selection.getNumMat();
        String design = UiFeedback.capitaliserPremiereLettre(champDesignMat.getText());
        Matiere matiere = new Matiere(champNumMat.getText().trim(), design, coef);
        try {
            matiereDAO.update(ancienNum, matiere);
            chargerDonnees();
            viderFormulaire();
            afficherToastModification("Matière modifiée avec succès.");
        } catch (RuntimeException ex) {
            afficherAlerte(ex.getMessage());
        }
    }

    private void supprimer() {
        Matiere selection = table.getSelectionModel().getSelectedItem();
        if (selection == null) {
            afficherAlerte("Veuillez sélectionner une matière dans le tableau.");
            return;
        }
        confirmOverlay.show("la matière \"" + selection.getDesignMat() + "\"", () -> {
            try {
                matiereDAO.delete(selection.getNumMat());
                chargerDonnees();
                viderFormulaire();
                afficherToastSuppression("Matière supprimée avec succès.");
            } catch (Exception e) {
                afficherAlerte("Impossible de supprimer cette matière : elle est utilisée dans des notes existantes.");
            }
        });
    }

    private void viderFormulaire() {
        champNumMat.clear();
        champDesignMat.clear();
        champCoef.clear();
        table.getSelectionModel().clearSelection();
        masquerToutesLesErreurs();
    }

    private void afficherAlerte(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Attention");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
