# Gestion CEPE 2022-2023

Application de bureau développée en **Java (JavaFX)** avec une base de données **SQLite**, permettant la gestion complète d'une session d'examen CEPE : écoles, élèves, matières, notes, délibération et génération de relevés de notes en PDF.

## Sommaire

- [Fonctionnalités](#fonctionnalités)
- [Prérequis](#prérequis)
- [Installation](#installation)
- [Lancer l'application](#lancer-lapplication)
- [Structure du projet](#structure-du-projet)
- [Utilisation](#utilisation)
- [Technologies utilisées](#technologies-utilisées)

---

## Fonctionnalités

- **Gestion CRUD** complète des Écoles, Élèves, Matières et Notes
- **Recherche** d'élève par nom ou prénom (insensible à la casse)
- **Délibération automatique** : calcul de la moyenne pondérée par élève
  - Seuil de réussite : moyenne ≥ 9,75/20
  - Seuil d'admission en 6e : moyenne > 12/20
- **Classement** par ordre de mérite
- **Génération de relevé de notes en PDF** pour un élève sélectionné

## Prérequis

- **Java JDK 21** ou version compatible
- **IntelliJ IDEA** (ou Maven)

Aucun serveur de base de données à installer : l'application utilise **SQLite**.

## Installation

1. Ouvrir le dossier du projet dans IntelliJ IDEA
2. Attendre le chargement du projet Maven

Au premier lancement, la base `cepe.db` est créée dans le dossier `.gestioncepe` de l'utilisateur.

Compte par défaut : `admin` / `admin` (à changer après la première connexion).

## Lancer l'application

**Via le panneau Maven d'IntelliJ (recommandé) :**
1. Ouvrir le panneau **Maven** (View → Tool Windows → Maven)
2. Déplier **GestionCEPE → Plugins → javafx**
3. Double-cliquer sur **javafx:run**

**Via le terminal (si Maven est installé en ligne de commande) :**
```bash
mvn javafx:run
```

## Structure du projet

```
GestionCEPE/
├── pom.xml
└── src/main/java/org/example/
    ├── MainApp.java              # Point d'entrée JavaFX
    ├── Main.java
    ├── model/                    # Classes représentant les tables (POJO)
    │   ├── Ecole.java
    │   ├── Eleve.java
    │   ├── Matiere.java
    │   └── Note.java
    ├── dao/                      # Accès aux données (CRUD SQL)
    │   ├── EcoleDAO.java
    │   ├── EleveDAO.java
    │   ├── MatiereDAO.java
    │   └── NoteDAO.java
    ├── service/                  # Logique métier
    │   └── DeliberationService.java
    ├── util/                     # Utilitaires
    │   ├── ConnexionBD.java
    │   └── RelevePDFGenerator.java
    └── view/                     # Interface graphique JavaFX
        ├── MainView.java
        ├── EcoleView.java
        ├── EleveView.java
        ├── MatiereView.java
        ├── NoteView.java
        └── DeliberationView.java
```

## Utilisation

1. Au lancement, l'application s'ouvre sur l'écran de **connexion**
2. Utiliser le **menu latéral** pour naviguer entre les sections (Écoles, Élèves, Matières, Notes, Délibération)
3. Dans chaque section CRUD :
   - Cliquer sur une ligne du tableau pour charger ses données dans le formulaire
   - **Ajouter** : remplir le formulaire (vide) et cliquer sur Ajouter
   - **Modifier** : sélectionner une ligne, changer les valeurs, cliquer sur Modifier
   - **Supprimer** : sélectionner une ligne, cliquer sur Supprimer
4. Dans la section **Élèves**, une barre de recherche permet de filtrer par nom ou prénom
5. Dans la section **Délibération** :
   - Choisir l'année scolaire et le type de liste à afficher (classement, réussite, échec, admis en 6e)
   - Cliquer sur **Lancer la délibération**
   - Sélectionner un élève dans les résultats puis cliquer sur **Générer le relevé PDF** pour exporter son relevé de notes

## Technologies utilisées

| Techno | Usage |
|---|---|
| Java 21 | Langage principal |
| JavaFX 21 | Interface graphique |
| SQLite | Base de données intégrée |
| JDBC (sqlite-jdbc) | Connexion Java ↔ SQLite |
| iText 7 | Génération des relevés de notes en PDF |
| Maven | Gestion du projet et des dépendances |

---

*Projet réalisé dans le cadre du module Gestion d'une session CEPE.*
