# Authentification

## Cycle de vie du compte
1. `register` crée un compte désactivé et envoie un code à six chiffres (15 minutes, 5 essais).
2. `activate-account` l'active. `resend-activation` envoie un nouveau code, au plus une fois par minute.

## Sessions
- `login` renvoie un jeton d'accès (JWT, 1 heure) et un jeton de rafraîchissement (7 jours).
- `refresh-token` échange ce dernier une seule fois contre une nouvelle paire ; seul son hash est stocké.
- `logout` met le jeton d'accès en liste noire et révoque les jetons de rafraîchissement.
- Changer le mot de passe incrémente `users.token_version`, ce qui révoque tous les jetons d'accès.

## Mot de passe oublié
- Par lien : `forgot-password`, puis `reset-password` avec le jeton (1 heure, usage unique).
- Par code : `password-reset/mobile`, `verify-otp`, `confirm-otp` (5 minutes, 5 essais).

Les endpoints publics ne disent jamais si une adresse est inscrite lors d'un reset ou d'un renvoi,
et leur débit est limité. Voir `http-requests.http` pour des appels prêts à lancer.
