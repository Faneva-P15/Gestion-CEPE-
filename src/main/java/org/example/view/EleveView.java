package org.example.view;

import org.example.util.ConfirmOverlay;

import javafx.animation.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.stage.Popup;
import javafx.util.Duration;

import org.example.dao.EcoleDAO;
import org.example.dao.EleveDAO;
import org.example.model.Ecole;
import org.example.model.Eleve;
import org.example.util.UiFeedback;

import java.util.List;
import java.util.regex.Pattern;

public class EleveView extends StackPane {

    // Formats attendus : N° Élève = 4 chiffres (ex: 0001), N° École = "E" + 3 chiffres (ex: E002)
    private static final Pattern FORMAT_NUM_ELEVE = Pattern.compile("^\\d{4}$");
    private static final Pattern FORMAT_NUM_ECOLE = Pattern.compile("^E\\d{3}$");

    // Icône "réinitialiser" (flèche circulaire), dessinée en vectoriel — pas de fichier image nécessaire
    private static final String ICONE_RESET_SVG =
            "M17.65 6.35A7.958 7.958 0 0 0 12 4c-4.42 0-7.99 3.58-7.99 8s3.57 8 7.99 8c3.73 0 6.84-2.55 7.73-6h-2.08a5.99 5.99 0 0 1-5.65 4c-3.31 0-6-2.69-6-6s2.69-6 6-6c1.66 0 3.14.69 4.22 1.78L13 11h7V4l-2.35 2.35z";

    // Phrases affichées en boucle sous le titre, avec effet "machine à écrire"
    private static final List<String> PHRASES_ANIMATION = List.of(
            "Ajouter, rechercher et mettre à jour les élèves inscrits.",
            "Ajouter un nouvel élève.",
            "Modifier la fiche d'un élève.",
            "Supprimer un élève de la liste."
    );
    private static final double DUREE_SAISIE_MS = 3000;
    private static final double DUREE_PAUSE_SECONDES = 2;

    private final EleveDAO eleveDAO = new EleveDAO();
    private final TableView<Eleve> table = new TableView<>();
    private final ObservableList<Eleve> data = FXCollections.observableArrayList();
    private List<Eleve> toutesLesDonnees = List.of();

    private final TextField champNumEleve = new TextField();
    private final ComboBox<Ecole> comboEcole = new ComboBox<>();
    private final org.example.util.ChampDateFr champDateNaissance = new org.example.util.ChampDateFr();
    private final EcoleDAO ecoleDAO = new EcoleDAO();
    private final TextField champNom = new TextField();
    private final TextField champPrenom = new TextField();
    private final TextField champRecherche = new TextField();

    private final Label erreurNumEleve = creerLabelErreur();
    private final Label erreurNumEcole = creerLabelErreur();
    private final Label erreurNom = creerLabelErreur();
    private final Label erreurPrenom = creerLabelErreur();
    private final Label erreurDateNaissance = creerLabelErreur();

    private final Label sousTitre = new Label();
    private int indexPhrase = 0;

    private final Popup popupSuggestions = new Popup();
    private final VBox contenuSuggestions = new VBox();

    // Notification flottante ("toast") affichée en bas, par-dessus le contenu
    private final HBox toast = new HBox();
    private final ConfirmOverlay confirmOverlay = new ConfirmOverlay();
    private final Label toastTexte = new Label();

    public EleveView() {
        VBox contenuPrincipal = new VBox(18);
        contenuPrincipal.setPadding(new Insets(4));

        Label titre = new Label("Élèves");
        titre.getStyleClass().add("screen-title");

        sousTitre.getStyleClass().add("screen-subtitle");

        HBox recherche = construireRecherche();

        VBox carteTable = new VBox(12, construireEnteteSection("Liste des élèves"), table);
        carteTable.setPadding(new Insets(16));
        carteTable.getStyleClass().add("card-liste-tinte");
        construireTable();

        VBox carteFormulaire = new VBox(14, construireEnteteSection("Fiche élève"), construireFormulaire(), construireBoutons());
        carteFormulaire.setPadding(new Insets(16));
        carteFormulaire.getStyleClass().add("card-formulaire-tinte");

        contenuPrincipal.getChildren().addAll(titre, sousTitre, recherche, carteTable, carteFormulaire);

        construireToast();

        getChildren().addAll(contenuPrincipal, toast, confirmOverlay);
        StackPane.setAlignment(toast, Pos.BOTTOM_CENTER);
        StackPane.setMargin(toast, new Insets(0, 0, 24, 0));
        StackPane.setAlignment(confirmOverlay, Pos.CENTER);

        configurerPopupSuggestions();
        chargerDonnees();
        demarrerAnimationSousTitre();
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

        new SequentialTransition(apparition, pause, disparition).play();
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

    private Label construireEnteteSection(String texte) {
        Label label = new Label(texte);
        label.getStyleClass().add("section-title");
        return label;
    }

    private HBox construireRecherche() {
        champRecherche.setPromptText("Rechercher par nom ou prénom...");
        champRecherche.getStyleClass().add("search-field");
        HBox.setHgrow(champRecherche, Priority.ALWAYS);

        Button btnReinitialiser = creerBoutonIconeReinitialiser();

        champRecherche.textProperty().addListener((obs, ancienTexte, nouveauTexte) -> rechercherEnDirect(nouveauTexte));
        champRecherche.focusedProperty().addListener((obs, ancienFocus, nouveauFocus) -> {
            if (!nouveauFocus) popupSuggestions.hide();
        });

        btnReinitialiser.setOnAction(e -> {
            champRecherche.clear();
            popupSuggestions.hide();
            chargerDonnees();
        });

        HBox hbox = new HBox(10, champRecherche, btnReinitialiser);
        hbox.setAlignment(Pos.CENTER_LEFT);
        return hbox;
    }

    /**
     * Construit un bouton "Réinitialiser" affiché uniquement sous forme d'icône (flèche
     * circulaire), pour gagner de la place — la fonction reste identique à avant.
     */
    private Button creerBoutonIconeReinitialiser() {
        SVGPath icone = new SVGPath();
        icone.setContent(ICONE_RESET_SVG);
        icone.setScaleX(0.65);
        icone.setScaleY(0.65);
        icone.setFill(Color.web("#64778C"));

        Button bouton = new Button();
        bouton.setGraphic(icone);
        bouton.getStyleClass().add("btn-vider-neutre");
        bouton.setCursor(Cursor.HAND);
        bouton.setTooltip(new Tooltip("Réinitialiser la recherche"));
        return bouton;
    }

    private void configurerPopupSuggestions() {
        popupSuggestions.setAutoHide(true);
        contenuSuggestions.getStyleClass().add("suggestions-popup");
        contenuSuggestions.setPrefWidth(280);
        popupSuggestions.getContent().add(contenuSuggestions);
    }

    private void rechercherEnDirect(String motCle) {
        if (motCle == null || motCle.isBlank()) {
            popupSuggestions.hide();
            data.clear();
            data.addAll(toutesLesDonnees);
            return;
        }

        String motCleNormalise = motCle.trim().toLowerCase();
        List<Eleve> resultats = toutesLesDonnees.stream()
                .filter(e -> (e.getNom() != null && e.getNom().toLowerCase().contains(motCleNormalise))
                        || (e.getPrenom() != null && e.getPrenom().toLowerCase().contains(motCleNormalise)))
                .toList();

        data.clear();
        data.addAll(resultats);

        afficherSuggestions(resultats);
    }

    private void afficherSuggestions(List<Eleve> resultats) {
        contenuSuggestions.getChildren().clear();

        if (resultats.isEmpty()) {
            popupSuggestions.hide();
            return;
        }

        int limite = Math.min(resultats.size(), 6);
        for (int i = 0; i < limite; i++) {
            Eleve eleve = resultats.get(i);
            Label item = new Label(eleve.getPrenom() + " " + eleve.getNom());
            item.getStyleClass().add("suggestion-item");
            item.setMaxWidth(Double.MAX_VALUE);
            item.setCursor(Cursor.HAND);
            item.setOnMouseClicked(e -> {
                champRecherche.setText(eleve.getPrenom() + " " + eleve.getNom());
                data.clear();
                data.add(eleve);
                table.getSelectionModel().select(eleve);
                popupSuggestions.hide();
            });
            contenuSuggestions.getChildren().add(item);
        }

        if (!popupSuggestions.isShowing() && champRecherche.getScene() != null) {
            var bounds = champRecherche.localToScreen(champRecherche.getBoundsInLocal());
            popupSuggestions.show(champRecherche, bounds.getMinX(), bounds.getMaxY() + 4);
        }
    }

    private void construireTable() {
        table.getStyleClass().add("data-table");
        table.setPlaceholder(new Label("Aucun élève enregistré."));

        TableColumn<Eleve, String> colNum = new TableColumn<>("N° Élève");
        colNum.setCellValueFactory(new PropertyValueFactory<>("numEleve"));

        TableColumn<Eleve, String> colNumEcole = new TableColumn<>("N° École");
        colNumEcole.setCellValueFactory(new PropertyValueFactory<>("numEcole"));

        TableColumn<Eleve, String> colEcole = new TableColumn<>("École");
        colEcole.setCellValueFactory(d -> {
            String numEcole = d.getValue().getNumEcole();
            String nomEcole = comboEcole.getItems().stream()
                    .filter(ec -> ec.getNumEcole().equals(numEcole))
                    .map(Ecole::getDesign)
                    .findFirst()
                    .orElse("");
            return new javafx.beans.property.SimpleStringProperty(nomEcole);
        });

        TableColumn<Eleve, String> colNom = new TableColumn<>("Nom");
        colNom.setCellValueFactory(new PropertyValueFactory<>("nom"));

        TableColumn<Eleve, String> colPrenom = new TableColumn<>("Prénom");
        colPrenom.setCellValueFactory(new PropertyValueFactory<>("prenom"));

        TableColumn<Eleve, String> colDateNaissance = new TableColumn<>("Date de naissance");
        colDateNaissance.setCellValueFactory(d -> {
            LocalDate date = d.getValue().getDateNaissance();
            String texte = (date != null) ? date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) : "";
            return new javafx.beans.property.SimpleStringProperty(texte);
        });

        table.getColumns().addAll(colNum, colNumEcole, colEcole, colNom, colPrenom, colDateNaissance);
        table.setItems(data);
        // Hauteur agrandie pour accueillir ~7 élèves sans avoir besoin de défiler tout de suite ;
        // la barre de défilement (même style que l'écran École) n'apparaît qu'au-delà.
        table.setFixedCellSize(32);
        table.setPrefHeight(300);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        table.getSelectionModel().selectedItemProperty().addListener((obs, ancienneSelection, nouvelleSelection) -> {
            if (nouvelleSelection != null) {
                champNumEleve.setText(nouvelleSelection.getNumEleve());
                // Sélectionner l'école correspondante dans la liste déroulante
                comboEcole.getSelectionModel().clearSelection();
                for (Ecole ec : comboEcole.getItems()) {
                    if (ec.getNumEcole().equals(nouvelleSelection.getNumEcole())) {
                        comboEcole.setValue(ec);
                        break;
                    }
                }
                champDateNaissance.setValue(nouvelleSelection.getDateNaissance());
                champNom.setText(nouvelleSelection.getNom());
                champPrenom.setText(nouvelleSelection.getPrenom());
            }
        });
    }

    private GridPane construireFormulaire() {
        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(4);

        champNumEleve.setPromptText("0001");
        comboEcole.setPromptText("Sélectionner une école…");
        comboEcole.setMaxWidth(Double.MAX_VALUE);
        chargerComboEcoles();
        champNom.setPromptText("Nom de l'élève");
        champPrenom.setPromptText("Prénom de l'élève");

        grid.add(creerLabelChamp("N° Élève"), 0, 0);
        grid.add(champNumEleve, 1, 0);
        grid.add(erreurNumEleve, 1, 1);

        grid.add(creerLabelChamp("École"), 0, 2);
        grid.add(comboEcole, 1, 2);
        grid.add(erreurNumEcole, 1, 3);

        grid.add(creerLabelChamp("Nom"), 0, 4);
        grid.add(champNom, 1, 4);
        grid.add(erreurNom, 1, 5);

        grid.add(creerLabelChamp("Prénom"), 0, 6);
        grid.add(champPrenom, 1, 6);
        grid.add(erreurPrenom, 1, 7);

        grid.add(creerLabelChamp("Date de naissance"), 0, 8);
        champDateNaissance.setPromptText("JJ/MM/AAAA");
        champDateNaissance.setMaxWidth(Double.MAX_VALUE);
        grid.add(champDateNaissance, 1, 8);
        grid.add(erreurDateNaissance, 1, 9);

        for (Node champ : new Node[]{champNumEleve, comboEcole, champNom, champPrenom, champDateNaissance}) {
            GridPane.setHgrow(champ, Priority.ALWAYS);
            if (champ instanceof TextField) {
                ((TextField) champ).setMaxWidth(Double.MAX_VALUE);
            } else if (champ instanceof ComboBox) {
                ((ComboBox<?>) champ).setMaxWidth(Double.MAX_VALUE);
            } else if (champ instanceof org.example.util.ChampDateFr) {
                ((org.example.util.ChampDateFr) champ).setMaxWidth(Double.MAX_VALUE);
            }
        }

        return grid;
    }

    private void chargerComboEcoles() {
        comboEcole.setItems(FXCollections.observableArrayList(ecoleDAO.findAll()));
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

        return new HBox(10, btnAjouter, btnModifier, btnSupprimer, btnVider);
    }

    private void chargerDonnees() {
        toutesLesDonnees = eleveDAO.findAll();
        data.clear();
        data.addAll(toutesLesDonnees);
    }

    private void masquerToutesLesErreurs() {
        for (Label l : new Label[]{erreurNumEleve, erreurNumEcole, erreurNom, erreurPrenom, erreurDateNaissance}) {
            l.setVisible(false);
            l.setManaged(false);
        }
    }

    private boolean validerFormulaire() {
        masquerToutesLesErreurs();
        boolean valide = true;

        if (champNumEleve.getText().isBlank()) {
            UiFeedback.secouer(champNumEleve);
            UiFeedback.afficherErreur(erreurNumEleve, "Le N° Élève est obligatoire.");
            valide = false;
        } else if (!FORMAT_NUM_ELEVE.matcher(champNumEleve.getText().trim()).matches()) {
            UiFeedback.secouer(champNumEleve);
            UiFeedback.afficherErreur(erreurNumEleve, "Doit être composé de 4 chiffres, ex : 0001.");
            valide = false;
        }

        if (comboEcole.getValue() == null) {
            UiFeedback.secouer(comboEcole);
            UiFeedback.afficherErreur(erreurNumEcole, "Veuillez sélectionner une école.");
            valide = false;
        }

        if (champNom.getText().isBlank()) {
            UiFeedback.secouer(champNom);
            UiFeedback.afficherErreur(erreurNom, "Le nom est obligatoire.");
            valide = false;
        } else if (UiFeedback.contientChiffre(champNom.getText())) {
            UiFeedback.secouer(champNom);
            UiFeedback.afficherErreur(erreurNom, "Ne doit pas contenir de chiffres.");
            valide = false;
        }

        if (UiFeedback.contientChiffre(champPrenom.getText())) {
            UiFeedback.secouer(champPrenom);
            UiFeedback.afficherErreur(erreurPrenom, "Ne doit pas contenir de chiffres.");
            valide = false;
        }

        String texteDate = champDateNaissance.getTexteBrut();
        if (texteDate == null || texteDate.isBlank()) {
            UiFeedback.secouer(champDateNaissance);
            UiFeedback.afficherErreur(erreurDateNaissance, "La date de naissance est obligatoire.");
            valide = false;
        } else if (champDateNaissance.getValue() == null) {
            UiFeedback.secouer(champDateNaissance);
            UiFeedback.afficherErreur(erreurDateNaissance, "Sélection incomplète : choisissez le jour, le mois et l'année.");
            valide = false;
        } else if (champDateNaissance.getValue().isAfter(LocalDate.now())) {
            UiFeedback.secouer(champDateNaissance);
            UiFeedback.afficherErreur(erreurDateNaissance, "La date de naissance ne peut pas être dans le futur.");
            valide = false;
        } else if (champDateNaissance.getValue().isBefore(LocalDate.now().minusYears(25))) {
            UiFeedback.secouer(champDateNaissance);
            UiFeedback.afficherErreur(erreurDateNaissance, "Âge peu plausible pour un élève, vérifiez l'année saisie.");
            valide = false;
        }

        return valide;
    }

    private void ajouter() {
        if (!validerFormulaire()) return;

        // Nom → TOUT EN MAJUSCULES ; Prénom → première lettre en majuscule
        String nom = UiFeedback.toutEnMajuscules(champNom.getText());
        String prenom = UiFeedback.capitaliserPremiereLettre(champPrenom.getText());
        Eleve eleve = new Eleve(champNumEleve.getText().trim(),
                comboEcole.getValue() != null ? comboEcole.getValue().getNumEcole() : "",
                nom, prenom, champDateNaissance.getValue());
        eleveDAO.create(eleve);
        chargerDonnees();
        viderFormulaire();
        afficherToastSucces("Élève ajouté avec succès.");
        org.example.util.JournalActivite.enregistrer("Élève ajouté",
                nom + " " + prenom + " (" + eleve.getNumEleve() + ")",
                org.example.util.JournalActivite.COULEUR_AJOUT);
    }

    private void modifier() {
        Eleve selection = table.getSelectionModel().getSelectedItem();
        if (selection == null) {
            afficherAlerte("Veuillez sélectionner un élève dans le tableau.");
            return;
        }
        if (!validerFormulaire()) return;

        String ancienNum = selection.getNumEleve();
        String nom = UiFeedback.toutEnMajuscules(champNom.getText());
        String prenom = UiFeedback.capitaliserPremiereLettre(champPrenom.getText());
        Eleve eleve = new Eleve(champNumEleve.getText().trim(),
                comboEcole.getValue() != null ? comboEcole.getValue().getNumEcole() : "",
                nom, prenom, champDateNaissance.getValue());
        try {
            eleveDAO.update(ancienNum, eleve);
            chargerDonnees();
            viderFormulaire();
            afficherToastModification("Élève modifié avec succès.");
            org.example.util.JournalActivite.enregistrer("Élève modifié",
                    nom + " " + prenom + " (" + eleve.getNumEleve() + ")",
                    org.example.util.JournalActivite.COULEUR_MODIFICATION);
        } catch (RuntimeException ex) {
            afficherAlerte(ex.getMessage());
        }
    }


    private void supprimer() {
        Eleve selection = table.getSelectionModel().getSelectedItem();
        if (selection == null) {
            afficherAlerte("Veuillez sélectionner un élève dans le tableau.");
            return;
        }
        confirmOverlay.show("l'élève \"" + selection.getNom() + " " + selection.getPrenom() + "\"", () -> {
            eleveDAO.delete(selection.getNumEleve());
            chargerDonnees();
            viderFormulaire();
            afficherToastSuppression("Élève supprimé avec succès.");
            org.example.util.JournalActivite.enregistrer("Élève supprimé",
                    selection.getNom() + " " + selection.getPrenom() + " (" + selection.getNumEleve() + ")",
                    org.example.util.JournalActivite.COULEUR_SUPPRESSION);
        });
    }

    private void viderFormulaire() {
        champNumEleve.clear();
        comboEcole.setValue(null);
        champDateNaissance.setValue(null);
        champNom.clear();
        champPrenom.clear();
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
