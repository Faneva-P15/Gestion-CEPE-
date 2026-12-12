package org.example.view;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;

public class AideView extends VBox {

    public AideView() {
        setSpacing(18);
        setPadding(new Insets(4));

        HBox ligneTitre = new HBox(10);
        ligneTitre.setAlignment(Pos.CENTER_LEFT);

        ImageView iconeAide = new ImageView(new Image(getClass().getResourceAsStream("/icons/help.png")));
        iconeAide.setFitWidth(26);
        iconeAide.setFitHeight(26);
        iconeAide.setPreserveRatio(true);

        Label titre = new Label("Aide");
        titre.getStyleClass().add("screen-title");

        ligneTitre.getChildren().addAll(iconeAide, titre);

        Label sousTitre = new Label("Guide d'utilisation de l'application");
        sousTitre.getStyleClass().add("screen-subtitle");

        VBox carteTableauDeBord = creerCarteTexteSeul(
                "Tableau de bord",
                "Vue d'ensemble de la session (année scolaire affichée sous le titre). " +
                        "En haut : quatre cartes statistiques (écoles, élèves, matières, notes saisies avec " +
                        "le pourcentage de complétion). Au centre : un histogramme de répartition des moyennes " +
                        "de tous les élèves, et un panneau « Résultats délibération » (réussis, échoués, admis " +
                        "en 6e) avec le seuil de réussite. En bas : le Top 5 par mérite et un bloc d'informations. " +
                        "Cet écran est en lecture seule : rien n'est à saisir ici."
        );

        VBox carteEcolesElevesMatieres = creerCarteAvecBoutons(
                "Écoles / Élèves / Matières",
                "Ces trois écrans fonctionnent de la même façon : cliquez sur une ligne du tableau pour " +
                        "charger ses informations dans le formulaire, puis utilisez les boutons ci-dessous. " +
                        "Sur l'écran Élèves : une barre de recherche filtre par nom ou prénom, l'école se " +
                        "choisit dans une liste déroulante, et une date de naissance peut être renseignée.",
                new LigneAide("btn-primary", "Ajouter", "Crée un nouvel enregistrement à partir des champs remplis dans le formulaire."),
                new LigneAide("btn-modifier-vert", "Modifier", "Met à jour l'enregistrement sélectionné dans le tableau avec les nouvelles valeurs."),
                new LigneAide("btn-danger", "Supprimer", "Supprime définitivement l'enregistrement actuellement sélectionné."),
                new LigneAide("btn-vider-neutre", "Vider le formulaire", "Efface tous les champs du formulaire et annule la sélection en cours.")
        );

        VBox carteNotes = creerCarteAvecBoutons(
                "Notes",
                "Saisie groupée des notes par élève. 1) Choisissez une école dans la liste déroulante : " +
                        "la liste des élèves de cette école s'affiche à gauche. 2) Cliquez sur un élève : " +
                        "toutes les matières apparaissent à droite, avec les notes déjà saisies pré-remplies " +
                        "le cas échéant. 3) Indiquez l'année scolaire, renseignez les notes (0 à 20), puis " +
                        "enregistrez le tout en un seul clic. Les noms des matières restent toujours visibles.",
                new LigneAide("btn-primary", "Enregistrer", "Enregistre toutes les notes de l'élève sélectionné pour l'année indiquée."),
                new LigneAide("btn-modifier-vert", "Modifier", "Met à jour les notes déjà existantes de l'élève avec les nouvelles valeurs saisies."),
                new LigneAide("btn-danger", "Supprimer les notes", "Supprime toutes les notes de l'élève sélectionné pour l'année en cours."),
                new LigneAide("btn-vider-neutre", "Vider", "Efface les champs de notes sans supprimer les données déjà enregistrées.")
        );

        VBox carteDeliberation = creerCarteAvecBoutons(
                "Délibération",
                "Le classement par mérite s'affiche automatiquement à l'ouverture de l'écran. Le menu " +
                        "déroulant permet de choisir un autre classement (liste de réussite, liste d'échec, " +
                        "admis en 6e) : le tableau et l'histogramme se mettent alors à jour automatiquement, " +
                        "sans autre action nécessaire.",
                new LigneAide("btn-modifier-vert", "Générer en PDF", "Exporte le relevé de notes de l'élève sélectionné au format PDF.")
        );

        VBox carteUtilisateurs = creerCarteAvecBoutons(
                "Utilisateurs",
                "Permet de gérer les comptes ayant accès à l'application. Le champ mot de passe " +
                        "dispose d'une icône en forme d'œil pour afficher ou masquer la saisie.",
                new LigneAide("btn-primary", "Ajouter", "Crée un nouveau compte avec un login, un mot de passe et un nom."),
                new LigneAide("btn-modifier-vert", "Modifier", "Met à jour le compte sélectionné."),
                new LigneAide("btn-danger", "Supprimer", "Supprime le compte sélectionné."),
                new LigneAide("btn-vider-neutre", "Vider le formulaire", "Efface les champs et annule la sélection en cours.")
        );

        VBox carteModeSombre = creerCarteTexteSeul(
                "Mode sombre",
                "L'interrupteur en bas du menu latéral permet de basculer instantanément entre l'affichage " +
                        "clair et l'affichage sombre de l'application, selon votre préférence."
        );

        VBox carteMotDePasse = creerCarteTexteSeul(
                "Mot de passe oublié",
                "Si vous avez oublié votre mot de passe, contactez l'administrateur système : lui seul peut " +
                        "réinitialiser un mot de passe depuis l'écran \"Utilisateurs\", ou via un accès direct " +
                        "à la base de données."
        );

        getChildren().addAll(
                ligneTitre, sousTitre,
                carteTableauDeBord,
                carteEcolesElevesMatieres, carteNotes, carteDeliberation, carteUtilisateurs,
                carteModeSombre, carteMotDePasse
        );
    }

    /**
     * Construit une carte d'aide statique (plus d'accordéon ni de flèche) : un grand titre en
     * haut, un court texte d'introduction, puis une ligne par bouton concerné — un bouton
     * factice (même style que le vrai, mais non cliquable) suivi de son explication.
     */
    private VBox creerCarteAvecBoutons(String titreSection, String introduction, LigneAide... lignes) {
        VBox carte = new VBox(14);
        carte.setPadding(new Insets(18));
        carte.getStyleClass().add("card-aide");

        Label labelTitre = new Label(titreSection);
        labelTitre.getStyleClass().add("aide-titre-section");

        Region separateur = new Region();
        separateur.getStyleClass().add("aide-separateur");
        separateur.setPrefHeight(2);

        VBox enTete = new VBox(8, labelTitre, separateur);

        carte.getChildren().add(enTete);

        if (introduction != null && !introduction.isBlank()) {
            Text texteIntro = new Text(introduction);
            texteIntro.getStyleClass().add("help-text");
            TextFlow flowIntro = new TextFlow(texteIntro);
            carte.getChildren().add(flowIntro);
        }

        for (LigneAide ligne : lignes) {
            carte.getChildren().add(creerLigneBoutonExplication(ligne));
        }

        return carte;
    }

    /**
     * Carte d'aide sans bouton, juste un titre et un texte explicatif (ex: Mode sombre).
     */
    private VBox creerCarteTexteSeul(String titreSection, String texte) {
        VBox carte = new VBox(14);
        carte.setPadding(new Insets(18));
        carte.getStyleClass().add("card-aide");

        Label labelTitre = new Label(titreSection);
        labelTitre.getStyleClass().add("aide-titre-section");

        Region separateur = new Region();
        separateur.getStyleClass().add("aide-separateur");
        separateur.setPrefHeight(2);

        Text texteFlow = new Text(texte);
        texteFlow.getStyleClass().add("help-text");
        TextFlow flow = new TextFlow(texteFlow);

        carte.getChildren().addAll(new VBox(8, labelTitre, separateur), flow);
        return carte;
    }

    /**
     * Une ligne "bouton factice + explication" : le bouton reprend exactement le style du vrai
     * bouton (même classe CSS, donc même couleur), mais ne déclenche aucune action au clic.
     */
    private HBox creerLigneBoutonExplication(LigneAide ligne) {
        Button boutonFactice = new Button(ligne.texteBouton);
        boutonFactice.getStyleClass().add(ligne.classeCss);
        boutonFactice.setMouseTransparent(true); // visuellement identique, mais non cliquable
        boutonFactice.setMinWidth(Region.USE_PREF_SIZE);

        Text texteExplication = new Text(ligne.explication);
        texteExplication.getStyleClass().add("help-text");
        TextFlow flowExplication = new TextFlow(texteExplication);
        HBox.setHgrow(flowExplication, Priority.ALWAYS);

        HBox ligneHBox = new HBox(16, boutonFactice, flowExplication);
        ligneHBox.setAlignment(Pos.CENTER_LEFT);
        return ligneHBox;
    }

    /**
     * Représente une ligne "bouton + explication" dans une carte d'aide.
     */
    private static class LigneAide {
        final String classeCss;
        final String texteBouton;
        final String explication;

        LigneAide(String classeCss, String texteBouton, String explication) {
            this.classeCss = classeCss;
            this.texteBouton = texteBouton;
            this.explication = explication;
        }
    }
}
