package org.example.util;

import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.DialogPane;

/**
 * Boîtes de dialogue réutilisables (confirmation de suppression, etc.).
 */
public final class Dialogs {

    private Dialogs() {
    }

    /**
     * Affiche une confirmation de suppression.
     * @param messageDetail texte décrivant l'élément (ex: "l'école Saint Joseph")
     * @return true si l'utilisateur clique sur « Oui, supprimer »
     */
    public static boolean confirmerSuppression(String messageDetail) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Confirmer la suppression");
        alert.setHeaderText(null);
        alert.setGraphic(null);

        Label titre = new Label("Confirmer la suppression");
        titre.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #0f172a;");

        Label corps = new Label(
                (messageDetail == null || messageDetail.isBlank())
                        ? "Voulez-vous vraiment supprimer cet élément ?\nCette action est irréversible."
                        : "Voulez-vous vraiment supprimer " + messageDetail + " ?\nCette action est irréversible."
        );
        corps.setWrapText(true);
        corps.setStyle("-fx-font-size: 13px; -fx-text-fill: #475569;");

        VBox contenu = new VBox(10, titre, corps);
        contenu.setAlignment(Pos.CENTER_LEFT);
        contenu.setPadding(new Insets(6, 4, 4, 4));
        alert.getDialogPane().setContent(contenu);

        ButtonType oui = new ButtonType("Oui, supprimer", ButtonBar.ButtonData.OK_DONE);
        ButtonType annuler = new ButtonType("Annuler", ButtonBar.ButtonData.CANCEL_CLOSE);
        alert.getButtonTypes().setAll(annuler, oui);

        DialogPane pane = alert.getDialogPane();
        pane.getStylesheets().add(
                Dialogs.class.getResource("/styles.css") != null
                        ? Dialogs.class.getResource("/styles.css").toExternalForm()
                        : ""
        );

        // Style des boutons après affichage du dialog pane
        alert.setOnShown(e -> {
            Button btnOui = (Button) pane.lookupButton(oui);
            Button btnAnnuler = (Button) pane.lookupButton(annuler);
            if (btnOui != null) {
                btnOui.setStyle(
                        "-fx-background-color: #dc2626; -fx-text-fill: white; " +
                        "-fx-font-weight: 600; -fx-background-radius: 6; -fx-cursor: hand; " +
                        "-fx-padding: 8 16 8 16;"
                );
            }
            if (btnAnnuler != null) {
                btnAnnuler.setStyle(
                        "-fx-background-color: transparent; -fx-text-fill: #334155; " +
                        "-fx-border-color: #cbd5e1; -fx-border-width: 1; -fx-border-radius: 6; " +
                        "-fx-background-radius: 6; -fx-cursor: hand; -fx-padding: 8 16 8 16;"
                );
            }
        });

        return alert.showAndWait().orElse(annuler) == oui;
    }
}
