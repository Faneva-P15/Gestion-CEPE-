# Gestion CEPE 2022-2023

Application de bureau développée en **Java (JavaFX)** avec une base de données **PostgreSQL**, permettant la gestion complète d'une session d'examen CEPE : écoles, élèves, matières, notes, délibération et génération de relevés de notes en PDF.

## Sommaire

- [Fonctionnalités](#fonctionnalités)
- [Prérequis](#prérequis)
- [Installation](#installation)
  - [1. Installer PostgreSQL](#1-installer-postgresql)
  - [2. Créer la base de données](#2-créer-la-base-de-données)
  - [3. Ouvrir le projet](#3-ouvrir-le-projet)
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

- **macOS** (guide adapté à Mac, adaptable pour Windows/Linux)
- **Java JDK 21** ou version compatible
- **IntelliJ IDEA** (Community ou Ultimate)
- **PostgreSQL** (version 14 ou supérieure)
- **Maven** (intégré à IntelliJ, pas d'installation séparée nécessaire)

## Installation

### 1. Installer PostgreSQL

Deux options sur Mac :

**Option recommandée : Postgres.app**
1. Télécharger depuis [https://postgresapp.com](https://postgresapp.com)
2. Glisser l'application dans le dossier `Applications`
3. Lancer Postgres.app, cliquer sur **Initialize** si aucun serveur n'existe
4. Ajouter `psql` au PATH :
   ```bash
   sudo mkdir -p /etc/paths.d
   echo /Applications/Postgres.app/Contents/Versions/latest/bin | sudo tee /etc/paths.d/postgresapp
   ```
5. Fermer et rouvrir le Terminal, puis vérifier :
   ```bash
   psql --version
   ```

**Option alternative : installeur officiel**
Télécharger depuis [https://www.postgresql.org/download/macosx/](https://www.postgresql.org/download/macosx/)

### 2. Créer la base de données

Ouvrir un terminal et se connecter à PostgreSQL :

```bash
psql -d postgres
```

Créer la base de données du projet :

```sql
CREATE DATABASE cepe_db;
\c cepe_db
```

Créer les 4 tables :

```sql
CREATE TABLE ECOLE (
    numEcole VARCHAR(20) PRIMARY KEY,
    Design VARCHAR(100) NOT NULL,
    Adresse VARCHAR(150)
);

CREATE TABLE ELEVE (
    numEleve VARCHAR(20) PRIMARY KEY,
    numEcole VARCHAR(20) NOT NULL,
    Nom VARCHAR(50) NOT NULL,
    prenom VARCHAR(50) NOT NULL,
    FOREIGN KEY (numEcole) REFERENCES ECOLE(numEcole)
);

CREATE TABLE MATIERE (
    numMat VARCHAR(20) PRIMARY KEY,
    designMat VARCHAR(50) NOT NULL,
    coef INT NOT NULL
);

CREATE TABLE NOTE (
    anneeScolaire VARCHAR(9) NOT NULL,
    numEleve VARCHAR(20) NOT NULL,
    numMat VARCHAR(20) NOT NULL,
    note NUMERIC(4,2) NOT NULL,
    PRIMARY KEY (anneeScolaire, numEleve, numMat),
    FOREIGN KEY (numEleve) REFERENCES ELEVE(numEleve),
    FOREIGN KEY (numMat) REFERENCES MATIERE(numMat)
);
```

(Optionnel) Insérer des données de test — voir le fichier `data_test.sql` fourni avec le projet, ou en demander le contenu.

### 3. Ouvrir le projet

1. Ouvrir **IntelliJ IDEA**
2. **File → Open**, sélectionner le dossier `GestionCEPE`
3. Attendre le chargement automatique du projet Maven (bouton **"Load Maven Project"** si demandé)
4. Ouvrir le fichier `src/main/java/org/example/util/ConnexionBD.java` et vérifier/adapter les identifiants de connexion :

```java
private static final String URL = "jdbc:postgresql://localhost:5432/cepe_db";
private static final String USER = "votre_nom_utilisateur"; // whoami dans le terminal
private static final String PASSWORD = ""; // vide si pas de mot de passe défini
```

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

1. Au lancement, l'application s'ouvre sur l'écran **Écoles**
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
| PostgreSQL | Base de données relationnelle |
| JDBC (postgresql driver) | Connexion Java ↔ PostgreSQL |
| iText 7 | Génération des relevés de notes en PDF |
| Maven | Gestion du projet et des dépendances |

---

*Projet réalisé dans le cadre du module Gestion d'une session CEPE.*
