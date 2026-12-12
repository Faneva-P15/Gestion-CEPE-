package org.example;

import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.example.model.Utilisateur;
import org.example.view.ChargementView;
import org.example.view.LoginView;
import org.example.view.MainView;
import org.example.view.SplashView;

public class MainApp extends Application {

    private static final Duration DUREE_CHARGEMENT = Duration.millis(300);

    @Override
    public void start(Stage primaryStage) {
        primaryStage.setTitle("Gestion CEPE 2022-2023");

        SplashView splashView = new SplashView(() -> afficherLogin(primaryStage));

        Scene sceneSplash = new Scene(splashView, 900, 600);
        primaryStage.setScene(sceneSplash);
        primaryStage.show();
    }

    private void afficherLogin(Stage primaryStage) {
        LoginView loginView = new LoginView(utilisateur -> afficherAppPrincipale(primaryStage, utilisateur));
        // Pas de styles.css ici non plus : LoginView gère déjà tout son style en Java,
        // et .root du CSS global écraserait le fond bleu (même bug que sur le splash).
        Scene sceneLogin = new Scene(loginView, 950, 600);
        primaryStage.setScene(sceneLogin);
    }

    /**
     * Réaffiche l'écran de connexion après une déconnexion, en passant d'abord par le petit
     * écran de chargement (sans logo, juste le nom de l'appli + l'indicateur rond).
     */
    private void afficherLoginAvecChargement(Stage primaryStage) {
        afficherEcranChargement(primaryStage, () -> afficherLogin(primaryStage));
    }

    private void afficherAppPrincipale(Stage primaryStage, Utilisateur utilisateurConnecte) {
        afficherEcranChargement(primaryStage, () -> {
            MainView mainView = new MainView(() -> afficherLoginAvecChargement(primaryStage), utilisateurConnecte);
            Scene sceneApp = new Scene(mainView, 1000, 650);
            sceneApp.getStylesheets().add(getClass().getResource("/styles.css").toExternalForm());
            primaryStage.setScene(sceneApp);
        });
    }

    /**
     * Affiche brièvement l'écran de chargement rond, puis exécute l'action fournie (changer de
     * scène). Utilisé à la fois après une connexion réussie et après une déconnexion.
     */
    private void afficherEcranChargement(Stage primaryStage, Runnable ensuite) {
        ChargementView chargementView = new ChargementView();
        Scene sceneChargement = new Scene(chargementView, primaryStage.getScene().getWidth(), primaryStage.getScene().getHeight());
        primaryStage.setScene(sceneChargement);

        PauseTransition pause = new PauseTransition(DUREE_CHARGEMENT);
        pause.setOnFinished(e -> ensuite.run());
        pause.play();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
