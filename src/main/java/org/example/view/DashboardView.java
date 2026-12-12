package org.example.view;

import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

import org.example.dao.EcoleDAO;
import org.example.dao.EleveDAO;
import org.example.dao.MatiereDAO;
import org.example.dao.NoteDAO;
import org.example.model.Eleve;
import org.example.service.DeliberationService;
import org.example.util.ChartAnimations;

import java.util.List;
import java.util.Map;

/**
 * Tableau de bord modernisé : cartes stats, graphique, résultats, top 5.
 * Fonds teintés (card-liste-tinte / card-formulaire-tinte) comme les autres écrans.
 */
public class DashboardView extends VBox {

    private static final String ANNEE = "2022-2023";
    private static final double SEUIL = 9.75;

    private final EcoleDAO ecoleDAO = new EcoleDAO();
    private final EleveDAO eleveDAO = new EleveDAO();
    private final MatiereDAO matiereDAO = new MatiereDAO();
    private final NoteDAO noteDAO = new NoteDAO();
    private final DeliberationService deliberationService = new DeliberationService();

    public DashboardView() {
        setSpacing(18);
        setPadding(new Insets(8, 10, 10, 10));

        Label titre = new Label("Tableau de bord");
        titre.getStyleClass().add("screen-title");

        Label sousTitre = new Label("Année scolaire : " + ANNEE);
        sousTitre.getStyleClass().add("screen-subtitle");

        getChildren().addAll(
                titre,
                sousTitre,
                construireCartesStatistiques(),
                construireLigneMilieu(),
                construireLigneBas()
        );
    }

    // ------------------------------------------------------------------ Cartes stats
    private HBox construireCartesStatistiques() {
        int nbEcoles = ecoleDAO.findAll().size();
        int nbEleves = eleveDAO.findAll().size();
        int nbMatieres = matiereDAO.findAll().size();
        int nbNotes = noteDAO.findAll().size();

        // Estimation % notes : eleves * matieres vs notes saisies
        String detailNotes;
        int attendu = nbEleves * Math.max(nbMatieres, 1);
        if (nbEleves == 0 || nbMatieres == 0) {
            detailNotes = "Aucune donnée";
        } else {
            int pct = (int) Math.min(100, Math.round(100.0 * nbNotes / attendu));
            detailNotes = pct + " % complété";
        }

        HBox ligne = new HBox(14);
        ligne.getChildren().addAll(
                creerCarteStat("/icons/school.png", String.valueOf(nbEcoles), "Écoles",
                        nbEcoles + " établissement" + (nbEcoles > 1 ? "s" : ""), "#3b82f6"),
                creerCarteStat("/icons/graduate-2.png", String.valueOf(nbEleves), "Élèves",
                        "Sur " + nbEcoles + " école" + (nbEcoles > 1 ? "s" : ""), "#22c55e"),
                creerCarteStat("/icons/book.png", String.valueOf(nbMatieres), "Matières",
                        "Coefficients définis", "#8b5cf6"),
                creerCarteStat("/icons/note.png", String.valueOf(nbNotes), "Notes saisies",
                        detailNotes, "#f59e0b")
        );
        for (javafx.scene.Node n : ligne.getChildren()) {
            HBox.setHgrow(n, Priority.ALWAYS);
        }
        return ligne;
    }

    private VBox creerCarteStat(String iconPath, String valeur, String label, String detail, String accent) {
        VBox carte = new VBox(8);
        carte.setPadding(new Insets(16, 18, 16, 18));
        carte.getStyleClass().add("card-liste-tinte");
        carte.setStyle(carte.getStyle() + "; -fx-border-color: transparent transparent transparent " + accent
                + "; -fx-border-width: 0 0 0 4; -fx-border-radius: 10; -fx-background-radius: 10;");

        HBox haut = new HBox(12);
        haut.setAlignment(Pos.CENTER_LEFT);

        StackPane badge = new StackPane();
        badge.setPrefSize(42, 42);
        badge.setMinSize(42, 42);
        badge.setStyle("-fx-background-color: " + accent + "22; -fx-background-radius: 12;");
        ImageView iv = chargerIcone(iconPath, 22);
        if (iv != null) badge.getChildren().add(iv);
        else {
            Label fallback = new Label("•");
            fallback.setStyle("-fx-text-fill: " + accent + "; -fx-font-size: 18px;");
            badge.getChildren().add(fallback);
        }

        VBox textes = new VBox(2);
        Label lblValeur = new Label(valeur);
        lblValeur.getStyleClass().add("dash-stat-value");
        Label lblNom = new Label(label);
        lblNom.getStyleClass().add("dash-stat-label");
        textes.getChildren().addAll(lblValeur, lblNom);

        haut.getChildren().addAll(badge, textes);

        Label lblDetail = new Label(detail);
        lblDetail.setStyle("-fx-font-size: 11.5px; -fx-text-fill: " + accent + "; -fx-font-weight: 600;");

        carte.getChildren().addAll(haut, lblDetail);
        return carte;
    }

    // ------------------------------------------------------------------ Graphique + résultats
    private HBox construireLigneMilieu() {
        HBox ligne = new HBox(14);

        VBox blocGraphique = new VBox(10);
        blocGraphique.setPadding(new Insets(16));
        blocGraphique.getStyleClass().add("card-liste-tinte");
        Label titreG = new Label("Répartition des moyennes");
        titreG.getStyleClass().add("section-title");
        blocGraphique.getChildren().addAll(titreG, construireGraphique());
        HBox.setHgrow(blocGraphique, Priority.ALWAYS);

        VBox blocResultats = construireBlocResultats();
        blocResultats.setPrefWidth(340);
        blocResultats.setMinWidth(300);

        ligne.getChildren().addAll(blocGraphique, blocResultats);
        return ligne;
    }

    private BarChart<String, Number> construireGraphique() {
        CategoryAxis axeX = new CategoryAxis();
        NumberAxis axeY = new NumberAxis();
        axeY.setLabel("Nombre d'élèves");
        axeY.setForceZeroInRange(true);
        axeY.setMinorTickVisible(false);
        axeX.setTickLabelGap(4);

        BarChart<String, Number> chart = new BarChart<>(axeX, axeY);
        chart.setLegendVisible(false);
        chart.setPrefHeight(240);
        chart.setCategoryGap(18);
        chart.setBarGap(4);
        chart.setAnimated(false);
        chart.setStyle("-fx-background-color: transparent;");
        chart.getStyleClass().add("moyennes-chart");

        int[] tranches = new int[5];
        Map<Eleve, Double> moyennes = deliberationService.calculerMoyennesTousLesEleves(ANNEE);
        for (double moyenne : moyennes.values()) {
            if (moyenne < 5) tranches[0]++;
            else if (moyenne < 10) tranches[1]++;
            else if (moyenne < 12) tranches[2]++;
            else if (moyenne < 15) tranches[3]++;
            else tranches[4]++;
        }

        int max = 0;
        for (int t : tranches) max = Math.max(max, t);
        if (max > 0) {
            axeY.setAutoRanging(false);
            axeY.setLowerBound(0);
            axeY.setUpperBound(Math.max(max + 1, 5));
            axeY.setTickUnit(1);
        }

        String[] labels = {"0-5", "5-10", "10-12", "12-15", "15-20"};
        XYChart.Series<String, Number> serie = new XYChart.Series<>();
        for (int i = 0; i < tranches.length; i++) {
            // Toujours ajouter la valeur (même 0) pour garder les catégories visibles
            serie.getData().add(new XYChart.Data<>(labels[i], tranches[i]));
        }
        chart.getData().setAll(serie);
        ChartAnimations.animerFonduMontee(chart);
        return chart;
    }

    private VBox construireBlocResultats() {
        VBox bloc = new VBox(14);
        bloc.setPadding(new Insets(16));
        bloc.getStyleClass().add("card-liste-tinte");

        Label titre = new Label("Résultats délibération");
        titre.getStyleClass().add("section-title");

        int total = eleveDAO.findAll().size();
        int reussis = deliberationService.listeReussite(ANNEE).size();
        int echoues = deliberationService.listeEchec(ANNEE).size();
        int admis6e = deliberationService.listeAdmisEn6e(ANNEE).size();

        HBox anneaux = new HBox(12);
        anneaux.setAlignment(Pos.CENTER);
        anneaux.getChildren().addAll(
                creerAnneau("Seuil", String.format("%.2f", SEUIL).replace('.', ',') + "/20", "#3b82f6"),
                creerAnneau("Réussis", String.valueOf(reussis), "#22c55e"),
                creerAnneau("Échoués", String.valueOf(echoues), "#ef4444"),
                creerAnneau("Admis 6e", String.valueOf(admis6e), "#0ea5e9")
        );

        String pctR = total == 0 ? "—" : String.format("%.1f %%", 100.0 * reussis / total);
        String pctE = total == 0 ? "—" : String.format("%.1f %%", 100.0 * echoues / total);
        String pctA = total == 0 ? "—" : String.format("%.1f %%", 100.0 * admis6e / total);

        HBox pourcents = new HBox(8);
        pourcents.setAlignment(Pos.CENTER);
        pourcents.getChildren().addAll(
                creerBadgePct(pctR, "#22c55e"),
                creerBadgePct(pctE, "#ef4444"),
                creerBadgePct(pctA, "#0ea5e9")
        );

        Label legende = new Label("Réussis  ·  Échoués  ·  Admis en 6e");
        legende.setStyle("-fx-font-size: 11px; -fx-text-fill: #94a3b8;");
        HBox legBox = new HBox(legende);
        legBox.setAlignment(Pos.CENTER);

        bloc.getChildren().addAll(titre, anneaux, pourcents, legBox);
        return bloc;
    }

    private VBox creerAnneau(String label, String valeur, String couleur) {
        StackPane cercle = new StackPane();
        Circle outer = new Circle(28);
        outer.setFill(Color.web(couleur + "18"));
        outer.setStroke(Color.web(couleur));
        outer.setStrokeWidth(3);

        Label val = new Label(valeur);
        val.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: " + couleur + ";");
        cercle.getChildren().addAll(outer, val);

        Label lbl = new Label(label);
        lbl.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b; -fx-font-weight: 600;");

        VBox box = new VBox(6, cercle, lbl);
        box.setAlignment(Pos.CENTER);
        return box;
    }

    private Label creerBadgePct(String texte, String couleur) {
        Label b = new Label(texte);
        b.setStyle(
                "-fx-background-color: " + couleur + "18; -fx-text-fill: " + couleur + "; " +
                "-fx-font-size: 11px; -fx-font-weight: 700; -fx-padding: 3 10 3 10; " +
                "-fx-background-radius: 20;"
        );
        return b;
    }

    // ------------------------------------------------------------------ Top 5 + résumé
    private HBox construireLigneBas() {
        HBox ligne = new HBox(14);

        VBox top5 = construireTop5();
        HBox.setHgrow(top5, Priority.ALWAYS);

        VBox resume = construireResume();
        resume.setPrefWidth(340);
        resume.setMinWidth(300);

        ligne.getChildren().addAll(top5, resume);
        return ligne;
    }

    private VBox construireTop5() {
        VBox bloc = new VBox(12);
        bloc.setPadding(new Insets(16));
        bloc.getStyleClass().add("card-liste-tinte");

        HBox enTete = new HBox(8);
        enTete.setAlignment(Pos.CENTER_LEFT);
        ImageView trophy = chargerIcone("/icons/trophy.png", 18);
        Label titre = new Label("Top 5 par mérite");
        titre.getStyleClass().add("section-title");
        if (trophy != null) enTete.getChildren().addAll(trophy, titre);
        else enTete.getChildren().add(titre);

        bloc.getChildren().add(enTete);

        List<Map.Entry<Eleve, Double>> classement = deliberationService.classementParMerite(ANNEE);
        int limite = Math.min(5, classement.size());

        if (limite == 0) {
            Label vide = new Label("Aucun élève classé pour le moment.");
            vide.getStyleClass().add("dash-muted");
            bloc.getChildren().add(vide);
            return bloc;
        }

        String[] couleursRang = {"#f59e0b", "#94a3b8", "#b45309", "#64748b", "#64748b"};
        for (int i = 0; i < limite; i++) {
            Map.Entry<Eleve, Double> entry = classement.get(i);
            Eleve el = entry.getKey();
            double moy = entry.getValue();

            HBox row = new HBox(12);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setPadding(new Insets(8, 10, 8, 10));
            row.getStyleClass().add("dash-rank-row");

            Label rang = new Label(String.valueOf(i + 1));
            rang.setMinSize(28, 28);
            rang.setAlignment(Pos.CENTER);
            rang.setStyle(
                    "-fx-background-color: " + couleursRang[i] + "; -fx-text-fill: white; " +
                    "-fx-font-weight: bold; -fx-background-radius: 50%; -fx-font-size: 12px;"
            );

            VBox infos = new VBox(2);
            Label nom = new Label(el.getNom() + " " + el.getPrenom());
            nom.getStyleClass().add("dash-rank-nom");
            Label id = new Label(el.getNumEleve());
            id.getStyleClass().add("dash-rank-id");
            infos.getChildren().addAll(nom, id);
            HBox.setHgrow(infos, Priority.ALWAYS);

            Label moyenne = new Label(String.format("%.2f", moy).replace('.', ',') + " / 20");
            moyenne.getStyleClass().add("dash-rank-moyenne");

            row.getChildren().addAll(rang, infos, moyenne);
            bloc.getChildren().add(row);
        }
        return bloc;
    }

    private VBox construireResume() {
        VBox bloc = new VBox(10);
        bloc.setPadding(new Insets(16));
        bloc.getStyleClass().add("card-liste-tinte");

        Label titre = new Label("Dernière action");
        titre.getStyleClass().add("section-title");
        bloc.getChildren().add(titre);

        List<org.example.util.JournalActivite.Entree> entrees =
                org.example.util.JournalActivite.dernieres(5);

        if (entrees.isEmpty()) {
            Label vide = new Label("Aucune action récente pour le moment.");
            vide.getStyleClass().add("dash-muted");
            vide.setPadding(new Insets(6, 4, 6, 4));
            bloc.getChildren().add(vide);
        } else {
            for (org.example.util.JournalActivite.Entree entree : entrees) {
                bloc.getChildren().add(creerLigneAction(entree));
            }
        }
        return bloc;
    }

    private HBox creerLigneAction(org.example.util.JournalActivite.Entree entree) {
        HBox ligne = new HBox(10);
        ligne.setAlignment(Pos.CENTER_LEFT);
        ligne.setPadding(new Insets(8, 10, 8, 10));
        ligne.getStyleClass().add("dash-action-row");

        Region barre = new Region();
        barre.setMinWidth(4);
        barre.setMaxWidth(4);
        barre.setMinHeight(30);
        barre.setStyle("-fx-background-color: " + entree.couleur + "; -fx-background-radius: 3;");

        VBox texte = new VBox(2);
        Label labelTitre = new Label(entree.titre);
        labelTitre.getStyleClass().add("dash-action-titre");
        Label labelDetail = new Label(entree.detail);
        labelDetail.getStyleClass().add("dash-action-detail");
        texte.getChildren().addAll(labelTitre, labelDetail);
        HBox.setHgrow(texte, Priority.ALWAYS);

        Label labelTemps = new Label(entree.texteRelatif());
        labelTemps.getStyleClass().add("dash-action-temps");

        ligne.getChildren().addAll(barre, texte, labelTemps);
        return ligne;
    }

    private ImageView chargerIcone(String chemin, double taille) {
        try {
            var url = getClass().getResource(chemin);
            if (url == null) return null;
            ImageView iv = new ImageView(new Image(url.toExternalForm()));
            iv.setFitWidth(taille);
            iv.setFitHeight(taille);
            iv.setPreserveRatio(true);
            return iv;
        } catch (Exception e) {
            return null;
        }
    }
}
