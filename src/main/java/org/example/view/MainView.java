package org.example.view;

import javafx.animation.TranslateTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.Duration;

import org.example.dao.UtilisateurDAO;
import org.example.model.Utilisateur;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.UUID;

public class MainView extends BorderPane {

    private static final String THEME_CLAIR = "/styles.css";
    private static final String THEME_SOMBRE = "/styles-dark.css";

    // Dossier où sont copiées les photos de profil choisies par les utilisateurs
    private static final String DOSSIER_AVATARS =
            org.example.util.ConnexionBD.DOSSIER_DONNEES.resolve("avatars").toString();

    // Palette couleurs (option 1 — style macOS)
    private static final String[] COULEURS_AVATAR = {
            "#3B82F6", "#22C55E", "#F59E0B", "#EF4444", "#A855F7", "#4F46E5",
            "#0D9488", "#EC4899", "#EAB308", "#06B6D4", "#94A3B8", "#F97316"
    };

    private static final String[] EMOJIS_AVATAR = {
            "😀", "😁", "😎", "😍", "😉", "😐", "🤔", "😇", "😂", "😢", "😭", "😮",
            "🐶", "🐱", "🦊", "🐼", "🦁", "🐰", "🤖", "👽", "🦄", "🦉", "🐯", "🐸"
    };

    private static final String[] MEMOJIS_AVATAR = {
            "🐵", "🐭", "🐹", "🐻", "🐨", "🐷", "🐮", "🐔", "🐧", "🐦", "🐤", "🦆",
            "🦅", "🦉", "🦇", "🐺", "🐗", "🐴", "🦄", "🐝", "🐛", "🦋", "🐌", "🐞"
    };

    private static final String[] SUGGESTIONS_AVATAR = {
            "🌸", "🌻", "🌺", "🌹", "⚽", "🏀", "🎾", "🏈", "🎯", "🎸", "🎹", "🌍",
            "⚡", "❄️", "🔥", "🍀", "🎓", "📚", "✏️", "🏆", "⭐", "💡", "🔬", "🧮"
    };

    private final VBox contenu = new VBox();
    private final UtilisateurDAO utilisateurDAO = new UtilisateurDAO();
    private Runnable onDeconnexion;
    private Utilisateur utilisateurConnecte;

    private boolean modeSombreActif = false;
    private Rectangle piste;
    private Circle bouton;

    private StackPane avatarConteneur;
    private Label labelNomProfil;
    private Button boutonActif;
    private final java.util.List<Button> boutonsMenu = new java.util.ArrayList<>();

    public MainView() {
        this(null, new Utilisateur("invite", "", "Invité", null));
    }

    public MainView(Runnable onDeconnexion) {
        this(onDeconnexion, new Utilisateur("invite", "", "Invité", null));
    }

    public MainView(Runnable onDeconnexion, Utilisateur utilisateurConnecte) {
        this.onDeconnexion = onDeconnexion;
        this.utilisateurConnecte = utilisateurConnecte;

        // Style général de la vue principale : dégradé bleu "verre"
        getStyleClass().add("app-shell");
        setPadding(new Insets(16));

        // Sidebar à gauche sur toute la hauteur (logo Éducation uniquement en haut)
        setLeft(construireSidebar());

        contenu.setPadding(new Insets(24));
        contenu.setSpacing(20);
        contenu.getStyleClass().add("content-panel");
        afficherVue(new DashboardView());

        ScrollPane scrollContenu = new ScrollPane(contenu);
        scrollContenu.setFitToWidth(true);
        scrollContenu.getStyleClass().add("content-scroll");
        VBox.setVgrow(scrollContenu, Priority.ALWAYS);

        scrollContenu.viewportBoundsProperty().addListener((obs, ancienneValeur, nouvelleValeur) ->
                contenu.setMinHeight(nouvelleValeur.getHeight())
        );

        // Header + contenu à droite de la sidebar (comme le mockup :
        // « Gestion CEPE » n'apparaît plus au-dessus du menu)
        BorderPane zoneDroite = new BorderPane();
        zoneDroite.setTop(construireBarreDuHaut());
        zoneDroite.setCenter(scrollContenu);
        BorderPane.setMargin(zoneDroite, new Insets(0, 0, 0, 12));

        setCenter(zoneDroite);
    }

    private HBox construireBarreDuHaut() {
        HBox barre = new HBox(14);
        barre.setAlignment(Pos.CENTER_LEFT);
        barre.setPadding(new Insets(2, 8, 16, 4));
        barre.getStyleClass().add("topbar");

        Label titre = new Label("Gestion CEPE");
        titre.getStyleClass().add("topbar-title");
        // Police stylée, taille proche du mockup
        titre.setStyle("-fx-font-family: 'Georgia', 'Palatino Linotype', 'Book Antiqua', serif;"
                + " -fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: white;"
                + " -fx-letter-spacing: 0.4px;");

        // Date du jour (pas l'année scolaire)
        String dateAujourdhui = LocalDate.now()
                .format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRENCH));
        // Capitaliser la première lettre
        if (!dateAujourdhui.isEmpty()) {
            dateAujourdhui = dateAujourdhui.substring(0, 1).toUpperCase(Locale.FRENCH) + dateAujourdhui.substring(1);
        }
        Label labelDate = new Label(dateAujourdhui);
        labelDate.setStyle("-fx-text-fill: rgba(255,255,255,0.85); -fx-font-size: 12.5px; -fx-font-weight: 600;");

        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);

        // Profil déplacé ici (même fonctions : photo + renommage)
        HBox blocProfil = construireBlocProfil();
        blocProfil.setStyle("-fx-background-color: rgba(255,255,255,0.10); -fx-background-radius: 10;");

        Button btnAideTopbar = creerBoutonIconeAide();

        // Ordre demandé : Date → Profil → Aide
        barre.getChildren().addAll(titre, espace, labelDate, blocProfil, btnAideTopbar);
        return barre;
    }

    /**
     * Bouton "Aide" affiché en haut à droite, sous forme d'icône seule (sans texte),
     * à la place de l'ancien badge "Administrateur".
     */
    private Button creerBoutonIconeAide() {
        Image image = new Image(getClass().getResourceAsStream("/icons/help.png"));
        ImageView imageView = new ImageView(image);
        imageView.setFitWidth(30);
        imageView.setFitHeight(30);
        imageView.setPreserveRatio(true);

        Button bouton = new Button();
        bouton.setGraphic(imageView);
        bouton.getStyleClass().add("btn-icone-aide");
        bouton.setCursor(Cursor.HAND);
        bouton.setTooltip(new Tooltip("Aide"));
        bouton.setOnAction(e -> afficherVue(new AideView()));
        return bouton;
    }

    private VBox construireSidebar() {
        VBox sidebar = new VBox(4);
        sidebar.setPadding(new Insets(14));
        sidebar.setPrefWidth(210);
        sidebar.getStyleClass().add("sidebar");

        Button btnDashboard = creerBouton("Tableau de bord", "/icons/dashboard.png");
        Button btnEcoles = creerBouton("Écoles", "/icons/school.png");
        Button btnEleves = creerBouton("Élèves", "/icons/graduate-2.png");
        Button btnMatieres = creerBouton("Matières", "/icons/book.png");
        Button btnNotes = creerBouton("Notes", "/icons/note.png");
        Button btnDeliberation = creerBouton("Délibération", "/icons/trophy.png");
        Button btnUtilisateurs = creerBouton("Utilisateurs", "/icons/user.png");
        Button btnDeconnexion = creerBouton("Déconnexion", "/icons/log-out.png");

        boutonsMenu.clear();
        boutonsMenu.addAll(java.util.List.of(
                btnDashboard, btnEcoles, btnEleves, btnMatieres, btnNotes, btnDeliberation, btnUtilisateurs
        ));
        btnDashboard.setOnAction(e -> { activerBoutonMenu(btnDashboard); afficherVue(new DashboardView()); });
        btnEcoles.setOnAction(e -> { activerBoutonMenu(btnEcoles); afficherVue(new EcoleView()); });
        btnEleves.setOnAction(e -> { activerBoutonMenu(btnEleves); afficherVue(new EleveView()); });
        btnMatieres.setOnAction(e -> { activerBoutonMenu(btnMatieres); afficherVue(new MatiereView()); });
        btnNotes.setOnAction(e -> { activerBoutonMenu(btnNotes); afficherVue(new NoteView()); });
        btnDeliberation.setOnAction(e -> { activerBoutonMenu(btnDeliberation); afficherVue(new DeliberationView()); });
        btnUtilisateurs.setOnAction(e -> { activerBoutonMenu(btnUtilisateurs); afficherVue(new UtilisateurView()); });
        activerBoutonMenu(btnDashboard);
        btnDeconnexion.setOnAction(e -> {
            if (onDeconnexion != null) {
                onDeconnexion.run();
            }
        });

        HBox ligneModeSombre = construireLigneModeSombre();

        Region espace = new Region();
        VBox.setVgrow(espace, Priority.ALWAYS);

        Separator separateur1 = new Separator();
        separateur1.getStyleClass().add("sidebar-separator");

        Separator separateur2 = new Separator();
        separateur2.getStyleClass().add("sidebar-separator");

        // Logo + titre en haut du menu
        HBox brand = construireBrandSidebar();

        sidebar.getChildren().addAll(
                brand,
                btnDashboard, btnEcoles, btnEleves, btnMatieres, btnNotes, btnDeliberation, btnUtilisateurs,
                separateur1,
                ligneModeSombre,
                espace,
                separateur2,
                btnDeconnexion
        );

        return sidebar;
    }

    /**
     * Logo (toque) + « Éducation / Excellence & avenir » — taille lisible sans tronquer le texte.
     */
    private HBox construireBrandSidebar() {
        HBox brand = new HBox(12);
        brand.setAlignment(Pos.CENTER_LEFT);
        brand.setPadding(new Insets(6, 6, 16, 6));

        javafx.scene.shape.Circle cercle = new javafx.scene.shape.Circle(24);
        cercle.setFill(javafx.scene.paint.Color.TRANSPARENT);
        cercle.setStroke(javafx.scene.paint.Color.web("#14B8A6"));
        cercle.setStrokeWidth(2.2);

        javafx.scene.shape.SVGPath toque = new javafx.scene.shape.SVGPath();
        toque.setContent("M12 3L2 8l10 5 10-5-10-5z M6 10.5V16c0 1.5 2.5 3 6 3s6-1.5 6-3v-5.5");
        toque.setStroke(javafx.scene.paint.Color.WHITE);
        toque.setStrokeWidth(1.3);
        toque.setFill(javafx.scene.paint.Color.TRANSPARENT);
        toque.setScaleX(1.35);
        toque.setScaleY(1.35);

        StackPane logo = new StackPane(cercle, toque);
        logo.setPrefSize(52, 52);
        logo.setMinSize(52, 52);

        VBox textes = new VBox(2);
        Label nom = new Label("Éducation");
        nom.getStyleClass().add("sidebar-brand");
        nom.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: white;");
        Label sous = new Label("Excellence & avenir");
        sous.setStyle("-fx-font-size: 11px; -fx-text-fill: rgba(255,255,255,0.70);");
        textes.getChildren().addAll(nom, sous);

        brand.getChildren().addAll(logo, textes);
        return brand;
    }


    private HBox construireBlocProfil() {
        HBox bloc = new HBox(10);
        bloc.setAlignment(Pos.CENTER_LEFT);
        bloc.setPadding(new Insets(8, 10, 8, 10));
        bloc.getStyleClass().add("sidebar-profile");

        avatarConteneur = construireAvatar(46);

        labelNomProfil = new Label(utilisateurConnecte.getNom());
        labelNomProfil.getStyleClass().add("sidebar-profile-name");
        labelNomProfil.setCursor(Cursor.HAND);
        labelNomProfil.setOnMouseClicked(e -> activerRenommage());

        VBox.setVgrow(labelNomProfil, Priority.ALWAYS);
        bloc.getChildren().addAll(avatarConteneur, labelNomProfil);

        return bloc;
    }

    /**
     * Construit l'avatar circulaire (photo si définie, sinon pastille colorée avec initiales),
     * avec un overlay "Modifier" qui apparaît au survol et ouvre le sélecteur au clic.
     */
    private StackPane construireAvatar(double taille) {
        StackPane conteneur = new StackPane();
        conteneur.setPrefSize(taille, taille);
        conteneur.setMaxSize(taille, taille);
        conteneur.setCursor(Cursor.HAND);

        Node image = creerVisuelAvatar(taille);

        Label overlay = new Label("✎");
        overlay.getStyleClass().add("sidebar-avatar-overlay");
        overlay.setPrefSize(taille, taille);
        overlay.setMaxSize(taille, taille);
        overlay.setAlignment(Pos.CENTER);
        overlay.setVisible(false);

        Circle masque = new Circle(taille / 2.0, taille / 2.0, taille / 2.0);
        overlay.setClip(masque);

        conteneur.getChildren().addAll(image, overlay);

        conteneur.setOnMouseEntered(e -> overlay.setVisible(true));
        conteneur.setOnMouseExited(e -> overlay.setVisible(false));
        conteneur.setOnMouseClicked(e -> ouvrirSelecteurAvatar(conteneur));

        return conteneur;
    }

    /**
     * Visuel avatar : color:#hex | emoji:🙂 | chemin fichier image | défaut pastille.
     */
    private Node creerVisuelAvatar(double taille) {
        return creerVisuelAvatarPourValeur(utilisateurConnecte.getPhoto(), taille);
    }

    private Node creerVisuelAvatarPourValeur(String photo, double taille) {
        if (photo != null && photo.startsWith("color:")) {
            return creerPastilleInitiales(photo.substring(6), taille);
        }
        if (photo != null && photo.startsWith("emoji:")) {
            return creerPastilleEmoji(photo.substring(6), taille);
        }
        if (photo != null && !photo.isBlank()) {
            File fichier = new File(photo);
            if (!fichier.isAbsolute()) {
                fichier = org.example.util.ConnexionBD.DOSSIER_DONNEES.resolve(photo).toFile();
            }
            if (fichier.exists()) {
                ImageView vue = new ImageView(new Image(fichier.toURI().toString()));
                vue.setFitWidth(taille);
                vue.setFitHeight(taille);
                vue.setPreserveRatio(false);
                Circle clip = new Circle(taille / 2.0, taille / 2.0, taille / 2.0);
                vue.setClip(clip);
                return vue;
            }
        }
        return creerPastilleInitiales("#0D9488", taille);
    }

    private StackPane creerPastilleInitiales(String couleurHex, double taille) {
        Circle cercle = new Circle(taille / 2.0);
        try {
            cercle.setFill(Color.web(couleurHex));
        } catch (Exception e) {
            cercle.setFill(Color.web("#0D9488"));
        }
        String initiales = extraireInitiales(utilisateurConnecte.getNom());
        Label label = new Label(initiales);
        label.setStyle("-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: " + (taille * 0.36) + "px;");
        StackPane pastille = new StackPane(cercle, label);
        pastille.setPrefSize(taille, taille);
        pastille.setMaxSize(taille, taille);
        return pastille;
    }

    private StackPane creerPastilleEmoji(String emoji, double taille) {
        Circle cercle = new Circle(taille / 2.0);
        cercle.setFill(Color.web("#1E293B"));
        cercle.setStroke(Color.web("#334155"));
        cercle.setStrokeWidth(1.5);
        Label label = new Label(emoji);
        label.setStyle("-fx-font-size: " + (taille * 0.48) + "px;");
        StackPane pastille = new StackPane(cercle, label);
        pastille.setPrefSize(taille, taille);
        pastille.setMaxSize(taille, taille);
        return pastille;
    }

    private String extraireInitiales(String nom) {
        if (nom == null || nom.isBlank()) return "?";
        String[] parties = nom.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(2, parties.length); i++) {
            if (!parties[i].isEmpty()) {
                sb.append(Character.toUpperCase(parties[i].charAt(0)));
            }
        }
        return sb.length() > 0 ? sb.toString() : "?";
    }

    /**
     * Dialogue photo de profil façon macOS (option 1) :
     * menu gauche Couleurs / Emojis / Memojis / Suggestions / Parcourir,
     * aperçu central, Annuler / Enregistrer.
     */
    private void ouvrirSelecteurAvatar(Node ancre) {
        Stage dialog = new Stage();
        dialog.initOwner(getScene().getWindow());
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.initStyle(StageStyle.TRANSPARENT);
        dialog.setTitle("Photo de profil");

        // Valeur temporaire tant que l'utilisateur n'a pas cliqué Enregistrer
        final String[] selectionTemp = {
                utilisateurConnecte.getPhoto() != null ? utilisateurConnecte.getPhoto() : "color:#0D9488"
        };

        StackPane apercuConteneur = new StackPane();
        apercuConteneur.setPrefSize(96, 96);
        apercuConteneur.setMinSize(96, 96);
        Runnable rafraichirApercu = () -> {
            apercuConteneur.getChildren().setAll(creerVisuelAvatarPourValeur(selectionTemp[0], 96));
        };
        rafraichirApercu.run();

        // Zone centrale (grille)
        ScrollPane zoneContenu = new ScrollPane();
        zoneContenu.setFitToWidth(true);
        zoneContenu.setStyle("-fx-background: transparent; -fx-background-color: transparent;");
        zoneContenu.setPrefHeight(280);
        zoneContenu.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

        // Boutons menu gauche
        VBox menuGauche = new VBox(4);
        menuGauche.setPadding(new Insets(8, 8, 8, 8));
        menuGauche.setPrefWidth(150);
        menuGauche.setStyle("-fx-background-color: #151C2C;");

        Button[] boutonsMenu = new Button[5];
        ImageView[] iconesVueMenu = new ImageView[5];
        String[] labelsMenu = {"Couleurs", "Emojis", "Memojis", "Suggestions", "Parcourir"};
        String[] iconesMenu = {
                "/icons/menu-couleurs.png", "/icons/menu-emojis.png", "/icons/menu-memojis.png",
                "/icons/menu-suggestions.png", "/icons/menu-parcourir.png"
        };
        String[] iconesMenuActives = {
                "/icons/menu-couleurs-active.png", "/icons/menu-emojis-active.png", "/icons/menu-memojis-active.png",
                "/icons/menu-suggestions-active.png", "/icons/menu-parcourir-active.png"
        };

        Runnable afficherCouleurs = () -> {
            FlowPane grille = new FlowPane(14, 14);
            grille.setPadding(new Insets(16));
            grille.setAlignment(Pos.CENTER);
            for (String c : COULEURS_AVATAR) {
                Circle sw = new Circle(22);
                sw.setFill(Color.web(c));
                sw.setCursor(Cursor.HAND);
                sw.setStroke(Color.TRANSPARENT);
                sw.setStrokeWidth(3);
                if (("color:" + c).equals(selectionTemp[0])) {
                    sw.setStroke(Color.WHITE);
                }
                sw.setOnMouseClicked(ev -> {
                    selectionTemp[0] = "color:" + c;
                    rafraichirApercu.run();
                    // Mettre à jour les contours
                    for (Node n : grille.getChildren()) {
                        if (n instanceof Circle) {
                            ((Circle) n).setStroke(Color.TRANSPARENT);
                        }
                    }
                    sw.setStroke(Color.WHITE);
                });
                grille.getChildren().add(sw);
            }
            zoneContenu.setContent(grille);
        };

        java.util.function.Consumer<String[]> afficherEmojis = (liste) -> {
            FlowPane grille = new FlowPane(10, 10);
            grille.setPadding(new Insets(12));
            grille.setAlignment(Pos.CENTER);
            for (String em : liste) {
                StackPane cell = new StackPane();
                cell.setPrefSize(52, 52);
                cell.setStyle("-fx-background-color: #1E293B; -fx-background-radius: 12; -fx-cursor: hand;");
                Label lb = new Label(em);
                lb.setStyle("-fx-font-size: 26px;");
                cell.getChildren().add(lb);
                cell.setOnMouseClicked(ev -> {
                    selectionTemp[0] = "emoji:" + em;
                    rafraichirApercu.run();
                });
                cell.setOnMouseEntered(ev ->
                        cell.setStyle("-fx-background-color: #334155; -fx-background-radius: 12; -fx-cursor: hand;"));
                cell.setOnMouseExited(ev ->
                        cell.setStyle("-fx-background-color: #1E293B; -fx-background-radius: 12; -fx-cursor: hand;"));
                grille.getChildren().add(cell);
            }
            zoneContenu.setContent(grille);
        };

        for (int i = 0; i < labelsMenu.length; i++) {
            final int idx = i;
            ImageView icone = new ImageView(new Image(getClass().getResourceAsStream(iconesMenu[i])));
            icone.setFitWidth(18);
            icone.setFitHeight(18);
            icone.setPreserveRatio(true);
            iconesVueMenu[i] = icone;

            Button b = new Button(labelsMenu[i]);
            b.setGraphic(icone);
            b.setGraphicTextGap(10);
            b.setMaxWidth(Double.MAX_VALUE);
            b.setAlignment(Pos.CENTER_LEFT);
            b.setStyle(
                    "-fx-background-color: transparent; -fx-text-fill: #CBD5E1; -fx-font-size: 13px;"
                            + " -fx-padding: 10 12; -fx-background-radius: 8; -fx-cursor: hand;"
            );
            b.setOnAction(e -> {
                for (int j = 0; j < boutonsMenu.length; j++) {
                    Button bb = boutonsMenu[j];
                    if (bb != null) {
                        bb.setStyle(
                                "-fx-background-color: transparent; -fx-text-fill: #CBD5E1; -fx-font-size: 13px;"
                                        + " -fx-padding: 10 12; -fx-background-radius: 8; -fx-cursor: hand;"
                        );
                        iconesVueMenu[j].setImage(new Image(getClass().getResourceAsStream(iconesMenu[j])));
                    }
                }
                b.setStyle(
                        "-fx-background-color: #0D9488; -fx-text-fill: white; -fx-font-size: 13px;"
                                + " -fx-padding: 10 12; -fx-background-radius: 8; -fx-cursor: hand; -fx-font-weight: bold;"
                );
                icone.setImage(new Image(getClass().getResourceAsStream(iconesMenuActives[idx])));
                switch (idx) {
                    case 0 -> afficherCouleurs.run();
                    case 1 -> afficherEmojis.accept(EMOJIS_AVATAR);
                    case 2 -> afficherEmojis.accept(MEMOJIS_AVATAR);
                    case 3 -> afficherEmojis.accept(SUGGESTIONS_AVATAR);
                    case 4 -> {
                        String chemin = choisirPhotoSansEnregistrer(dialog);
                        if (chemin != null) {
                            selectionTemp[0] = chemin;
                            rafraichirApercu.run();
                        }
                    }
                    default -> {
                    }
                }
            });
            boutonsMenu[i] = b;
            menuGauche.getChildren().add(b);
        }

        // Activer Couleurs par défaut
        boutonsMenu[0].fire();

        VBox zoneDroite = new VBox(16);
        zoneDroite.setAlignment(Pos.TOP_CENTER);
        zoneDroite.setPadding(new Insets(20, 20, 12, 20));
        zoneDroite.setStyle("-fx-background-color: #0F172A;");
        HBox.setHgrow(zoneDroite, Priority.ALWAYS);

        Label titreDroite = new Label("Photo de profil");
        titreDroite.setStyle("-fx-text-fill: white; -fx-font-size: 16px; -fx-font-weight: bold;");

        zoneDroite.getChildren().addAll(titreDroite, apercuConteneur, zoneContenu);

        HBox corps = new HBox(menuGauche, zoneDroite);

        Button btnAnnuler = new Button("Annuler");
        btnAnnuler.setStyle(
                "-fx-background-color: #334155; -fx-text-fill: white; -fx-font-size: 13px;"
                        + " -fx-padding: 8 18; -fx-background-radius: 8; -fx-cursor: hand;"
        );
        btnAnnuler.setOnAction(e -> dialog.close());

        Button btnEnregistrer = new Button("Enregistrer");
        btnEnregistrer.setStyle(
                "-fx-background-color: #0D9488; -fx-text-fill: white; -fx-font-size: 13px; -fx-font-weight: bold;"
                        + " -fx-padding: 8 18; -fx-background-radius: 8; -fx-cursor: hand;"
        );
        btnEnregistrer.setOnAction(e -> {
            enregistrerNouvelleValeurPhoto(selectionTemp[0]);
            dialog.close();
        });

        HBox barreBoutons = new HBox(12, btnAnnuler, btnEnregistrer);
        barreBoutons.setAlignment(Pos.CENTER_RIGHT);
        barreBoutons.setPadding(new Insets(12, 20, 16, 20));
        barreBoutons.setStyle("-fx-background-color: #0F172A;");

        VBox racine = new VBox(corps, barreBoutons);
        racine.setStyle(
                "-fx-background-color: #0F172A; -fx-background-radius: 16;"
                        + " -fx-border-color: rgba(255,255,255,0.12); -fx-border-width: 1; -fx-border-radius: 16;"
        );
        racine.setEffect(new DropShadow(28, Color.rgb(0, 0, 0, 0.55)));
        racine.setPrefSize(560, 480);

        Scene scene = new Scene(racine);
        scene.setFill(Color.TRANSPARENT);
        dialog.setScene(scene);
        dialog.showAndWait();
    }

    /**
     * FileChooser sans enregistrer tout de suite (l'utilisateur valide avec Enregistrer).
     * @return chemin copié dans avatars/, ou null si annulé
     */
    private String choisirPhotoSansEnregistrer(Stage owner) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choisir une photo de profil");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg", "*.gif")
        );
        File fichierChoisi = chooser.showOpenDialog(owner);
        if (fichierChoisi == null) return null;

        try {
            Path dossierAvatars = Paths.get(DOSSIER_AVATARS);
            if (!Files.exists(dossierAvatars)) {
                Files.createDirectories(dossierAvatars);
            }
            String extension = "";
            String nomOriginal = fichierChoisi.getName();
            int pointIndex = nomOriginal.lastIndexOf('.');
            if (pointIndex >= 0) {
                extension = nomOriginal.substring(pointIndex);
            }
            String nomFichierCible = utilisateurConnecte.getLogin() + "_" + UUID.randomUUID() + extension;
            Path cible = dossierAvatars.resolve(nomFichierCible);
            Files.copy(fichierChoisi.toPath(), cible, StandardCopyOption.REPLACE_EXISTING);
            return cible.toString();
        } catch (IOException ex) {
            System.err.println("Erreur lors de la copie de la photo de profil : " + ex.getMessage());
            return null;
        }
    }

    private void enregistrerNouvelleValeurPhoto(String nouvelleValeurPhoto) {
        utilisateurConnecte.setPhoto(nouvelleValeurPhoto);
        avatarConteneur.getChildren().set(0, creerVisuelAvatar(46));
        try {
            utilisateurDAO.updateProfil(
                    utilisateurConnecte.getLogin(),
                    utilisateurConnecte.getNom(),
                    utilisateurConnecte.getPhoto()
            );
        } catch (RuntimeException ex) {
            afficherErreurEnregistrement(ex);
        }
    }

    /**
     * Fait passer le nom du profil en mode édition (façon "renommer" un fichier) :
     * un TextField remplace le Label, pré-rempli et sélectionné, validé par Entrée ou perte
     * de focus.
     */
    private void activerRenommage() {
        HBox parent = (HBox) labelNomProfil.getParent();
        int index = parent.getChildren().indexOf(labelNomProfil);

        TextField champEdition = new TextField(utilisateurConnecte.getNom());
        champEdition.getStyleClass().add("sidebar-profile-name-edit");
        // Style inline de secours pour garantir un texte lisible (fond clair + texte sombre)
        champEdition.setStyle(
                "-fx-background-color: #ffffff; -fx-text-fill: #0f172a; " +
                "-fx-prompt-text-fill: #94a3b8; -fx-font-size: 13px; -fx-font-weight: 600; " +
                "-fx-border-color: #3b82f6; -fx-border-width: 1.5; -fx-border-radius: 6; " +
                "-fx-background-radius: 6; -fx-padding: 4 8 4 8;"
        );
        HBox.setHgrow(champEdition, Priority.ALWAYS);

        Runnable valider = () -> {
            String nouveauNom = champEdition.getText().trim();
            if (!nouveauNom.isEmpty()) {
                String ancienNom = utilisateurConnecte.getNom();
                utilisateurConnecte.setNom(nouveauNom);
                labelNomProfil.setText(nouveauNom);
                try {
                    utilisateurDAO.updateProfil(
                            utilisateurConnecte.getLogin(),
                            nouveauNom,
                            utilisateurConnecte.getPhoto()
                    );
                } catch (RuntimeException ex) {
                    // L'enregistrement en base a échoué : on revient à l'ancien nom pour ne pas
                    // laisser croire que le changement a été pris en compte, et on prévient l'utilisateur.
                    utilisateurConnecte.setNom(ancienNom);
                    labelNomProfil.setText(ancienNom);
                    afficherErreurEnregistrement(ex);
                }
            }
            parent.getChildren().set(index, labelNomProfil);
        };

        champEdition.setOnAction(e -> valider.run());
        champEdition.focusedProperty().addListener((obs, ancienFocus, nouveauFocus) -> {
            if (!nouveauFocus) valider.run();
        });

        parent.getChildren().set(index, champEdition);
        champEdition.requestFocus();
        champEdition.selectAll();
    }

    /**
     * Affiche une alerte claire quand l'enregistrement du profil (nom ou photo) échoue en base,
     * au lieu de laisser l'erreur passer silencieusement en console. Le cas le plus fréquent est
     * l'absence de la colonne "photo" (migration_ajout_photo.sql non exécutée sur la base).
     */
    private void afficherErreurEnregistrement(RuntimeException ex) {
        System.err.println("Erreur lors de l'enregistrement du profil : " + ex.getMessage());

        Alert alerte = new Alert(Alert.AlertType.ERROR);
        alerte.setTitle("Enregistrement impossible");
        alerte.setHeaderText("Le changement n'a pas pu être enregistré");
        alerte.setContentText(
                "Une erreur est survenue lors de l'enregistrement en base de données.\n\n" +
                        "Cause probable : la colonne \"photo\" n'existe pas encore dans la table " +
                        "\"utilisateur\" de ta base Postgres.\n\n" +
                        "Solution : exécute le script migration_ajout_photo.sql (fourni avec le projet) " +
                        "sur ta base, puis relance l'application.\n\n" +
                        "Détail technique : " + ex.getMessage()
        );
        alerte.getButtonTypes().setAll(ButtonType.OK);
        alerte.showAndWait();
    }

    private HBox construireLigneModeSombre() {
        HBox ligne = new HBox(12);
        ligne.setAlignment(Pos.CENTER_LEFT);
        ligne.setPadding(new Insets(10, 12, 10, 12));

        StackPane badgeIcone = creerBadgeIcone("/icons/moon.png");

        Label label = new Label("Mode sombre");
        label.getStyleClass().add("mode-label");

        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);

        StackPane interrupteur = construireInterrupteur();

        ligne.getChildren().addAll(badgeIcone, label, espace, interrupteur);
        return ligne;
    }

    private StackPane construireInterrupteur() {
        piste = new Rectangle(40, 22);
        piste.setArcWidth(22);
        piste.setArcHeight(22);
        piste.getStyleClass().add("switch-track-off");

        bouton = new Circle(8);
        bouton.getStyleClass().add("switch-thumb");
        bouton.setTranslateX(-9);
        bouton.setEffect(new DropShadow(3, Color.rgb(0, 0, 0, 0.3)));

        StackPane interrupteur = new StackPane(piste, bouton);
        interrupteur.setCursor(Cursor.HAND);
        interrupteur.setOnMouseClicked(e -> basculerTheme());

        return interrupteur;
    }

    private void basculerTheme() {
        modeSombreActif = !modeSombreActif;

        TranslateTransition anim = new TranslateTransition(Duration.millis(150), bouton);
        if (modeSombreActif) {
            anim.setToX(9);
            piste.getStyleClass().setAll("switch-track-on");
            appliquerTheme(THEME_SOMBRE);
        } else {
            anim.setToX(-9);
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

    private Button creerBouton(String texte, String cheminIcone) {
        Button btn = new Button(texte);
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.getStyleClass().add("sidebar-button");

        StackPane badgeIcone = creerBadgeIcone(cheminIcone);
        if (badgeIcone != null) {
            btn.setGraphic(badgeIcone);
            btn.setGraphicTextGap(12);
        }

        return btn;
    }

    private Button creerBouton(String texte) {
        Button btn = new Button(texte);
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.getStyleClass().add("sidebar-button");
        return btn;
    }

    private StackPane creerBadgeIcone(String cheminIcone) {
        try {
            Image image = new Image(getClass().getResourceAsStream(cheminIcone));
            ImageView imageView = new ImageView(image);
            imageView.setFitWidth(18);
            imageView.setFitHeight(18);
            imageView.setPreserveRatio(true);

            StackPane badge = new StackPane(imageView);
            badge.getStyleClass().add("sidebar-icon-badge");
            return badge;
        } catch (Exception ex) {
            System.err.println("Icône introuvable : " + cheminIcone);
            return null;
        }
    }

    private void activerBoutonMenu(Button bouton) {
        for (Button b : boutonsMenu) {
            b.getStyleClass().remove("sidebar-button-active");
        }
        if (bouton != null && !bouton.getStyleClass().contains("sidebar-button-active")) {
            bouton.getStyleClass().add("sidebar-button-active");
        }
        boutonActif = bouton;
    }

    private void afficherVue(Region vue) {
        contenu.getChildren().setAll(vue);
    }
}
