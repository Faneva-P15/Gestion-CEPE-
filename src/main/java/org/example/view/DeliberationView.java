package org.example.view;

import javafx.animation.KeyFrame;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.util.Duration;

import org.example.dao.EleveDAO;
import org.example.dao.NoteDAO;
import org.example.dao.EcoleDAO;
import org.example.model.Ecole;
import org.example.model.Eleve;
import org.example.model.Note;
import org.example.service.DeliberationService;
import org.example.util.ChartAnimations;
import org.example.util.RelevePDFGenerator;

import java.io.File;
import java.util.List;
import java.util.Map;

public class DeliberationView extends VBox {

    // Phrases affichées en boucle sous le titre, avec effet "machine à écrire"
    private static final List<String> PHRASES_ANIMATION = List.of(
            "Calculer les moyennes, classer les élèves et éditer les relevés.",
            "Classer les élèves selon leurs moyennes.",
            "Afficher la liste de réussite.",
            "Afficher la liste d'échec.",
            "Éditer le relevé PDF d'un élève."
    );
    private static final double DUREE_SAISIE_MS = 3000;
    private static final double DUREE_PAUSE_SECONDES = 2;

    private final DeliberationService service = new DeliberationService();
    private final EleveDAO eleveDAO = new EleveDAO();
    private final EcoleDAO ecoleDAO = new EcoleDAO();
    private final NoteDAO noteDAO = new NoteDAO();
    private final RelevePDFGenerator pdfGenerator = new RelevePDFGenerator();

    private final TextField champAnnee = new TextField("2022-2023");
    private final ComboBox<String> comboTypeListe = new ComboBox<>();

    private final TableView<LigneResultat> table = new TableView<>();
    private final ObservableList<LigneResultat> data = FXCollections.observableArrayList();

    private final BarChart<String, Number> graphique = construireGraphiqueVide();

    private final Label sousTitre = new Label();
    private int indexPhrase = 0;

    public DeliberationView() {
        setSpacing(18);
        setPadding(new Insets(4));

        Label titre = new Label("Délibération");
        titre.getStyleClass().add("screen-title");

        sousTitre.getStyleClass().add("screen-subtitle");

        HBox controles = construireControles();
        VBox carteControles = new VBox(12, creerEnteteSection("Paramètres de la délibération"), controles);
        carteControles.setPadding(new Insets(16));
        carteControles.getStyleClass().add("card-formulaire-tinte");

        construireTable();
        VBox carteTable = new VBox(14,
                creerEnteteSection("Résultats"), table, construireBoutonPdf(),
                creerEnteteSection("Répartition des moyennes"), graphique
        );
        carteTable.setPadding(new Insets(16));
        carteTable.getStyleClass().add("card-liste-tinte");

        getChildren().addAll(titre, sousTitre, carteControles, carteTable);

        // Le classement par mérite est calculé et affiché immédiatement, sans action requise.
        lancerDeliberation();
        demarrerAnimationSousTitre();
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

    private Label creerEnteteSection(String texte) {
        Label label = new Label(texte);
        label.getStyleClass().add("section-title");
        return label;
    }

    private HBox construireControles() {
        Label labelAnnee = new Label("Année scolaire");
        labelAnnee.getStyleClass().add("form-label");

        comboTypeListe.setItems(FXCollections.observableArrayList(
                "Classement par mérite",
                "Liste de réussite",
                "Liste d'échec",
                "Admis en 6e"
        ));
        comboTypeListe.setValue("Classement par mérite");

        // Plus besoin d'un bouton "Lancer" : le tableau et l'histogramme se mettent à jour
        // automatiquement dès qu'on change le type de classement ou l'année scolaire.
        comboTypeListe.valueProperty().addListener((obs, ancienneValeur, nouvelleValeur) -> lancerDeliberation());
        champAnnee.setOnAction(e -> lancerDeliberation());
        champAnnee.focusedProperty().addListener((obs, ancienFocus, nouveauFocus) -> {
            if (!nouveauFocus) lancerDeliberation();
        });

        HBox ligne = new HBox(12, labelAnnee, champAnnee, comboTypeListe);
        ligne.setAlignment(Pos.CENTER_LEFT);
        return ligne;
    }

    private HBox construireBoutonPdf() {
        Button btnPdf = new Button("Générer en PDF");
        btnPdf.getStyleClass().add("btn-modifier-vert");
        btnPdf.setOnAction(e -> genererPdf());
        return new HBox(btnPdf);
    }

    private void construireTable() {
        table.getStyleClass().add("data-table");
        table.setPlaceholder(new Label("Aucun résultat pour cette catégorie et cette année scolaire."));

        TableColumn<LigneResultat, String> colEleve = new TableColumn<>("Élève");
        colEleve.setCellValueFactory(new PropertyValueFactory<>("nomComplet"));
        colEleve.setPrefWidth(250);

        TableColumn<LigneResultat, String> colMoyenne = new TableColumn<>("Moyenne");
        colMoyenne.setCellValueFactory(new PropertyValueFactory<>("moyenneFormatee"));

        table.getColumns().addAll(colEleve, colMoyenne);
        table.setItems(data);
        // Hauteur agrandie pour accueillir ~7 résultats sans défilement immédiat ;
        // la barre de défilement (même style que l'écran École) n'apparaît qu'au-delà.
        table.setFixedCellSize(32);
        table.setPrefHeight(300);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
    }

    private BarChart<String, Number> construireGraphiqueVide() {
        CategoryAxis axeX = new CategoryAxis();
        NumberAxis axeY = new NumberAxis();
        axeX.setLabel("Moyenne");
        axeY.setLabel("Nombre d'élèves");
        axeY.setForceZeroInRange(true);
        axeY.setMinorTickVisible(false);

        BarChart<String, Number> chart = new BarChart<>(axeX, axeY);
        chart.setLegendVisible(false);
        chart.setPrefHeight(220);
        chart.setCategoryGap(20);
        chart.setBarGap(4);
        chart.setAnimated(false);
        chart.getStyleClass().add("moyennes-chart");
        return chart;
    }

    /**
     * Recalcule la répartition des moyennes (par tranches, comme sur le tableau de bord) à
     * partir des résultats actuellement affichés dans le tableau, et met à jour l'histogramme.
     */
    private void mettreAJourGraphique() {
        int[] tranches = new int[5]; // 0-5, 5-10, 10-12, 12-15, 15-20

        for (LigneResultat ligne : data) {
            double moyenne = ligne.getMoyenne();
            if (moyenne < 5) tranches[0]++;
            else if (moyenne < 10) tranches[1]++;
            else if (moyenne < 12) tranches[2]++;
            else if (moyenne < 15) tranches[3]++;
            else tranches[4]++;
        }

        int max = 0;
        for (int t : tranches) max = Math.max(max, t);
        NumberAxis axeY = (NumberAxis) graphique.getYAxis();
        // Garder une échelle stable pour que la descente vers 0 reste visible
        axeY.setAutoRanging(false);
        axeY.setLowerBound(0);
        double upperActuel = axeY.getUpperBound();
        if (max > 0) {
            axeY.setUpperBound(Math.max(max + 1, 5));
        } else if (upperActuel <= 0 || Double.isNaN(upperActuel)) {
            axeY.setUpperBound(5);
        }
        // sinon : conserver l'upperBound précédent pendant la descente
        axeY.setTickUnit(1);

        String[] labels = {"0 - 5", "5 - 10", "10 - 12", "12 - 15", "15 - 20"};
        // Transition lente : barres qui montent ou descendent selon les nouvelles valeurs
        ChartAnimations.mettreAJourAvecTransition(graphique, labels, tranches);
    }

    private void lancerDeliberation() {
        String annee = champAnnee.getText();
        String type = comboTypeListe.getValue();

        data.clear();

        List<Map.Entry<Eleve, Double>> resultats;

        switch (type) {
            case "Liste de réussite":
                resultats = service.listeReussite(annee);
                break;
            case "Liste d'échec":
                resultats = service.listeEchec(annee);
                break;
            case "Admis en 6e":
                resultats = service.listeAdmisEn6e(annee);
                break;
            default:
                resultats = service.classementParMerite(annee);
                break;
        }

        for (Map.Entry<Eleve, Double> entry : resultats) {
            data.add(new LigneResultat(entry.getKey(), entry.getValue()));
        }

        mettreAJourGraphique();
    }

    private void genererPdf() {
        LigneResultat selection = table.getSelectionModel().getSelectedItem();
        if (selection == null) {
            afficherAlerte("Veuillez sélectionner un élève dans le tableau.");
            return;
        }

        FileChooser fileChooser = new FileChooser();
        fileChooser.setInitialFileName("releve_" + selection.getEleve().getNom() + ".pdf");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Fichier PDF", "*.pdf"));
        File fichier = fileChooser.showSaveDialog(getScene().getWindow());

        if (fichier != null) {
            try {
                Eleve eleve = selection.getEleve();
                List<Note> notes = noteDAO.findByEleveEtAnnee(eleve.getNumEleve(), champAnnee.getText());
                String numEcole = eleveDAO.findById(eleve.getNumEleve()).getNumEcole();
                Ecole ecole = ecoleDAO.findById(numEcole);
                String nomEcole = (ecole != null) ? ecole.getDesign() : "École inconnue";

                pdfGenerator.genererReleve(eleve, notes, champAnnee.getText(), nomEcole, fichier.getAbsolutePath());
                // Pas de fenêtre de confirmation : succès silencieux
                org.example.util.JournalActivite.enregistrer("Relevé PDF généré",
                        eleve.getNom() + " " + eleve.getPrenom() + " — " + fichier.getName(),
                        org.example.util.JournalActivite.COULEUR_GENERATION);
            } catch (Exception e) {
                afficherAlerte("Erreur lors de la génération du PDF : " + e.getMessage());
            }
        }
    }

    private void afficherAlerte(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Information");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    // Classe interne pour afficher élève + moyenne dans le tableau
    public static class LigneResultat {
        private final Eleve eleve;
        private final double moyenne;

        public LigneResultat(Eleve eleve, double moyenne) {
            this.eleve = eleve;
            this.moyenne = moyenne;
        }

        public Eleve getEleve() {
            return eleve;
        }

        public double getMoyenne() {
            return moyenne;
        }

        public String getNomComplet() {
            return eleve.getNumEleve() + " - " + eleve.getNom() + " " + eleve.getPrenom();
        }

        public String getMoyenneFormatee() {
            return String.format("%.2f", moyenne);
        }
    }
}
