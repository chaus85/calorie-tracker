# Calorie Tracker

Petit tracker calorique quotidien en français, responsive et sans dépendance de build.

## Fonctionnalités
- Objectif kcal personnalisable et jauge de progression.
- Journal quotidien sauvegardé dans le navigateur (localStorage).
- Aliments courants avec mesures pratiques : cuillère à soupe/café, tranche, pot, verre, bol, poignée, portion, unité et grammes.
- Recherche de produits via l'API publique Open Food Facts.
- Journée automatiquement renouvelée selon la date locale.

## Lancer en local
Ouvrir `index.html` dans un navigateur. La recherche Open Food Facts nécessite une connexion Internet.

## Publier avec GitHub Pages
Le workflow `.github/workflows/pages.yml` publie automatiquement le site à chaque push sur `main`. Dans GitHub : Settings → Pages → Build and deployment → Source : GitHub Actions.

## Notes nutritionnelles
Les valeurs des aliments génériques sont des estimations moyennes. Les portions en cuillères et unités sont converties en poids approximatifs ; ajuster le poids réel si nécessaire. Les produits de marque utilisent les valeurs déclarées sur Open Food Facts.
