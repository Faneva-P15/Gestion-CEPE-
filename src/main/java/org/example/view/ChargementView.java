package org.example.view;

import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.RotateTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.util.Duration;

/**
 * Petit écran de transition affiché brièvement entre la connexion et le tableau de bord, et
 * entre la déconnexion et l'écran de connexion. Contrairement au splash de démarrage, il n'a
 * pas de logo : juste le nom de l'application et un indicateur rond qui tourne.
 */
public class ChargementView extends StackPane {

    public ChargementView() {
        // Même thème Océan profond + turquoise que Login / Splash / app
        setBackground(new Background(new BackgroundFill(
                new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                        new Stop(0, Color.web("#12304F")),
                        new Stop(1, Color.web("#0B1F3A"))),
                CornerRadii.EMPTY, Insets.EMPTY)));

        // Anneau de chargement en accent turquoise
        Arc anneau = new Arc(0, 0, 18, 18, 0, 270);
        anneau.setType(ArcType.OPEN);
        anneau.setStroke(Color.web("#14B8A6"));
        anneau.setStrokeWidth(3.2);
        anneau.setFill(Color.TRANSPARENT);
        anneau.setStrokeLineCap(javafx.scene.shape.StrokeLineCap.ROUND);

        RotateTransition rotation = new RotateTransition(Duration.seconds(0.85), anneau);
        rotation.setByAngle(360);
        rotation.setCycleCount(Animation.INDEFINITE);
        rotation.setInterpolator(Interpolator.LINEAR);
        rotation.play();

        Label nomApp = new Label("Gestion CEPE");
        nomApp.setStyle("-fx-text-fill: white; -fx-font-size: 15px; -fx-font-weight: bold;");

        Label texteChargement = new Label("Chargement...");
        texteChargement.setStyle("-fx-text-fill: rgba(148, 220, 210, 0.9); -fx-font-size: 12px; -fx-font-weight: 600;");

        VBox contenu = new VBox(16, anneau, nomApp, texteChargement);
        contenu.setAlignment(Pos.CENTER);

        getChildren().add(contenu);
    }
}
