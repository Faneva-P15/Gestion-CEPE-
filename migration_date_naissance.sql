-- Ajoute la date de naissance aux élèves
ALTER TABLE eleve ADD COLUMN IF NOT EXISTS dateNaissance DATE;
