package org.example.util;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.scene.paint.Color;
import javafx.scene.layout.Region;

/**
 * Carte de confirmation de suppression intégrée à l'écran (pas de fenêtre native,
 * pas de voile sombre). À placer dans un StackPane parent.
 */
public final class ConfirmOverlay extends StackPane {

    private final Label messageLabel = new Label();
    private Runnable onConfirm;
    private Runnable onCancel;

    public ConfirmOverlay() {
        setVisible(false);
        setManaged(false);
        setMouseTransparent(false);
        // Pas de fond sombre : uniquement la carte centrée
        setStyle("-fx-background-color: transparent;");

        VBox card = construireCarte();
        getChildren().add(card);
        StackPane.setAlignment(card, Pos.CENTER);
    }

    private VBox construireCarte() {
        // Icône poubelle dans cercle rouge
        Label iconTrash = new Label("🗑");
        iconTrash.setStyle("-fx-font-size: 22px; -fx-text-fill: white;");
        StackPane iconCircle = new StackPane(iconTrash);
        iconCircle.setPrefSize(52, 52);
        iconCircle.setMinSize(52, 52);
        iconCircle.setMaxSize(52, 52);
        iconCircle.setStyle(
                "-fx-background-color: #dc2626; -fx-background-radius: 50%;"
        );

        Label titre = new Label("Confirmer la suppression");
        titre.setStyle("-fx-font-size: 17px; -fx-font-weight: bold; -fx-text-fill: #0f172a;");

        messageLabel.setWrapText(true);
        messageLabel.setStyle("-fx-font-size: 13px; -fx-text-fill: #475569; -fx-text-alignment: center;");
        messageLabel.setMaxWidth(320);

        Label irreversible = new Label("Cette action est irréversible.");
        irreversible.setStyle("-fx-font-size: 12px; -fx-text-fill: #94a3b8;");

        Button btnAnnuler = new Button("Annuler");
        btnAnnuler.setStyle(
                "-fx-background-color: white; -fx-text-fill: #334155; " +
                "-fx-border-color: #cbd5e1; -fx-border-width: 1; -fx-border-radius: 8; " +
                "-fx-background-radius: 8; -fx-cursor: hand; -fx-padding: 9 20 9 20; " +
                "-fx-font-size: 13px; -fx-font-weight: 600;"
        );
        btnAnnuler.setOnAction(e -> {
            Runnable action = onCancel;
            hide();
            if (action != null) action.run();
        });

        Button btnOui = new Button("Oui, supprimer");
        btnOui.setStyle(
                "-fx-background-color: #dc2626; -fx-text-fill: white; " +
                "-fx-background-radius: 8; -fx-cursor: hand; -fx-padding: 9 20 9 20; " +
                "-fx-font-size: 13px; -fx-font-weight: 600;"
        );
        btnOui.setOnAction(e -> {
            // Important : copier le callback AVANT hide(), car hide() le remet à null
            Runnable action = onConfirm;
            hide();
            if (action != null) action.run();
        });

        HBox boutons = new HBox(12, btnAnnuler, btnOui);
        boutons.setAlignment(Pos.CENTER);
        boutons.setPadding(new Insets(8, 0, 0, 0));

        VBox card = new VBox(12, iconCircle, titre, messageLabel, irreversible, boutons);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(28, 32, 24, 32));
        card.setMaxWidth(400);
        card.setMaxHeight(Region.USE_PREF_SIZE);
        card.setStyle(
                "-fx-background-color: white; -fx-background-radius: 16; " +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.18), 28, 0, 0, 10); " +
                "-fx-border-color: #e2e8f0; -fx-border-width: 1; -fx-border-radius: 16;"
        );
        return card;
    }

    /**
     * Affiche la carte avec le message donné.
     * @param detail ex: l'école "Saint Joseph"
     * @param onConfirm action exécutée si l'utilisateur confirme
     */
    public void show(String detail, Runnable onConfirm) {
        show(detail, onConfirm, null);
    }

    public void show(String detail, Runnable onConfirm, Runnable onCancel) {
        this.onConfirm = onConfirm;
        this.onCancel = onCancel;
        if (detail == null || detail.isBlank()) {
            messageLabel.setText("Voulez-vous vraiment supprimer cet élément ?");
        } else {
            messageLabel.setText("Voulez-vous vraiment supprimer " + detail + " ?");
        }
        setVisible(true);
        setManaged(true);
        toFront();
    }

    public void hide() {
        setVisible(false);
        setManaged(false);
        onConfirm = null;
        onCancel = null;
    }

    public boolean isShowing() {
        return isVisible();
    }
}
