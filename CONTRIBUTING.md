# Contribuer

Règles de l'équipe, résumées. Le détail est dans
[le document de conception](https://github.com/rmouahid/assurflow-j2ee/blob/develop/docs/conception/2026-10-23-design.md), section 12.

## Prendre une tâche

1. Ouvrir le tableau du projet, colonne **Prêt**.
2. Prendre la tâche **la plus haute** qu'on se sent capable de faire.
3. S'**assigner** l'issue et la passer **En cours**.

- 2 tâches maximum par personne (1 en cours + 1 en revue).
- 4 jours sans commit ni message → la tâche redevient libre.
- Étiquette `optional` = pas nécessaire pour avoir 20/20 (ex. Docker, CI).
  Pas de tâche `optional` tant qu'il reste une tâche `essentiel` en **Prêt**,
  sauf si le chef la place lui-même en haut de la colonne.

## Coder

```bash
git switch develop && git pull
git switch -c feature/<n°issue>-<description-courte>   # ex. feature/42-suspendre-contrat
```

- Commits au format Conventional Commits, en français :
  `feat(contrats): ajoute la suspension d'un contrat`.
  Types : `feat`, `fix`, `docs`, `test`, `refactor`, `build`, `ci`, `chore`.
- Personne ne pousse sur `main` ni sur `develop`.

## Proposer

```bash
git fetch origin && git rebase origin/develop
git push -u origin feature/<n°issue>-<description-courte>
```

Ouvrir une pull request vers `develop`, remplir le modèle, mettre
`Closes #<n°issue>`. Passer la tâche **En revue**.

## Relire

- Chaque PR est relue par **une autre personne** que l'auteur, sous 48 h.
- Le relecteur vérifie chaque critère d'acceptation de l'issue ; s'il en
  manque un, il demande des changements.
- Fusion une fois approuvée et la CI verte (squash merge).
