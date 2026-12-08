---
name: skill-git
description: Prépare les commits git (analyse du diff, regroupement, découpage, messages Conventional Commits en anglais simplifié) et attend la validation de l'utilisateur avant tout `git commit`. À utiliser quand l'utilisateur demande de préparer, organiser, découper ou rédiger ses commits, ses messages de commit, ou de « gérer le commit ». Ne pousse jamais sans autorisation explicite.
---

# Objectif
Analyser les changements git en cours, proposer un ou plusieurs commits cohérents avec des messages Conventional Commits en anglais simplifié, puis committer uniquement après validation explicite de l'utilisateur.

# Quand s'arrêter / Interdits
- Arrêter si `git rev-parse --is-inside-work-tree` échoue : signaler qu'il n'y a pas de dépôt et demander le chemin.
- Ne jamais exécuter `git commit` avant validation explicite du plan (« je valide », « ok », « commit »).
- Ne jamais exécuter `git push` sans autorisation explicite pour cette opération précise. Une validation de commit ne vaut pas autorisation de push.
- Ne jamais exécuter `git add -A` ou `git add .` sans avoir listé les fichiers et obtenu validation.
- Ne jamais modifier le code source : ce skill ne fait que stager, committer et proposer des messages.
- Ne jamais committer de fichiers sensibles (`.env`, `credentials*`, `*.pem`, `.claude/settings.local.json`) : les signaler et demander confirmation.
- Ne jamais réécrire l'historique (`--amend`, `rebase`, `reset --hard`, `push --force`) sauf demande explicite.
- Ne pas ajouter de contenu de message qui ne repose pas sur le diff réel.
- Stop après : messages committés (ou push autorisé et effectué) et résumé remis à l'utilisateur.

# Procédure
1. Lancer en parallèle : `git status --short`, `git diff --stat`, `git diff --cached --stat`, `git log --oneline -10`.
2. Lister les fichiers modifiés, non suivis et stagés. Signaler les fichiers sensibles ou générés (`target/`, `node_modules/`, `dist/`).
3. Lire le diff pertinent (`git diff`, `git diff --cached`) pour chaque groupe de fichiers. Ne lire que ce qui est nécessaire.
4. Regrouper les changements par intention (une fonctionnalité, un correctif, une refactorisation, de la doc, des tests). Un groupe = un commit.
5. Pour chaque groupe, rédiger le message :
   - Ligne de titre : `type(scope): summary`, impératif, minuscule, 72 caractères maximum, sans point final.
   - Types autorisés : `feat`, `fix`, `refactor`, `test`, `docs`, `chore`, `build`, `perf`, `style`.
   - Scope : optionnel, en minuscule, nom du module ou du microservice concerné.
   - Corps optionnel : 1 à 3 lignes en anglais simplifié expliquant le pourquoi, si non évident.
6. Présenter le plan à l'utilisateur (format ci-dessous) et attendre sa validation. Proposer les modifications demandées avant de continuer.
7. Après validation, pour chaque groupe : `git add <fichiers listés>` (chemins explicites), puis `git commit` avec le message via heredoc, en terminant le message par la ligne de co-auteur.
8. Vérifier avec `git log --oneline -n <nombre de commits créés>` et `git status --short`.
9. Pour pousser : demander une autorisation explicite. Ne pousser qu'après un « oui, push » clair.

# Format de sortie attendu
Plan avant commit :

```
Commit 1/2 — feat(auth): add token refresh
Files:
  - src/auth/TokenService.java
  - src/auth/TokenServiceTest.java
Body:
  Refresh expired tokens before API calls to avoid 401 errors.

Commit 2/2 — docs: update setup instructions
Files:
  - README.md

Sensitive files detected: none
Validate this plan? (yes / modify / cancel)
```

Message final committé (fin de message obligatoire) :

```
feat(auth): add token refresh

Refresh expired tokens before API calls to avoid 401 errors.

Co-Authored-By: Claude Haiku 5.5 <noreply@anthropic.com>
```
