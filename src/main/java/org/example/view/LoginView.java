package org.example.view;

import javafx.animation.*;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.SVGPath;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.util.Duration;

import org.example.dao.UtilisateurDAO;
import org.example.model.Utilisateur;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;

public class LoginView extends StackPane {

    private static final String POLICE_TITRE = "Georgia";
    /** Moins de bulles pour un fond plus aéré (comme l'aperçu). */
    private static final int NB_BULLES = 9;

    private final UtilisateurDAO utilisateurDAO = new UtilisateurDAO();
    private final PasswordField champMotDePasse = new PasswordField();
    private final TextField champMotDePasseVisible = new TextField();
    private final TextField champLogin = new TextField();
    private final Label labelErreur = new Label();
    private VBox carteLogin;
    private StackPane champMdpConteneur;
    private Consumer<Utilisateur> onLoginReussi;
    private boolean motDePasseVisible = false;

    /** Couche dédiée aux bulles : remplit tout l'écran et se redimensionne avec la fenêtre. */
    private final Pane coucheBulles = new Pane();
    private final List<Circle> bulles = new ArrayList<>();
    private final List<Timeline> animationsBulles = new ArrayList<>();
    private final Random aleatoire = new Random();

    // ========================================
    // STYLE DES GRANDES CARTES (SANS OMBRE CSS)
    // ========================================
    private static final String STYLE_CARTE_VERRE =
            "-fx-background-color: rgba(18,40,70,0.55);" +
                    "-fx-background-radius: 22;" +
                    "-fx-border-color: rgba(255,255,255,0.28);" +
                    "-fx-border-width: 1.2;" +
                    "-fx-border-radius: 22;";

    private static final String STYLE_CHAMP_VERRE =
            "-fx-background-color: rgba(255,255,255,0.12);" +
                    "-fx-border-color: rgba(255,255,255,0.28);" +
                    "-fx-border-width: 1.2;" +
                    "-fx-border-radius: 12;" +
                    "-fx-background-radius: 12;";

    private static final String STYLE_CHAMP_VERRE_FOCUS =
            "-fx-background-color: rgba(255,255,255,0.16);" +
                    "-fx-border-color: #14B8A6;" +
                    "-fx-border-width: 1.8;" +
                    "-fx-border-radius: 12;" +
                    "-fx-background-radius: 12;";

    public LoginView(Consumer<Utilisateur> onLoginReussi) {
        this.onLoginReussi = onLoginReussi;

        // Même dégradé « Océan profond » que le thème principal (app-shell)
        setBackground(new Background(new BackgroundFill(
                new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                        new Stop(0, Color.web("#12304F")),
                        new Stop(1, Color.web("#0B1F3A"))),
                CornerRadii.EMPTY, Insets.EMPTY)));

        // Couche de bulles : occupe TOUTE la surface (même agrandie)
        coucheBulles.setMouseTransparent(true);
        coucheBulles.prefWidthProperty().bind(widthProperty());
        coucheBulles.prefHeightProperty().bind(heightProperty());
        getChildren().add(coucheBulles);

        // Recrée / repositionne les bulles dès que la taille de la fenêtre change
        widthProperty().addListener((obs, a, b) -> relancerBulles());
        heightProperty().addListener((obs, a, b) -> relancerBulles());
        // Premier lancement après le premier layout
        sceneProperty().addListener((obs, ancienne, nouvelle) -> {
            if (nouvelle != null) {
                nouvelle.windowProperty().addListener((o, aw, nw) -> {
                    if (nw != null) {
                        nw.showingProperty().addListener((oo, was, is) -> {
                            if (is) relancerBulles();
                        });
                    }
                });
                relancerBulles();
            }
        });

        HBox cartes = new HBox(28);
        cartes.setAlignment(Pos.CENTER);
        cartes.setFillHeight(true);
        cartes.setOpacity(0);
        // Marge pour que les cartes respirent quand la fenêtre grandit
        StackPane.setAlignment(cartes, Pos.CENTER);
        StackPane.setMargin(cartes, new Insets(40, 48, 40, 48));

        VBox cartePresentation = construireCartePresentation();
        carteLogin = construireCarteLogin();
        cartes.getChildren().addAll(cartePresentation, carteLogin);

        getChildren().add(cartes);

        // Redimensionnement responsive des deux cartes
        Runnable adapterCartes = this::adapterTailleCartes;
        widthProperty().addListener((o, a, b) -> adapterCartes.run());
        heightProperty().addListener((o, a, b) -> adapterCartes.run());
        sceneProperty().addListener((o, a, n) -> {
            if (n != null) Platform.runLater(adapterCartes);
        });

        FadeTransition fade = new FadeTransition(Duration.millis(600), cartes);
        fade.setFromValue(0);
        fade.setToValue(1);
        fade.play();
    }

    /** Élargit / agrandit les cartes selon la taille de la fenêtre. */
    private void adapterTailleCartes() {
        double w = getWidth();
        double h = getHeight();
        if (w <= 0 || h <= 0) return;

        // Largeur d'une carte : entre 340 et 480, ~38 % de la fenêtre (moins l'écart)
        double largeurCarte = Math.max(340, Math.min(480, (w - 120) / 2.15));
        // Hauteur : entre 420 et 560, proportionnelle à la fenêtre
        double hauteurCarte = Math.max(420, Math.min(560, h * 0.72));

        for (String id : new String[]{"carte-presentation", "carte-login"}) {
            Node n = lookup("#" + id);
            if (n instanceof Region) {
                Region r = (Region) n;
                r.setPrefSize(largeurCarte, hauteurCarte);
                r.setMinSize(largeurCarte * 0.9, hauteurCarte * 0.9);
                r.setMaxSize(largeurCarte, hauteurCarte);
            }
        }
    }

    /**
     * (Re)crée les bulles sur toute la largeur et la hauteur de la fenêtre.
     * Appelé au démarrage et à chaque redimensionnement.
     */
    private void relancerBulles() {
        double w = getWidth();
        double h = getHeight();
        if (w <= 0 || h <= 0) return;

        // Arrêter les anciennes animations
        for (Timeline t : animationsBulles) {
            t.stop();
        }
        animationsBulles.clear();
        coucheBulles.getChildren().clear();
        bulles.clear();

        for (int i = 0; i < NB_BULLES; i++) {
            // Bulles style « goutte de verre » (comme le mockup)
            double rayon = 12 + aleatoire.nextDouble() * 36;
            double opaciteMax = 0.35 + aleatoire.nextDouble() * 0.25;
            double duree = 14 + aleatoire.nextDouble() * 16;
            double delai = aleatoire.nextDouble() * 8;

            Circle bulle = new Circle(rayon);
            // Dégradé radial = effet bulle d'eau
            bulle.setFill(new RadialGradient(
                    0, 0, 0.32, 0.28, 1, true, CycleMethod.NO_CYCLE,
                    new Stop(0, Color.rgb(255, 255, 255, 0.55)),
                    new Stop(0.45, Color.rgb(200, 220, 255, 0.18)),
                    new Stop(1, Color.rgb(255, 255, 255, 0.04))
            ));
            bulle.setStroke(Color.rgb(255, 255, 255, 0.22));
            bulle.setStrokeWidth(1.0);
            bulle.setOpacity(0);
            // Position X aléatoire sur toute la largeur
            double x = aleatoire.nextDouble() * w;
            bulle.setLayoutX(x);
            bulle.setLayoutY(h + rayon); // démarre sous l'écran

            Timeline flottement = new Timeline(
                    new KeyFrame(Duration.ZERO,
                            new KeyValue(bulle.layoutYProperty(), h + rayon),
                            new KeyValue(bulle.opacityProperty(), 0)),
                    new KeyFrame(Duration.seconds(duree * 0.12),
                            new KeyValue(bulle.opacityProperty(), opaciteMax)),
                    new KeyFrame(Duration.seconds(duree * 0.88),
                            new KeyValue(bulle.opacityProperty(), opaciteMax)),
                    new KeyFrame(Duration.seconds(duree),
                            new KeyValue(bulle.layoutYProperty(), -rayon - 20),
                            new KeyValue(bulle.opacityProperty(), 0))
            );
            flottement.setCycleCount(Animation.INDEFINITE);
            flottement.setDelay(Duration.seconds(delai));
            flottement.play();

            bulles.add(bulle);
            animationsBulles.add(flottement);
            coucheBulles.getChildren().add(bulle);
        }
    }

    // ---------- Carte gauche : logo + présentation ----------

    private VBox construireCartePresentation() {
        StackPane conteneurOmbre = new StackPane();
        conteneurOmbre.setEffect(new DropShadow(32, Color.rgb(0, 0, 0, 0.45)));
        conteneurOmbre.setId("carte-presentation");
        conteneurOmbre.setPrefSize(400, 460);

        VBox carte = new VBox(14);
        carte.setAlignment(Pos.TOP_CENTER);
        carte.setPadding(new Insets(40, 36, 28, 36));
        carte.setStyle(STYLE_CARTE_VERRE);
        VBox.setVgrow(carte, Priority.ALWAYS);
        carte.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        // Bloc titre centré (logo + GESTION CEPE) — comme le mockup
        StackPane logo = construireLogo();
        Label titre = new Label("GESTION CEPE");
        titre.setFont(Font.font(POLICE_TITRE, FontWeight.BOLD, 26));
        titre.setStyle("-fx-text-fill: white;");

        HBox ligneTitre = new HBox(14, logo, titre);
        ligneTitre.setAlignment(Pos.CENTER);
        ligneTitre.setMinHeight(56);
        ligneTitre.setPrefHeight(56);

        Label tagline = new Label("La gestion scolaire simplifiée et sécurisée");
        tagline.setStyle("-fx-text-fill: rgba(220,232,248,0.92); -fx-font-size: 12.5px; -fx-font-weight: 600;");
        tagline.setWrapText(true);
        tagline.setMaxWidth(300);
        tagline.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        tagline.setAlignment(Pos.CENTER);

        // Ligne turquoise (même teinte que « Se connecter »), épaisseur moyenne
        Region ligneSeparation = new Region();
        ligneSeparation.setPrefHeight(2.5);
        ligneSeparation.setMinHeight(2.5);
        ligneSeparation.setMaxHeight(2.5);
        ligneSeparation.setMaxWidth(200);
        ligneSeparation.setPrefWidth(200);
        ligneSeparation.setStyle("-fx-background-color: #0D9488; -fx-background-radius: 2;");
        VBox.setMargin(ligneSeparation, new Insets(10, 0, 6, 0));

        Region espace = new Region();
        VBox.setVgrow(espace, Priority.ALWAYS);

        HBox badge = construireBadgeSecurite();

        carte.getChildren().addAll(ligneTitre, tagline, ligneSeparation, espace, badge);
        conteneurOmbre.getChildren().add(carte);

        VBox wrapper = new VBox(conteneurOmbre);
        wrapper.setAlignment(Pos.CENTER);
        HBox.setHgrow(wrapper, Priority.ALWAYS);
        return wrapper;
    }

    private HBox construireBadgeSecurite() {
        HBox badge = new HBox(12);
        badge.setAlignment(Pos.CENTER_LEFT);
        badge.setPadding(new Insets(14, 16, 14, 16));
        badge.setMaxWidth(Double.MAX_VALUE);
        badge.setStyle(
                "-fx-background-color: rgba(255,255,255,0.08);" +
                        "-fx-background-radius: 12;" +
                        "-fx-border-color: rgba(255,255,255,0.12);" +
                        "-fx-border-width: 1;" +
                        "-fx-border-radius: 12;"
        );

        // Bouclier SVG (style mockup)
        SVGPath bouclier = new SVGPath();
        bouclier.setContent("M12 2 L4 5 v6 c0 5 3.5 9 8 10 4.5-1 8-5 8-10 V5 z");
        bouclier.setFill(Color.web("#14B8A6"));
        bouclier.setScaleX(1.1);
        bouclier.setScaleY(1.1);
        SVGPath check = new SVGPath();
        check.setContent("M9 12 l2 2 4-4");
        check.setStroke(Color.WHITE);
        check.setStrokeWidth(1.6);
        check.setFill(Color.TRANSPARENT);
        check.setScaleX(1.1);
        check.setScaleY(1.1);
        StackPane icone = new StackPane(bouclier, check);
        icone.setPrefSize(28, 28);

        VBox textes = new VBox(2);
        Label ligne1 = new Label("Système sécurisé");
        ligne1.setStyle("-fx-text-fill: white; -fx-font-size: 12px; -fx-font-weight: bold;");
        Label ligne2 = new Label("Vos données sont protégées");
        ligne2.setStyle("-fx-text-fill: rgba(220,232,248,0.85); -fx-font-size: 10.5px;");
        textes.getChildren().addAll(ligne1, ligne2);

        badge.getChildren().addAll(icone, textes);
        return badge;
    }

    // ---------- Carte droite : formulaire de connexion ----------

    private VBox construireCarteLogin() {
        StackPane conteneurOmbre = new StackPane();
        conteneurOmbre.setEffect(new DropShadow(28, Color.rgb(0, 0, 0, 0.55)));
        conteneurOmbre.setId("carte-login");
        conteneurOmbre.setPrefSize(390, 450);

        VBox carte = new VBox(14);
        // TOP_CENTER comme la carte gauche → « Bienvenue ! » aligné avec « GESTION CEPE »
        carte.setAlignment(Pos.TOP_CENTER);
        carte.setPadding(new Insets(36, 32, 28, 32));
        carte.setStyle(STYLE_CARTE_VERRE);
        VBox.setVgrow(carte, Priority.ALWAYS);
        carte.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        Label titre = new Label("Bienvenue !");
        titre.setFont(Font.font(POLICE_TITRE, FontWeight.BOLD, 28));
        titre.setStyle("-fx-text-fill: white;");
        // Même hauteur de ligne que le titre gauche
        titre.setMinHeight(48);
        titre.setPrefHeight(48);
        titre.setAlignment(Pos.CENTER);

        Label sousTitre = new Label("Connectez-vous à votre compte");
        sousTitre.setStyle("-fx-text-fill: rgba(232,240,251,0.9); -fx-font-size: 12.5px; -fx-font-weight: 600;");

        HBox conteneurLogin = construireChampAvecIcone(champLogin, "Nom d'utilisateur", creerIconePersonne());
        StackPane champMdp = construireChampMotDePasse();

        labelErreur.setStyle("-fx-text-fill: #FFB4A8; -fx-font-size: 11px; -fx-font-weight: 600;");
        labelErreur.setVisible(false);
        labelErreur.setManaged(false);

        Hyperlink motDePasseOublie = new Hyperlink("Mot de passe oublié ?");
        motDePasseOublie.setStyle("-fx-text-fill: rgba(255,255,255,0.85); -fx-font-size: 11px; -fx-font-weight: 600; -fx-underline: true;");
        motDePasseOublie.setOnAction(e -> {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Mot de passe oublié");
            alert.setHeaderText(null);
            alert.setContentText("Veuillez contacter l'administrateur système pour réinitialiser votre mot de passe.");
            alert.showAndWait();
        });
        HBox ligneOubli = new HBox(motDePasseOublie);
        ligneOubli.setAlignment(Pos.CENTER_RIGHT);
        ligneOubli.setMaxWidth(Double.MAX_VALUE);

        Button btnConnexion = new Button("Se connecter");
        btnConnexion.setMaxWidth(Double.MAX_VALUE);
        btnConnexion.setStyle(
                "-fx-background-color: #0D9488;" +
                        "-fx-text-fill: white;" +
                        "-fx-font-size: 13px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-padding: 12;" +
                        "-fx-background-radius: 10;" +
                        "-fx-cursor: hand;"
        );
        btnConnexion.setOnAction(e -> tenterConnexion());

        // Léger effet hover
        btnConnexion.setOnMouseEntered(e -> btnConnexion.setStyle(
                "-fx-background-color: #0F766E;" +
                        "-fx-text-fill: white;" +
                        "-fx-font-size: 13px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-padding: 12;" +
                        "-fx-background-radius: 10;" +
                        "-fx-cursor: hand;"
        ));
        btnConnexion.setOnMouseExited(e -> btnConnexion.setStyle(
                "-fx-background-color: #0D9488;" +
                        "-fx-text-fill: white;" +
                        "-fx-font-size: 13px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-padding: 12;" +
                        "-fx-background-radius: 10;" +
                        "-fx-cursor: hand;"
        ));

        champLogin.setOnAction(e -> tenterConnexion());
        champMotDePasse.setOnAction(e -> tenterConnexion());
        champMotDePasseVisible.setOnAction(e -> tenterConnexion());

        carte.getChildren().addAll(titre, sousTitre, conteneurLogin, champMdp, labelErreur, ligneOubli, btnConnexion);

        conteneurOmbre.getChildren().add(carte);

        VBox wrapper = new VBox(conteneurOmbre);
        wrapper.setAlignment(Pos.CENTER);
        HBox.setHgrow(wrapper, Priority.ALWAYS);
        return wrapper;
    }

    private HBox construireChampAvecIcone(TextField champ, String placeholder, javafx.scene.Node icone) {
        champ.setPromptText(placeholder);
        champ.setStyle("-fx-background-color: transparent; -fx-border-width: 0; -fx-font-size: 13px; -fx-font-weight: 600; -fx-text-fill: white; -fx-prompt-text-fill: #C7D6E8;");
        HBox.setHgrow(champ, Priority.ALWAYS);

        HBox conteneur = new HBox(10, icone, champ);
        conteneur.setAlignment(Pos.CENTER_LEFT);
        conteneur.setPadding(new Insets(11, 14, 11, 14));
        conteneur.setStyle(STYLE_CHAMP_VERRE);
        conteneur.setMaxWidth(Double.MAX_VALUE);

        champ.focusedProperty().addListener((obs, ancien, focus) -> {
            conteneur.setStyle(focus ? STYLE_CHAMP_VERRE_FOCUS : STYLE_CHAMP_VERRE);
        });

        return conteneur;
    }

    private StackPane construireChampMotDePasse() {
        champMotDePasseVisible.textProperty().bindBidirectional(champMotDePasse.textProperty());
        champMotDePasseVisible.setVisible(false);
        champMotDePasseVisible.setManaged(false);

        StackPane pileChamps = new StackPane(champMotDePasse, champMotDePasseVisible);

        SVGPath icOeil = creerIconeOeil();
        Line barreOeil = new Line(-7, 7, 7, -7);
        barreOeil.setStroke(Color.web("#C7D6E8"));
        barreOeil.setStrokeWidth(1.3);
        StackPane iconeOeilAvecBarre = new StackPane(icOeil, barreOeil);
        iconeOeilAvecBarre.setCursor(javafx.scene.Cursor.HAND);
        iconeOeilAvecBarre.setOnMouseClicked(e -> {
            motDePasseVisible = !motDePasseVisible;
            champMotDePasse.setVisible(!motDePasseVisible);
            champMotDePasse.setManaged(!motDePasseVisible);
            champMotDePasseVisible.setVisible(motDePasseVisible);
            champMotDePasseVisible.setManaged(motDePasseVisible);
            barreOeil.setVisible(!motDePasseVisible);
        });

        champMotDePasse.setPromptText("Mot de passe");
        champMotDePasse.setStyle("-fx-background-color: transparent; -fx-border-width: 0; -fx-font-size: 13px; -fx-font-weight: 600; -fx-text-fill: white; -fx-prompt-text-fill: #C7D6E8;");
        champMotDePasseVisible.setStyle("-fx-background-color: transparent; -fx-border-width: 0; -fx-font-size: 13px; -fx-font-weight: 600; -fx-text-fill: white;");

        HBox conteneur = new HBox(10, creerIconeCadenas(), pileChamps, iconeOeilAvecBarre);
        conteneur.setAlignment(Pos.CENTER_LEFT);
        conteneur.setPadding(new Insets(11, 14, 11, 14));
        conteneur.setStyle(STYLE_CHAMP_VERRE);
        HBox.setHgrow(pileChamps, Priority.ALWAYS);

        Runnable maj = () -> {
            boolean focus = champMotDePasse.isFocused() || champMotDePasseVisible.isFocused();
            conteneur.setStyle(focus ? STYLE_CHAMP_VERRE_FOCUS : STYLE_CHAMP_VERRE);
        };
        champMotDePasse.focusedProperty().addListener((obs, a, f) -> maj.run());
        champMotDePasseVisible.focusedProperty().addListener((obs, a, f) -> maj.run());

        champMdpConteneur = new StackPane(conteneur);
        return champMdpConteneur;
    }

    // ---------- Icônes vectorielles ----------

    private SVGPath creerIconePersonne() {
        SVGPath icone = new SVGPath();
        icone.setContent("M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2 M8,7 a4,4 0 1,0 8,0 a4,4 0 1,0 -8,0");
        icone.setStroke(Color.web("#C7D6E8"));
        icone.setStrokeWidth(1.8);
        icone.setFill(Color.TRANSPARENT);
        icone.setScaleX(0.6);
        icone.setScaleY(0.6);
        return icone;
    }

    private SVGPath creerIconeCadenas() {
        SVGPath icone = new SVGPath();
        icone.setContent("M5,11 h14 a2,2 0 0 1 2,2 v7 a2,2 0 0 1 -2,2 h-14 a2,2 0 0 1 -2,-2 v-7 a2,2 0 0 1 2,-2 z M7,11 V7 a5,5 0 0 1 10,0 v4");
        icone.setStroke(Color.web("#C7D6E8"));
        icone.setStrokeWidth(1.8);
        icone.setFill(Color.TRANSPARENT);
        icone.setScaleX(0.6);
        icone.setScaleY(0.6);
        return icone;
    }

    private SVGPath creerIconeOeil() {
        SVGPath icone = new SVGPath();
        icone.setContent("M1 12s4-7 11-7 11 7 11 7-4 7-11 7-11-7-11-7z M9,12 a3,3 0 1,0 6,0 a3,3 0 1,0 -6,0");
        icone.setStroke(Color.web("#C7D6E8"));
        icone.setStrokeWidth(1.8);
        icone.setFill(Color.TRANSPARENT);
        icone.setScaleX(0.6);
        icone.setScaleY(0.6);
        return icone;
    }

    private StackPane construireLogo() {
        // Logo type mockup (cercle + toque bien visibles)
        Circle cercle = new Circle(28);
        cercle.setFill(Color.TRANSPARENT);
        cercle.setStroke(Color.WHITE);
        cercle.setStrokeWidth(1.8);

        SVGPath toque = new SVGPath();
        toque.setContent("M12 3L2 8l10 5 10-5-10-5z M6 10.5V16c0 1.5 2.5 3 6 3s6-1.5 6-3v-5.5");
        toque.setStroke(Color.WHITE);
        toque.setStrokeWidth(1.35);
        toque.setFill(Color.TRANSPARENT);
        toque.setScaleX(1.45);
        toque.setScaleY(1.45);

        StackPane logo = new StackPane(cercle, toque);
        logo.setPrefSize(58, 58);
        logo.setMinSize(58, 58);
        return logo;
    }

    // ---------- Logique de connexion ----------

    private void tenterConnexion() {
        String login = champLogin.getText();
        String motDePasse = champMotDePasse.getText();

        if (login.isEmpty() || motDePasse.isEmpty()) {
            afficherErreur("Veuillez remplir tous les champs.");
            jouerAnimationSecousse();
            return;
        }

        Utilisateur utilisateur = utilisateurDAO.verifierIdentifiants(login, motDePasse);
        if (utilisateur != null) {
            onLoginReussi.accept(utilisateur);
        } else {
            afficherErreur("Identifiants incorrects.");
            jouerAnimationSecousse();
        }
    }

    private void afficherErreur(String message) {
        labelErreur.setText(message);
        labelErreur.setVisible(true);
        labelErreur.setManaged(true);
    }

    /** Animation de secousse conservée (identifiants incorrects / champs vides). */
    private void jouerAnimationSecousse() {
        TranslateTransition secousse = new TranslateTransition(Duration.millis(60), champMdpConteneur);
        secousse.setFromX(0);
        secousse.setByX(10);
        secousse.setCycleCount(6);
        secousse.setAutoReverse(true);
        secousse.play();
    }
}
