-- Script pour vider toutes les matières et les notes associées
-- À exécuter dans PostgreSQL (psql ou pgAdmin) sur ta base CEPE
-- ATTENTION : cette opération est irréversible.

BEGIN;

-- 1. Supprimer d'abord les notes (dépendance sur matiere)
DELETE FROM note;

-- 2. Supprimer toutes les matières
DELETE FROM matiere;

COMMIT;

-- Vérification
SELECT COUNT(*) AS nb_notes FROM note;
SELECT COUNT(*) AS nb_matieres FROM matiere;
