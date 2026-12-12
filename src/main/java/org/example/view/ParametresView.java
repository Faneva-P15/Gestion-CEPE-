package org.example.view;

import javafx.animation.TranslateTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

public class ParametresView extends VBox {

    private static final String THEME_CLAIR = "/styles.css";
    private static final String THEME_SOMBRE = "/styles-dark.css";

    private boolean modeSombreActif = false; // Clair par défaut au premier lancement

    private Rectangle piste;
    private Circle bouton;

    public ParametresView() {
        setSpacing(24);
        setPadding(new Insets(4));

        Label titre = new Label("Paramètres");
        titre.getStyleClass().add("screen-title");

        Label sousTitre = new Label("Personnaliser l'apparence de l'application.");
        sousTitre.getStyleClass().add("screen-subtitle");

        HBox ligneMode = construireLigneModeSombre();

        getChildren().addAll(titre, sousTitre, ligneMode);
    }

    private HBox construireLigneModeSombre() {
        HBox ligne = new HBox(14);
        ligne.setAlignment(Pos.CENTER_LEFT);
        ligne.setMaxWidth(420);
        ligne.setPadding(new Insets(14, 18, 14, 18));
        ligne.getStyleClass().add("card-solid");

        Label icone = new Label("\uD83C\uDF19");
        icone.setStyle("-fx-font-size: 18px;");

        VBox textes = new VBox(2);
        Label labelTitre = new Label("Mode sombre");
        labelTitre.getStyleClass().add("section-title");
        Label labelDescription = new Label("Change l'apparence de l'application");
        labelDescription.getStyleClass().add("screen-subtitle");
        textes.getChildren().addAll(labelTitre, labelDescription);

        Region espace = new Region();
        HBox.setHgrow(espace, javafx.scene.layout.Priority.ALWAYS);

        StackPane interrupteur = construireInterrupteur();

        ligne.getChildren().addAll(icone, textes, espace, interrupteur);
        return ligne;
    }

    private StackPane construireInterrupteur() {
        piste = new Rectangle(44, 24);
        piste.setArcWidth(24);
        piste.setArcHeight(24);
        piste.getStyleClass().add("switch-track-off");

        bouton = new Circle(9);
        bouton.getStyleClass().add("switch-thumb");
        bouton.setTranslateX(-10);
        bouton.setEffect(new javafx.scene.effect.DropShadow(3, Color.rgb(0, 0, 0, 0.3)));

        StackPane interrupteur = new StackPane(piste, bouton);
        interrupteur.setCursor(javafx.scene.Cursor.HAND);
        interrupteur.setOnMouseClicked(e -> basculerTheme());

        return interrupteur;
    }

    private void basculerTheme() {
        modeSombreActif = !modeSombreActif;

        TranslateTransition anim = new TranslateTransition(Duration.millis(150), bouton);
        if (modeSombreActif) {
            anim.setToX(10);
            piste.getStyleClass().setAll("switch-track-on");
            appliquerTheme(THEME_SOMBRE);
        } else {
            anim.setToX(-10);
            piste.getStyleClass().setAll("switch-track-off");
            appliquerTheme(THEME_CLAIR);
        }
        anim.play();
    }

    private void appliquerTheme(String cheminCss) {
        Scene scene = getScene();
        if (scene == null) return;

        scene.getStylesheets().clear();
        scene.getStylesheets().add(getClass().getResource(cheminCss).toExternalForm());
    }
}
