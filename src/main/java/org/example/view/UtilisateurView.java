package org.example.view;

import org.example.util.ConfirmOverlay;


import javafx.animation.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Line;
import javafx.scene.shape.SVGPath;
import javafx.util.Duration;

import org.example.dao.UtilisateurDAO;
import org.example.model.Utilisateur;

public class UtilisateurView extends StackPane {

    private final UtilisateurDAO utilisateurDAO = new UtilisateurDAO();
    private final TableView<Utilisateur> table = new TableView<>();
    private final ObservableList<Utilisateur> data = FXCollections.observableArrayList();

    private final TextField champLogin = new TextField();
    private final PasswordField champMotDePasse = new PasswordField();
    private final TextField champMotDePasseVisible = new TextField();
    private boolean motDePasseVisible = false;
    private final TextField champNom = new TextField();

    // Notification flottante ("toast") affichée en bas, par-dessus le contenu
    private final HBox toast = new HBox();
    private final ConfirmOverlay confirmOverlay = new ConfirmOverlay();
    private final Label toastTexte = new Label();

    public UtilisateurView() {
        VBox contenuPrincipal = new VBox(18);
        contenuPrincipal.setPadding(new Insets(4));

        Label titre = new Label("Utilisateurs");
        titre.getStyleClass().add("screen-title");

        Label sousTitre = new Label("Gérer les comptes ayant accès à l'application.");
        sousTitre.getStyleClass().add("screen-subtitle");

        construireTable();
        VBox carteTable = new VBox(12, creerEnteteSection("Comptes existants"), table);
        carteTable.setPadding(new Insets(16));
        carteTable.getStyleClass().add("card-liste-tinte");

        VBox carteFormulaire = new VBox(14, creerEnteteSection("Fiche utilisateur"), construireFormulaire(), construireBoutons());
        carteFormulaire.setPadding(new Insets(16));
        carteFormulaire.getStyleClass().add("card-formulaire-tinte");

        contenuPrincipal.getChildren().addAll(titre, sousTitre, carteTable, carteFormulaire);

        construireToast();

        getChildren().addAll(contenuPrincipal, toast, confirmOverlay);
        StackPane.setAlignment(confirmOverlay, Pos.CENTER);
        StackPane.setAlignment(toast, Pos.BOTTOM_CENTER);
        StackPane.setMargin(toast, new Insets(0, 0, 24, 0));

        chargerDonnees();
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


    private Label creerEnteteSection(String texte) {
        Label label = new Label(texte);
        label.getStyleClass().add("section-title");
        return label;
    }

    private void construireTable() {
        table.getStyleClass().add("data-table");
        table.setPlaceholder(new Label("Aucun utilisateur enregistré."));

        TableColumn<Utilisateur, String> colLogin = new TableColumn<>("Login");
        colLogin.setCellValueFactory(new PropertyValueFactory<>("login"));

        TableColumn<Utilisateur, String> colNom = new TableColumn<>("Nom");
        colNom.setCellValueFactory(new PropertyValueFactory<>("nom"));

        table.getColumns().addAll(colLogin, colNom);
        table.setItems(data);
        table.setFixedCellSize(32);
        table.setPrefHeight(220);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        table.getSelectionModel().selectedItemProperty().addListener((obs, ancienneSelection, nouvelleSelection) -> {
            if (nouvelleSelection != null) {
                champLogin.setText(nouvelleSelection.getLogin());
                champMotDePasse.setText(nouvelleSelection.getMotDePasse());
                champNom.setText(nouvelleSelection.getNom());
            }
        });
    }

    private GridPane construireFormulaire() {
        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(10);

        grid.add(creerLabelChamp("Login"), 0, 0);
        grid.add(champLogin, 1, 0);

        grid.add(creerLabelChamp("Mot de passe"), 0, 1);
        grid.add(construireChampMotDePasse(), 1, 1);

        grid.add(creerLabelChamp("Nom"), 0, 2);
        grid.add(champNom, 1, 2);

        for (javafx.scene.control.Control champ : new javafx.scene.control.Control[]{champLogin, champNom}) {
            GridPane.setHgrow(champ, Priority.ALWAYS);
            champ.setMaxWidth(Double.MAX_VALUE);
        }

        return grid;
    }

    private HBox construireChampMotDePasse() {
        champMotDePasseVisible.textProperty().bindBidirectional(champMotDePasse.textProperty());
        champMotDePasseVisible.setVisible(false);
        champMotDePasseVisible.setManaged(false);
        champMotDePasseVisible.getStyleClass().add("text-field");

        StackPane pileChamps = new StackPane(champMotDePasse, champMotDePasseVisible);
        HBox.setHgrow(pileChamps, Priority.ALWAYS);

        SVGPath icOeil = creerIconeOeil();
        Line barreOeil = new Line(-7, 7, 7, -7);
        barreOeil.setStroke(Color.web("#64778C"));
        barreOeil.setStrokeWidth(1.3);
        StackPane iconeOeilAvecBarre = new StackPane(icOeil, barreOeil);
        iconeOeilAvecBarre.setCursor(Cursor.HAND);
        iconeOeilAvecBarre.setPadding(new Insets(0, 6, 0, 6));
        iconeOeilAvecBarre.setOnMouseClicked(e -> {
            motDePasseVisible = !motDePasseVisible;
            champMotDePasse.setVisible(!motDePasseVisible);
            champMotDePasse.setManaged(!motDePasseVisible);
            champMotDePasseVisible.setVisible(motDePasseVisible);
            champMotDePasseVisible.setManaged(motDePasseVisible);
            barreOeil.setVisible(!motDePasseVisible);
        });

        HBox conteneur = new HBox(pileChamps, iconeOeilAvecBarre);
        conteneur.setAlignment(Pos.CENTER_LEFT);
        return conteneur;
    }

    private SVGPath creerIconeOeil() {
        SVGPath icone = new SVGPath();
        icone.setContent("M1 12s4-7 11-7 11 7 11 7-4 7-11 7-11-7-11-7z M9,12 a3,3 0 1,0 6,0 a3,3 0 1,0 -6,0");
        icone.setStroke(Color.web("#64778C"));
        icone.setStrokeWidth(1.8);
        icone.setFill(Color.TRANSPARENT);
        icone.setScaleX(0.6);
        icone.setScaleY(0.6);
        return icone;
    }

    private Label creerLabelChamp(String texte) {
        Label label = new Label(texte);
        label.getStyleClass().add("form-label");
        return label;
    }

    private HBox construireBoutons() {
        Button btnAjouter = new Button("Ajouter");
        Button btnModifier = new Button("Modifier");
        Button btnSupprimer = new Button("Supprimer");
        Button btnVider = new Button("Vider le formulaire");

        btnAjouter.getStyleClass().add("btn-primary");
        btnModifier.getStyleClass().add("btn-modifier-vert");
        btnSupprimer.getStyleClass().add("btn-danger");
        btnVider.getStyleClass().add("btn-vider-neutre");

        btnAjouter.setOnAction(e -> ajouter());
        btnModifier.setOnAction(e -> modifier());
        btnSupprimer.setOnAction(e -> supprimer());
        btnVider.setOnAction(e -> viderFormulaire());

        return new HBox(10, btnAjouter, btnModifier, btnSupprimer, btnVider);
    }

    private void chargerDonnees() {
        data.clear();
        data.addAll(utilisateurDAO.findAll());
    }

    private void ajouter() {
        Utilisateur utilisateur = new Utilisateur(champLogin.getText(), champMotDePasse.getText(), champNom.getText());
        utilisateurDAO.create(utilisateur);
        chargerDonnees();
        viderFormulaire();
        afficherToastSucces("Utilisateur ajouté avec succès.");
        org.example.util.JournalActivite.enregistrer("Utilisateur ajouté",
                utilisateur.getNom() + " (" + utilisateur.getLogin() + ")",
                org.example.util.JournalActivite.COULEUR_AJOUT);
    }

    private void modifier() {
        Utilisateur selection = table.getSelectionModel().getSelectedItem();
        if (selection == null) {
            afficherAlerte("Veuillez sélectionner un utilisateur dans le tableau.");
            return;
        }
        Utilisateur utilisateur = new Utilisateur(champLogin.getText(), champMotDePasse.getText(), champNom.getText());
        utilisateurDAO.update(utilisateur);
        chargerDonnees();
        viderFormulaire();
        afficherToastModification("Utilisateur modifié avec succès.");
        org.example.util.JournalActivite.enregistrer("Utilisateur modifié",
                utilisateur.getNom() + " (" + utilisateur.getLogin() + ")",
                org.example.util.JournalActivite.COULEUR_MODIFICATION);
    }

    private void supprimer() {
        Utilisateur selection = table.getSelectionModel().getSelectedItem();
        if (selection == null) {
            afficherAlerte("Veuillez sélectionner un utilisateur dans le tableau.");
            return;
        }
        confirmOverlay.show("l'utilisateur \"" + selection.getNom() + "\" (" + selection.getLogin() + ")", () -> {
            utilisateurDAO.delete(selection.getLogin());
            chargerDonnees();
            viderFormulaire();
            afficherToastSuppression("Utilisateur supprimé avec succès.");
            org.example.util.JournalActivite.enregistrer("Utilisateur supprimé",
                    selection.getNom() + " (" + selection.getLogin() + ")",
                    org.example.util.JournalActivite.COULEUR_SUPPRESSION);
        });
    }

    private void viderFormulaire() {
        champLogin.clear();
        champMotDePasse.clear();
        champNom.clear();
        table.getSelectionModel().clearSelection();
    }

    private void afficherAlerte(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Attention");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
