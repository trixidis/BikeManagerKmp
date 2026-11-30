# Publication sur le Play Store

Le workflow `.github/workflows/play-store.yml` construit un **AAB release signé** et l'envoie sur la
**Play Console en brouillon** (`draft`). Rien n'est envoyé aux utilisateurs tant que tu n'as pas validé.

## Utilisation

```bash
git checkout -b release/1.6.0
git push -u origin release/1.6.0
```

1. Le push sur `release/X.Y.Z` lance le workflow : `versionName = X.Y.Z`, `versionCode = 10 + n° du run`.
2. Play Console → *Tester et publier* → *Production* → la release `1.6.0 (NN)` apparaît en brouillon.
3. Vérifier, compléter les notes de version si besoin, puis **Envoyer pour examen**.

Pour une autre piste, mets-la dans le nom : `release/internal/1.6.0`, `release/alpha/1.6.0`,
`release/beta/1.6.0` (`release/production/1.6.0` revient à `release/1.6.0`).

La même branche publie aussi l'app iOS sur App Store Connect (voir `CI_APP_STORE.md`).

Un nouveau push sur la même branche (correctif) envoie un nouveau build qui **remplace le brouillon**.

Manuel : *Actions → Play Store → Run workflow* permet de choisir la piste (`production`, `beta`, `alpha`,
`internal`) et de forcer un `versionName`.

### Notes de version (optionnel)

Si le dossier `distribution/whatsnew/` existe, son contenu est envoyé comme notes de version.
Un fichier par langue, nommé `whatsnew-<langue>` (ex : `whatsnew-fr-FR`, `whatsnew-en-US`), 500 caractères max.
La langue doit exister dans la fiche Play Store. Sinon, tu les écris directement dans la Play Console avant de valider.

## Mise en place (une seule fois)

1. **Activer l'API** : Google Cloud console (n'importe quel projet, par ex. celui de Firebase) →
   *API et services* → activer **Google Play Android Developer API**.
2. **Compte de service** : *IAM et administration → Comptes de service* → *Créer* (aucun rôle GCP nécessaire)
   → onglet *Clés* → *Ajouter une clé* → JSON.
3. **Donner accès dans la Play Console** : *Utilisateurs et autorisations* → *Inviter des utilisateurs* →
   adresse mail du compte de service → onglet *Autorisations de l'application* → ajouter BikeManager avec
   « Publier des versions en production… », « Publier des applications sur des canaux de test » et
   « Gérer les canaux de test ». L'accès peut mettre quelques minutes (parfois plus) à devenir effectif.
4. **Secret GitHub** `PLAY_SERVICE_ACCOUNT_JSON` : le contenu brut du fichier JSON de la clé.

Les autres secrets (`GOOGLE_SERVICES_JSON_RELEASE`, `ANDROID_KEYSTORE_*`, `ANDROID_KEY_*`) sont ceux déjà
utilisés par le build APK (voir `CI_APK.md`). Le keystore doit être la **clé d'upload** déclarée dans la
Play Console, sinon l'upload est refusé.

## versionCode

Le Play Store exige un `versionCode` toujours croissant. Le workflow utilise `10 + github.run_number`
(le dernier publié à la main était 9). Si tu publies un jour à la main avec un code plus élevé, crée la
variable de dépôt `PLAY_VERSION_CODE_OFFSET` (*Settings → Secrets and variables → Actions → Variables*)
avec une valeur suffisante.
