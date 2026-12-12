package org.example.view;

import org.example.util.ConfirmOverlay;

import javafx.animation.*;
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

import org.example.dao.EcoleDAO;
import org.example.model.Ecole;
import org.example.util.UiFeedback;

import java.util.List;
import java.util.regex.Pattern;

public class EcoleView extends StackPane {

    // Format attendu du numéro d'école : "E" suivi de 3 chiffres (ex: E002)
    private static final Pattern FORMAT_NUM_ECOLE = Pattern.compile("^E\\d{3}$");

    // Phrases affichées en boucle sous le titre, avec effet "machine à écrire"
    private static final List<String> PHRASES_ANIMATION = List.of(
            "Gérer la liste des établissements participants.",
            "Ajouter une nouvelle école.",
            "Modifier les informations d'une école.",
            "Supprimer une école existante."
    );
    private static final double DUREE_SAISIE_MS = 3000; // temps total de frappe d'une phrase
    private static final double DUREE_PAUSE_SECONDES = 2; // temps d'affichage une fois la phrase complète

    private final EcoleDAO ecoleDAO = new EcoleDAO();
    private final TableView<Ecole> table = new TableView<>();
    private final ObservableList<Ecole> data = FXCollections.observableArrayList();

    private final TextField champNumEcole = new TextField();
    private final TextField champDesign = new TextField();
    private final TextField champAdresse = new TextField();

    private final Label erreurNumEcole = creerLabelErreur();
    private final Label erreurDesign = creerLabelErreur();

    private final Label sousTitre = new Label();
    private int indexPhrase = 0;

    // Notification flottante ("toast") affichée en bas, par-dessus le contenu
    private final HBox toast = new HBox();
    private final ConfirmOverlay confirmOverlay = new ConfirmOverlay();
    private final Label toastTexte = new Label();

    public EcoleView() {
        VBox contenuPrincipal = new VBox(18);
        contenuPrincipal.setPadding(new Insets(4));

        Label titre = new Label("Écoles");
        titre.getStyleClass().add("screen-title");

        sousTitre.getStyleClass().add("screen-subtitle");

        construireTable();
        VBox carteTable = new VBox(12, creerEnteteSection("Liste des écoles"), table);
        carteTable.setPadding(new Insets(16));
        carteTable.getStyleClass().add("card-liste-tinte");

        VBox carteFormulaire = new VBox(14, creerEnteteSection("Fiche école"), construireFormulaire(), construireBoutons());
        carteFormulaire.setPadding(new Insets(16));
        carteFormulaire.getStyleClass().add("card-formulaire-tinte");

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
     * Construit la petite pilule verte flottante affichée en bas de l'écran après une action
     * réussie (ajout, modification, suppression), façon "toast" mobile.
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
        // Empêche le StackPane de l'étirer sur toute la largeur : il doit rester compact,
        // juste assez grand pour son texte (comme une petite pilule, pas une grande bannière).
        toast.setMaxWidth(Region.USE_PREF_SIZE);
        toast.setMaxHeight(Region.USE_PREF_SIZE);
    }

    /**
     * Affiche le toast de succès quelques secondes, avec une petite animation d'apparition/
     * disparition (fondu + glissement), puis le masque automatiquement.
     */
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
     * Anime le sous-titre en effet "machine à écrire" : tape la phrase lettre par lettre
     * (~3s), la laisse affichée quelques secondes (~2s), puis passe à la phrase suivante,
     * en boucle infinie.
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
        table.setPlaceholder(new Label("Aucune école enregistrée."));

        TableColumn<Ecole, String> colNum = new TableColumn<>("N° École");
        colNum.setCellValueFactory(new PropertyValueFactory<>("numEcole"));

        TableColumn<Ecole, String> colDesign = new TableColumn<>("Désignation");
        colDesign.setCellValueFactory(new PropertyValueFactory<>("design"));

        TableColumn<Ecole, String> colAdresse = new TableColumn<>("Adresse");
        colAdresse.setCellValueFactory(new PropertyValueFactory<>("adresse"));

        table.getColumns().addAll(colNum, colDesign, colAdresse);
        table.setItems(data);
        table.setPrefHeight(250);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        table.getSelectionModel().selectedItemProperty().addListener((obs, ancienneSelection, nouvelleSelection) -> {
            if (nouvelleSelection != null) {
                champNumEcole.setText(nouvelleSelection.getNumEcole());
                champDesign.setText(nouvelleSelection.getDesign());
                champAdresse.setText(nouvelleSelection.getAdresse());
            }
        });
    }

    private GridPane construireFormulaire() {
        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(4);

        champNumEcole.setPromptText("E002");
        champDesign.setPromptText("Nom de l'établissement");
        champAdresse.setPromptText("Adresse de l'établissement");

        grid.add(creerLabelChamp("N° École"), 0, 0);
        grid.add(champNumEcole, 1, 0);
        grid.add(erreurNumEcole, 1, 1);

        grid.add(creerLabelChamp("Désignation"), 0, 2);
        grid.add(champDesign, 1, 2);
        grid.add(erreurDesign, 1, 3);

        grid.add(creerLabelChamp("Adresse"), 0, 4);
        grid.add(champAdresse, 1, 4);

        for (TextField champ : new TextField[]{champNumEcole, champDesign, champAdresse}) {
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
        btnModifier.getStyleClass().add("btn-modifier-vert");

        Button btnSupprimer = new Button("Supprimer");
        btnSupprimer.getStyleClass().add("btn-danger");

        Button btnVider = new Button("Vider le formulaire");
        btnVider.getStyleClass().add("btn-vider-neutre");

        btnAjouter.setOnAction(e -> ajouter());
        btnModifier.setOnAction(e -> modifier());
        btnSupprimer.setOnAction(e -> supprimer());
        btnVider.setOnAction(e -> viderFormulaire());

        HBox hbox = new HBox(10, btnAjouter, btnModifier, btnSupprimer, btnVider);
        return hbox;
    }

    private void chargerDonnees() {
        data.clear();
        data.addAll(ecoleDAO.findAll());
    }

    private void masquerToutesLesErreurs() {
        for (Label l : new Label[]{erreurNumEcole, erreurDesign}) {
            l.setVisible(false);
            l.setManaged(false);
        }
    }

    private boolean validerFormulaire() {
        masquerToutesLesErreurs();
        boolean valide = true;

        // e003 → E003 automatiquement (avant le contrôle de format)
        if (!champNumEcole.getText().isBlank()) {
            String numMaj = champNumEcole.getText().trim().toUpperCase(java.util.Locale.ROOT);
            champNumEcole.setText(numMaj);
        }

        if (champNumEcole.getText().isBlank()) {
            UiFeedback.secouer(champNumEcole);
            UiFeedback.afficherErreur(erreurNumEcole, "Le N° École est obligatoire.");
            valide = false;
        } else if (!FORMAT_NUM_ECOLE.matcher(champNumEcole.getText().trim()).matches()) {
            UiFeedback.secouer(champNumEcole);
            UiFeedback.afficherErreur(erreurNumEcole, "Format attendu : E suivi de 3 chiffres, ex : E002.");
            valide = false;
        }

        if (champDesign.getText().isBlank()) {
            UiFeedback.secouer(champDesign);
            UiFeedback.afficherErreur(erreurDesign, "La désignation est obligatoire.");
            valide = false;
        }

        return valide;
    }

    private void ajouter() {
        if (!validerFormulaire()) return;

        // Désignation : chaque mot en majuscule ; Adresse : première lettre en majuscule
        String design = UiFeedback.capitaliserChaqueMot(champDesign.getText());
        String adresse = UiFeedback.capitaliserPremiereLettre(champAdresse.getText());
        Ecole ecole = new Ecole(champNumEcole.getText().trim(), design, adresse);
        ecoleDAO.create(ecole);
        chargerDonnees();
        viderFormulaire();
        afficherToastSucces("École ajoutée avec succès.");
        org.example.util.JournalActivite.enregistrer("École ajoutée",
                design + " (" + ecole.getNumEcole() + ")",
                org.example.util.JournalActivite.COULEUR_AJOUT);
    }

    private void modifier() {
        Ecole selection = table.getSelectionModel().getSelectedItem();
        if (selection == null) {
            afficherAlerte("Veuillez sélectionner une école dans le tableau.");
            return;
        }
        if (!validerFormulaire()) return;

        String ancienNum = selection.getNumEcole();
        String design = UiFeedback.capitaliserChaqueMot(champDesign.getText());
        String adresse = UiFeedback.capitaliserPremiereLettre(champAdresse.getText());
        Ecole ecole = new Ecole(champNumEcole.getText().trim(), design, adresse);
        try {
            ecoleDAO.update(ancienNum, ecole);
            chargerDonnees();
            viderFormulaire();
            afficherToastModification("École modifiée avec succès.");
            org.example.util.JournalActivite.enregistrer("École modifiée",
                    design + " (" + ecole.getNumEcole() + ")",
                    org.example.util.JournalActivite.COULEUR_MODIFICATION);
        } catch (RuntimeException ex) {
            afficherAlerte(ex.getMessage());
        }
    }

    private void supprimer() {
        Ecole selection = table.getSelectionModel().getSelectedItem();
        if (selection == null) {
            afficherAlerte("Veuillez sélectionner une école dans le tableau.");
            return;
        }
        confirmOverlay.show("l'école \"" + selection.getDesign() + "\"", () -> {
            ecoleDAO.delete(selection.getNumEcole());
            chargerDonnees();
            viderFormulaire();
            afficherToastSuppression("École supprimée avec succès.");
            org.example.util.JournalActivite.enregistrer("École supprimée",
                    selection.getDesign() + " (" + selection.getNumEcole() + ")",
                    org.example.util.JournalActivite.COULEUR_SUPPRESSION);
        });
    }

    private void viderFormulaire() {
        champNumEcole.clear();
        champDesign.clear();
        champAdresse.clear();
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
