package org.example.view;

import javafx.animation.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;
import javafx.scene.shape.SVGPath;
import javafx.scene.text.Font;
import javafx.scene.text.FontPosture;
import javafx.scene.text.FontWeight;
import javafx.util.Duration;

public class SplashView extends StackPane {

    public SplashView(Runnable onChargementTermine) {
        // Même dégradé « Océan profond » que le thème principal (app-shell)
        setBackground(new Background(new BackgroundFill(
                new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                        new Stop(0, Color.web("#12304F")),
                        new Stop(1, Color.web("#0B1F3A"))),
                CornerRadii.EMPTY, Insets.EMPTY)));

        // Feuille de style dédiée à la barre de progression (scopée à ce composant uniquement)
        getStylesheets().add(getClass().getResource("/splash-progress.css").toExternalForm());

        // Cercles décoratifs animés (rotation continue)
        Group cercle1 = creerCercleAnime(130, 2, 0.10, 4, 0.7, 18, true);
        cercle1.setTranslateX(320);
        cercle1.setTranslateY(-220);

        Group cercle2 = creerCercleAnime(90, 1.5, 0.14, 3, 0.6, 14, false);
        cercle2.setTranslateX(-320);
        cercle2.setTranslateY(220);

        // Contenu central
        VBox contenu = new VBox(6);
        contenu.setAlignment(Pos.CENTER);

        StackPane logo = construireLogo();

        Label titre = new Label("Gestion CEPE");
        titre.setFont(Font.font("System", FontWeight.BOLD, 24));
        titre.setStyle("-fx-text-fill: white;");

        Label citation = new Label("« Chaque note compte, chaque élève progresse »");
        citation.setFont(Font.font("System", FontPosture.ITALIC, 12));
        citation.setStyle("-fx-text-fill: #A8C5D8;");
        citation.setWrapText(true);
        citation.setMaxWidth(260);
        citation.setAlignment(Pos.CENTER);
        citation.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);

        Region espace = new Region();
        espace.setPrefHeight(40);

        ProgressBar barreChargement = new ProgressBar(0);
        barreChargement.setPrefWidth(200);
        barreChargement.getStyleClass().add("splash-progress");

        Label labelPourcentage = new Label("0%");
        labelPourcentage.setStyle("-fx-text-fill: #7EB8B0; -fx-font-size: 11px;");

        contenu.getChildren().addAll(logo, titre, citation, espace, barreChargement, labelPourcentage);
        VBox.setMargin(logo, new Insets(0, 0, 12, 0));
        VBox.setMargin(citation, new Insets(4, 0, 0, 0));

        getChildren().addAll(cercle1, cercle2, contenu);

        // Animation du logo (pulsation continue)
        ScaleTransition pulsation = new ScaleTransition(Duration.millis(1200), logo);
        pulsation.setFromX(1);
        pulsation.setFromY(1);
        pulsation.setToX(1.08);
        pulsation.setToY(1.08);
        pulsation.setCycleCount(Animation.INDEFINITE);
        pulsation.setAutoReverse(true);
        pulsation.play();

        // Mise à jour du pourcentage affiché en fonction de la progression
        barreChargement.progressProperty().addListener((obs, ancienne, nouvelle) -> {
            int pourcentage = (int) Math.round(nouvelle.doubleValue() * 100);
            labelPourcentage.setText(pourcentage + "%");
        });

        // Animation de la barre de progression (0 -> 100% en 3,8 secondes)
        Timeline timeline = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(barreChargement.progressProperty(), 0)),
                new KeyFrame(Duration.seconds(3.8), new KeyValue(barreChargement.progressProperty(), 1))
        );
        timeline.setOnFinished(e -> {
            FadeTransition disparition = new FadeTransition(Duration.millis(500), this);
            disparition.setFromValue(1);
            disparition.setToValue(0);
            disparition.setOnFinished(ev -> onChargementTermine.run());
            disparition.play();
        });
        timeline.play();
    }

    private Group creerCercleAnime(double rayon, double epaisseurTrait, double opaciteTrait,
                                   double rayonPoint, double opacitePoint,
                                   double dureeSecondes, boolean sensHoraire) {
        Circle grandCercle = new Circle(rayon);
        grandCercle.setFill(Color.TRANSPARENT);
        grandCercle.setStroke(Color.rgb(255, 255, 255, opaciteTrait));
        grandCercle.setStrokeWidth(epaisseurTrait);

        Circle point = new Circle(rayonPoint);
        point.setFill(Color.rgb(255, 255, 255, opacitePoint));
        point.setTranslateY(-rayon);

        Group groupe = new Group(grandCercle, point);

        RotateTransition rotation = new RotateTransition(Duration.seconds(dureeSecondes), groupe);
        rotation.setByAngle(sensHoraire ? 360 : -360);
        rotation.setCycleCount(Animation.INDEFINITE);
        rotation.setInterpolator(Interpolator.LINEAR);
        rotation.play();

        return groupe;
    }

    private StackPane construireLogo() {
        Circle cercle = new Circle(32);
        cercle.setFill(Color.TRANSPARENT);
        cercle.setStroke(Color.WHITE);
        cercle.setStrokeWidth(1.5);

        SVGPath toque = new SVGPath();
        toque.setContent("M12 3L2 8l10 5 10-5-10-5z M6 10.5V16c0 1.5 2.5 3 6 3s6-1.5 6-3v-5.5");
        toque.setStroke(Color.WHITE);
        toque.setStrokeWidth(1.3);
        toque.setFill(Color.TRANSPARENT);
        toque.setScaleX(1.5);
        toque.setScaleY(1.5);

        return new StackPane(cercle, toque);
    }
}
