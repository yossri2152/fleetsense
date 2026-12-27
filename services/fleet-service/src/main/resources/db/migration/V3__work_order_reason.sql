-- Motif de l'ordre de travail (texte propose par l'assistant ou saisi par l'utilisateur).
-- Sans effet si la table n'existe pas encore (base vide) ou si la colonne existe deja.
DO $$
BEGIN
  IF to_regclass('public.work_order') IS NOT NULL THEN
    ALTER TABLE work_order ADD COLUMN IF NOT EXISTS reason TEXT;
  END IF;
END $$;