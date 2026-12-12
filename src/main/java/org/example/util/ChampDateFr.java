package org.example.util;

import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.stage.Popup;
import javafx.stage.Window;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Champ de saisie de date au format JJ/MM/AAAA, entièrement piloté par un petit calendrier
 * en 3 colonnes (Jour / Mois / Année) — pas de saisie clavier libre, pour éviter les valeurs
 * n'importe quoi (ex : "556677777777") qu'un champ texte libre laissait passer.
 * <p>
 * Comportement voulu : cliquer un jour remplit immédiatement le jour dans le champ mais le
 * calendrier reste ouvert ; on choisit ensuite le mois (qui se remplit à son tour), puis
 * l'année ; une fois les trois renseignés, le calendrier se ferme tout seul.
 */
public class ChampDateFr extends HBox {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private static final String[] MOIS_NOMS = {
            "Janvier", "Février", "Mars", "Avril", "Mai", "Juin",
            "Juillet", "Août", "Septembre", "Octobre", "Novembre", "Décembre"
    };

    private static final String COULEUR_FOND = "#0F172A";
    private static final String COULEUR_BORDURE = "#334155";
    private static final String COULEUR_TEXTE = "#E2E8F0";
    private static final String COULEUR_TEXTE_ATTENUE = "#94A3B8";
    private static final String COULEUR_ACCENT = "#14B8A6";
    private static final String COULEUR_SELECTION = "#0D9488";

    private final TextField champTexte = new TextField();
    private final Popup popup = new Popup();

    private final ListView<Integer> listeJours = new ListView<>();
    private final ListView<Integer> listeMois = new ListView<>();
    private final ListView<Integer> listeAnnees = new ListView<>();

    private final ObjectProperty<LocalDate> valeur = new SimpleObjectProperty<>(null);

    // Sélections en cours de constitution (avant que les 3 ne soient réunies)
    private Integer jourChoisi;
    private Integer moisChoisi;
    private Integer anneeChoisi;
    private boolean miseAJourInterne = false;

    public ChampDateFr() {
        getStyleClass().add("champ-date-fr");
        setSpacing(0);

        champTexte.setPromptText("JJ/MM/AAAA");
        champTexte.setEditable(false);
        champTexte.setCursor(Cursor.HAND);
        champTexte.getStyleClass().add("champ-date-fr-texte");
        HBox.setHgrow(champTexte, Priority.ALWAYS);
        champTexte.setMaxWidth(Double.MAX_VALUE);
        champTexte.setOnMouseClicked(e -> basculerPopup());

        var boutonCalendrier = new javafx.scene.control.Button();
        boutonCalendrier.setGraphic(creerIconeCalendrier());
        boutonCalendrier.setFocusTraversable(false);
        boutonCalendrier.setCursor(Cursor.HAND);
        boutonCalendrier.setStyle("-fx-background-color: transparent; -fx-padding: 0 10 0 6; -fx-cursor: hand;");
        boutonCalendrier.setOnAction(e -> basculerPopup());

        getChildren().addAll(champTexte, boutonCalendrier);

        construirePopup();
    }

    // ------------------------------------------------------------------
    // API publique (compatible avec l'usage précédent)
    // ------------------------------------------------------------------

    public LocalDate getValue() {
        return valeur.get();
    }

    public void setValue(LocalDate date) {
        miseAJourInterne = true;
        valeur.set(date);
        jourChoisi = (date != null) ? date.getDayOfMonth() : null;
        moisChoisi = (date != null) ? date.getMonthValue() : null;
        anneeChoisi = (date != null) ? date.getYear() : null;
        actualiserApercu();
        miseAJourInterne = false;
    }

    public ObjectProperty<LocalDate> valueProperty() {
        return valeur;
    }

    public void setPromptText(String texte) {
        champTexte.setPromptText(texte);
    }

    /** Conservé pour compatibilité d'API : la saisie est désormais toujours pilotée par le calendrier. */
    public void setEditable(boolean editable) {
        // Volontairement ignoré : le champ texte reste en lecture seule, seul le calendrier
        // permet de choisir une date (évite toute saisie clavier invalide).
    }

    /** Texte brut affiché (utile pour distinguer "aucune date choisie" de "date valide"). */
    public String getTexteBrut() {
        return champTexte.getText();
    }

    // ------------------------------------------------------------------
    // Construction du calendrier (3 colonnes : Jour / Mois / Année)
    // ------------------------------------------------------------------

    private void construirePopup() {
        VBox contenu = new VBox(10);
        contenu.setPadding(new Insets(14));
        contenu.setStyle(
                "-fx-background-color: " + COULEUR_FOND + ";"
                        + " -fx-background-radius: 12;"
                        + " -fx-border-color: " + COULEUR_BORDURE + ";"
                        + " -fx-border-radius: 12;"
                        + " -fx-border-width: 1;"
                        + " -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.45), 18, 0, 0, 6);"
        );

        Label titre = new Label("Choisissez le jour, le mois puis l'année");
        titre.setStyle("-fx-text-fill: " + COULEUR_TEXTE_ATTENUE + "; -fx-font-size: 11px; -fx-font-weight: bold;");

        HBox colonnes = new HBox(10);

        VBox colonneJours = construireColonne("Jour", listeJours);
        VBox colonneMois = construireColonne("Mois", listeMois);
        VBox colonneAnnees = construireColonne("Année", listeAnnees);

        colonnes.getChildren().addAll(colonneJours, colonneMois, colonneAnnees);

        listeJours.setItems(construireListeJours());
        listeMois.setItems(FXCollections.observableArrayList(java.util.stream.IntStream.rangeClosed(1, 12).boxed().toList()));
        listeAnnees.setItems(construireListeAnnees());

        listeJours.getSelectionModel().selectedItemProperty().addListener((obs, ancien, nouveau) -> {
            if (nouveau == null) return;
            jourChoisi = nouveau;
            actualiserApercu();
            tenterFinaliser();
        });
        listeMois.getSelectionModel().selectedItemProperty().addListener((obs, ancien, nouveau) -> {
            if (nouveau == null) return;
            moisChoisi = nouveau;
            rafraichirColonneJours();
            actualiserApercu();
            tenterFinaliser();
        });
        listeAnnees.getSelectionModel().selectedItemProperty().addListener((obs, ancien, nouveau) -> {
            if (nouveau == null) return;
            anneeChoisi = nouveau;
            rafraichirColonneJours();
            actualiserApercu();
            tenterFinaliser();
        });

        contenu.getChildren().addAll(titre, colonnes);
        popup.getContent().add(contenu);
        popup.setAutoHide(true);
    }

    private VBox construireColonne(String titre, ListView<Integer> liste) {
        Label label = new Label(titre);
        label.setStyle("-fx-text-fill: " + COULEUR_ACCENT + "; -fx-font-size: 11.5px; -fx-font-weight: bold;");

        liste.setPrefWidth(titre.equals("Mois") ? 110 : 74);
        liste.setPrefHeight(190);
        liste.getStyleClass().add("liste-defilement-accent");
        liste.setStyle(
                "-fx-background-color: transparent; -fx-control-inner-background: " + COULEUR_FOND + ";"
        );
        liste.setCellFactory(lv -> creerCelluleParDefaut());

        VBox colonne = new VBox(6, label, liste);
        colonne.setAlignment(Pos.TOP_CENTER);
        return colonne;
    }

    private ListCell<Integer> creerCelluleParDefaut() {
        return new ListCell<>() {
            @Override
            protected void updateItem(Integer item, boolean vide) {
                super.updateItem(item, vide);
                appliquerStyle(this, item, vide);
            }

            @Override
            public void updateSelected(boolean selected) {
                super.updateSelected(selected);
                appliquerStyle(this, getItem(), isEmpty());
            }
        };
    }

    private void appliquerStyle(ListCell<Integer> cellule, Integer item, boolean vide) {
        if (vide || item == null) {
            cellule.setText(null);
            cellule.setStyle("-fx-background-color: transparent;");
            return;
        }
        cellule.setText(cellule.getListView() == listeMois ? MOIS_NOMS[item - 1] : String.format("%02d", item));
        cellule.setAlignment(Pos.CENTER);
        if (cellule.isSelected()) {
            cellule.setStyle(
                    "-fx-background-color: " + COULEUR_SELECTION + "; -fx-background-radius: 6;"
                            + " -fx-text-fill: white; -fx-font-size: 12.5px; -fx-font-weight: bold;"
            );
        } else {
            cellule.setStyle(
                    "-fx-background-color: transparent; -fx-text-fill: " + COULEUR_TEXTE + ";"
                            + " -fx-font-size: 12.5px;"
            );
        }
    }

    private ObservableList<Integer> construireListeJours() {
        int max = joursDansMois(moisChoisi, anneeChoisi);
        return FXCollections.observableArrayList(java.util.stream.IntStream.rangeClosed(1, max).boxed().toList());
    }

    private ObservableList<Integer> construireListeAnnees() {
        int anneeCourante = LocalDate.now().getYear();
        List<Integer> annees = new java.util.ArrayList<>();
        for (int a = anneeCourante; a >= anneeCourante - 100; a--) {
            annees.add(a);
        }
        return FXCollections.observableArrayList(annees);
    }

    private int joursDansMois(Integer mois, Integer annee) {
        if (mois == null) return 31;
        int anneePourCalcul = (annee != null) ? annee : LocalDate.now().getYear();
        return YearMonth.of(anneePourCalcul, mois).lengthOfMonth();
    }

    /** Régénère la colonne des jours quand le mois ou l'année change (ex : février = 28/29 jours). */
    private void rafraichirColonneJours() {
        int max = joursDansMois(moisChoisi, anneeChoisi);
        Integer selectionActuelle = jourChoisi;
        listeJours.setItems(FXCollections.observableArrayList(java.util.stream.IntStream.rangeClosed(1, max).boxed().toList()));
        if (selectionActuelle != null) {
            int jourClampe = Math.min(selectionActuelle, max);
            jourChoisi = jourClampe;
            listeJours.getSelectionModel().select(Integer.valueOf(jourClampe));
        }
    }

    /** Met à jour l'aperçu du champ texte au fur et à mesure des sélections (ex : "15/03/----"). */
    private void actualiserApercu() {
        String jour = (jourChoisi != null) ? String.format("%02d", jourChoisi) : "--";
        String mois = (moisChoisi != null) ? String.format("%02d", moisChoisi) : "--";
        String annee = (anneeChoisi != null) ? String.valueOf(anneeChoisi) : "----";
        champTexte.setText(jour + "/" + mois + "/" + annee);
    }

    /** Une fois jour + mois + année choisis, construit la date, la publie, et referme le calendrier. */
    private void tenterFinaliser() {
        if (jourChoisi == null || moisChoisi == null || anneeChoisi == null) return;
        try {
            LocalDate date = LocalDate.of(anneeChoisi, moisChoisi, jourChoisi);
            miseAJourInterne = true;
            valeur.set(date);
            champTexte.setText(date.format(FORMAT));
            miseAJourInterne = false;
            popup.hide();
        } catch (Exception ignored) {
            // Combinaison jour/mois/année invalide (ne devrait plus arriver grâce au clamp des jours).
        }
    }

    private void basculerPopup() {
        if (popup.isShowing()) {
            popup.hide();
        } else {
            ouvrirPopup();
        }
    }

    private void ouvrirPopup() {
        Window fenetre = getScene() != null ? getScene().getWindow() : null;
        if (fenetre == null) return;

        // Pré-sélectionne les colonnes si une date est déjà choisie, pour pouvoir la corriger facilement.
        if (jourChoisi != null) listeJours.getSelectionModel().select(jourChoisi);
        if (moisChoisi != null) listeMois.getSelectionModel().select(moisChoisi.intValue() - 1);
        if (anneeChoisi != null) listeAnnees.getSelectionModel().select(Integer.valueOf(anneeChoisi));

        var bornes = localToScreen(0, getHeight());
        double x = (bornes != null) ? bornes.getX() : 0;
        double y = (bornes != null) ? bornes.getY() + 4 : 0;
        popup.show(fenetre, x, y);
    }

    private SVGPath creerIconeCalendrier() {
        SVGPath path = new SVGPath();
        path.setContent(
                "M7 2v2M17 2v2M3.5 8h17M5 4h14a2 2 0 0 1 2 2v13a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z"
        );
        path.setStroke(Color.web(COULEUR_TEXTE_ATTENUE));
        path.setStrokeWidth(1.6);
        path.setFill(Color.TRANSPARENT);
        path.setScaleX(0.85);
        path.setScaleY(0.85);
        return path;
    }
}
