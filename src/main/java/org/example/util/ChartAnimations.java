package org.example.util;

import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.util.Duration;

/**
 * Animations d'histogramme (tableau de bord + délibération) :
 * - première apparition : montée lente en vague
 * - mise à jour : chaque barre monte ou descend lentement vers sa nouvelle valeur
 *   (y compris vers 0 — pas de disparition brutale)
 */
public final class ChartAnimations {

    /** Décalage entre barres à la première apparition. */
    private static final long STAGGER_MS = 100L;

    /** Montée initiale (depuis 0) — volontairement lente. */
    private static final double DUREE_MONTEE_MS = 1400;

    /** Transition montée / descente entre deux jeux de valeurs. */
    private static final double DUREE_TRANSITION_MS = 1300;

    private ChartAnimations() {
    }

    /**
     * Première apparition : barres depuis 0, montée lente en vague.
     */
    public static void animerFonduMontee(BarChart<?, ?> chart) {
        if (chart == null) return;
        chart.setAnimated(false);

        Platform.runLater(() -> Platform.runLater(() -> {
            int index = 0;
            for (XYChart.Series<?, ?> serie : chart.getData()) {
                for (XYChart.Data<?, ?> d : serie.getData()) {
                    Node n = d.getNode();
                    if (n != null) {
                        animerMonteeLente(n, index++);
                    } else {
                        final int idx = index++;
                        d.nodeProperty().addListener((obs, oldNode, newNode) -> {
                            if (newNode != null) animerMonteeLente(newNode, idx);
                        });
                    }
                }
            }
            if (index == 0) {
                int i = 0;
                for (Node barre : chart.lookupAll(".chart-bar")) {
                    animerMonteeLente(barre, i++);
                }
            }

            long totalMs = (long) (DUREE_MONTEE_MS + STAGGER_MS * 6 + 300);
            javafx.animation.PauseTransition pause =
                    new javafx.animation.PauseTransition(Duration.millis(totalMs));
            pause.setOnFinished(e -> forcerVisibilite(chart));
            pause.play();
        }));
    }

    /**
     * Met à jour les valeurs en animant montée / descente lente de chaque barre
     * vers sa nouvelle hauteur — y compris vers 0 (aucune disparition brutale).
     */
    public static void mettreAJourAvecTransition(
            BarChart<String, Number> chart,
            String[] labels,
            int[] nouvellesValeurs
    ) {
        if (chart == null || labels == null || nouvellesValeurs == null) return;
        chart.setAnimated(false);

        boolean memeStructure = chart.getData() != null
                && !chart.getData().isEmpty()
                && chart.getData().get(0).getData().size() == labels.length;

        if (memeStructure) {
            XYChart.Series<String, Number> serie = chart.getData().get(0);
            Timeline timeline = new Timeline();
            Interpolator ease = Interpolator.SPLINE(0.3, 0.0, 0.2, 1.0);

            for (int i = 0; i < labels.length; i++) {
                XYChart.Data<String, Number> point = serie.getData().get(i);
                // S'assurer que le label reste correct
                if (!labels[i].equals(point.getXValue())) {
                    point.setXValue(labels[i]);
                }
                double from = point.getYValue() == null ? 0 : point.getYValue().doubleValue();
                double to = nouvellesValeurs[i];

                DoubleProperty anim = new SimpleDoubleProperty(from);
                anim.addListener((obs, oldV, newV) -> point.setYValue(newV.doubleValue()));

                timeline.getKeyFrames().add(
                        new KeyFrame(Duration.millis(DUREE_TRANSITION_MS),
                                new KeyValue(anim, to, ease))
                );
            }
            timeline.play();
        } else {
            // Première fois : créer les catégories (même si toutes à 0)
            XYChart.Series<String, Number> serie = new XYChart.Series<>();
            for (int i = 0; i < labels.length; i++) {
                serie.getData().add(new XYChart.Data<>(labels[i], nouvellesValeurs[i]));
            }
            chart.setData(FXCollections.observableArrayList(serie));
            animerFonduMontee(chart);
        }
    }

    /**
     * Fait descendre toutes les barres existantes doucement vers 0
     * (utile si on veut vider le graphique sans le détruire).
     */
    public static void descendreVersZero(BarChart<String, Number> chart) {
        if (chart == null || chart.getData() == null || chart.getData().isEmpty()) return;

        int n = chart.getData().get(0).getData().size();
        if (n == 0) return;

        String[] labels = new String[n];
        int[] zeros = new int[n];
        for (int i = 0; i < n; i++) {
            Object x = chart.getData().get(0).getData().get(i).getXValue();
            labels[i] = x != null ? x.toString() : String.valueOf(i);
            zeros[i] = 0;
        }
        mettreAJourAvecTransition(chart, labels, zeros);
    }

    private static void forcerVisibilite(BarChart<?, ?> chart) {
        for (XYChart.Series<?, ?> serie : chart.getData()) {
            for (XYChart.Data<?, ?> d : serie.getData()) {
                Node n = d.getNode();
                if (n != null) {
                    n.setOpacity(1);
                    n.setScaleY(1);
                }
            }
        }
        for (Node barre : chart.lookupAll(".chart-bar")) {
            barre.setOpacity(1);
            barre.setScaleY(1);
        }
    }

    private static void animerMonteeLente(Node barre, int index) {
        if (barre == null) return;

        barre.setOpacity(0);
        barre.setScaleY(0.02);

        Interpolator easeOut = Interpolator.SPLINE(0.25, 0.8, 0.25, 1.0);

        Timeline timeline = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(barre.opacityProperty(), 0),
                        new KeyValue(barre.scaleYProperty(), 0.02)
                ),
                new KeyFrame(Duration.millis(DUREE_MONTEE_MS),
                        new KeyValue(barre.opacityProperty(), 1, easeOut),
                        new KeyValue(barre.scaleYProperty(), 1.0, easeOut)
                )
        );
        timeline.setDelay(Duration.millis(STAGGER_MS * index));
        timeline.setOnFinished(e -> {
            barre.setOpacity(1);
            barre.setScaleY(1);
        });
        timeline.play();
    }
}
