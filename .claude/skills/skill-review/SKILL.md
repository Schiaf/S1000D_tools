---
name: skill-review
description: Relit les modifications non commitées du dépôt git (git diff et git diff --staged) et écrit la revue en français dans docs/reviews/review.md. À utiliser uniquement sur demande explicite de revue du diff courant.
disable-model-invocation: true
---

# Objectif
Produire `docs/reviews/review.md` : une revue des seules modifications non commitées, avec constats classés par gravité, sans toucher au code relu.

# Quand s'arrêter / Interdits
- Ne jamais modifier, ajouter, supprimer ou formater un fichier du projet.
- Ne jamais lancer `git commit`, `git add`, `git push`, `git stash`, `git checkout`, `git reset`.
- Ne jamais lire le dossier `Historique`.
- Ne pas lire les fichiers hors du diff, sauf pour vérifier une règle de `CLAUDE.md`.
- Ne pas relire les fichiers non suivis (untracked) ni l'historique git ou les branches.
- Pas de revue de style, de refactoring ni d'optimisation hors bug.
- S'arrêter après l'écriture de `docs/reviews/review.md` et l'annonce du résumé. Ne pas corriger les constats.
- Si le répertoire n'est pas un dépôt git : s'arrêter avec le message `Erreur : le répertoire courant n'est pas un dépôt git.` sans créer de fichier.

# Procédure
1. Vérifier le dépôt : `git rev-parse --is-inside-work-tree` (PowerShell). Si échec, arrêter (voir Interdits).
2. Lister les fichiers modifiés : `git diff --name-only` et `git diff --staged --name-only`. Fusionner sans doublon.
3. Si la liste est vide : écrire `docs/reviews/review.md` avec la phrase « Rien à relire : aucune modification non commitée. » et s'arrêter.
4. Pour chaque fichier, lire uniquement son diff : `git diff -U5 -- <fichier>` et `git diff --staged -U5 -- <fichier>`. Ouvrir le fichier complet seulement si le diff ne suffit pas à juger un constat.
5. Chercher les bugs de logique dans le diff : conditions inversées, cas nul ou vide non géré, exceptions avalées, ressources non fermées, effets de bord inattendus, régressions d'API.
6. Vérifier les règles de `CLAUDE.md` applicables au code modifié (lire `CLAUDE.md` une fois). Citer la section violée.
7. Vérifier la présence de tests pour le code modifié. Signaler l'absence seulement si le changement introduit un comportement testable.
8. Classer chaque constat : `bloquant` (bug certain ou règle violée qui casse le comportement), `important` (risque probable ou règle non respectée), `mineur` (amélioration de lisibilité liée à un risque réel).
9. Écrire `docs/reviews/review.md` en écrasant le fichier existant. Créer le dossier `docs/reviews/` s'il manque.
10. Annoncer dans le chat : nombre de constats par gravité et chemin du fichier.

# Format de sortie attendu
Fichier `docs/reviews/review.md` :

```markdown
# Revue du diff — <date AAAA-MM-JJ>

Fichiers relus : <n>
Constats : <bloquant> bloquant(s), <important> important(s), <mineur> mineur(s)

## Bloquant
- `src/main/java/.../Foo.java:42` — <description du bug en une phrase>. Risque : <conséquence concrète>.

## Important
- `CLAUDE.md §4` / `src/.../Bar.java:17` — <règle violée>. Effet : <conséquence>.

## Mineur
- `src/.../Baz.java:88` — <amélioration liée à un risque réel>.

## Tests
- `src/.../Qux.java` — <test manquant pour le cas X>.
```

Règles de rédaction :
- Une ligne par constat, référence `fichier:ligne` obligatoire.
- Aucun constat sans référence ; aucun constat sans niveau de gravité.
- Si une section est vide, écrire « Aucun. ».
