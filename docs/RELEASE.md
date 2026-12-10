# Publier une version

La publication se fait **entièrement depuis l'interface GitHub** (ou l'appli mobile GitHub, ou Slack),
sans lancer de workflow à la main ni créer de branche.

```
commits feat:/fix: sur main ──► PR « chore(main): release 1.6.0 » tenue à jour automatiquement
                                   │
                          tu merges la PR  ──►  tag v1.6.0 + GitHub Release (changelog)
                                                 │
                                                 ├─► Firebase App Distribution (testeurs)
                                                 ├─► Play Store, piste interne
                                                 │
                              bouton « Approve and deploy »  ──►  Play Store, production
```

## Au quotidien

1. **Écris tes commits (ou titres de PR en squash) au format Conventional Commits** :
   | Préfixe | Effet sur la version | Dans le changelog |
   |---|---|---|
   | `feat: …` | mineure : 1.5.0 → 1.6.0 | *Nouveautés* |
   | `fix: …` | patch : 1.5.0 → 1.5.1 | *Corrections* |
   | `perf: …` | patch | *Performances* |
   | `feat!: …` ou `BREAKING CHANGE:` dans le corps | majeure : 1.5.0 → 2.0.0 | |
   | `chore:`, `ci:`, `docs:`, `test:`, `refactor:`, `build:` | aucune | masqué |

   Les commits sans préfixe sont ignorés par le changelog.
2. Après chaque merge sur `main`, le workflow **Release** crée ou met à jour la PR
   **`chore(main): release X.Y.Z`**. Elle contient le changement de `version.txt` et de `CHANGELOG.md` :
   c'est l'aperçu de la prochaine version.
3. **Pour publier : merge cette PR.** Le workflow :
   - crée le tag `vX.Y.Z` et la page *Releases* avec le changelog ;
   - construit l'APK et l'AAB signés de cette version ;
   - envoie l'APK aux testeurs Firebase (notes de version = changelog) ;
   - envoie l'AAB sur la **piste interne** du Play Store (si configuré).
4. **Pour passer en production** : sur le run du workflow, bouton **Review deployments** →
   cocher `production` → **Approve and deploy**. La version interne est alors promue en production.
   Tu peux aussi approuver depuis l'appli mobile GitHub ou Slack (voir plus bas).
   Si tu ne veux pas la publier, **Reject** : elle reste sur la piste interne.

Pour forcer un numéro précis (ex. passer en 2.0.0), ajoute dans le corps d'un commit :
`Release-As: 2.0.0`.

## Numéros de version

- `version.txt` est la seule source de vérité ; **ne le modifie pas à la main**, release-please s'en charge.
- `versionCode = MAJEUR × 10000 + MINEUR × 100 + PATCH` (1.5.0 → 10500, 1.6.0 → 10600),
  donc toujours croissant. Mineur et patch doivent rester < 100.

## Mise en place (une seule fois)

### 1. Autoriser release-please à ouvrir des PR
*Settings → Actions → General → Workflow permissions* : cocher
**Allow GitHub Actions to create and approve pull requests**.

> Les PR ouvertes par le bot n'exécutent pas les autres workflows (tests, APK de test) :
> c'est une limitation de GitHub, sans conséquence ici puisque la PR ne touche que la version et le changelog.

### 2. Environnement `production` avec validation
*Settings → Environments → New environment* → nom **`production`** →
cocher **Required reviewers** et t'ajouter. Optionnel : *Deployment branches and tags* →
*Selected branches and tags* → ajouter la règle de tag `v*`.

### 3. Play Store (facultatif)
Sans ce secret, les versions vont seulement sur Firebase, et l'étape production est ignorée.

1. Google Cloud console (projet lié à la Play Console) → *Comptes de service* → créer un compte → clé JSON.
2. Play Console → *Utilisateurs et autorisations* → *Inviter un utilisateur* : l'adresse du compte de service,
   avec les droits **Publier en production / Gérer les pistes de test** sur l'app.
3. Secret GitHub **`PLAY_SERVICE_ACCOUNT_JSON`** = contenu brut du fichier JSON.

Points d'attention :
- La toute première version d'une app doit avoir été envoyée à la main dans la Play Console (c'est déjà ton cas).
- Le `versionCode` de la 1re version publiée ainsi (10500 ou plus) doit être supérieur à celui déjà sur le Play Store.
- L'AAB est signé avec la clé du secret `ANDROID_KEYSTORE_BASE64` : ce doit être la **clé d'importation**
  déclarée dans la Play Console.
- Les notes « Nouveautés » du Play Store ne sont pas envoyées : ajoute-les dans la Play Console si besoin.

### 4. Slack
Avec l'application GitHub pour Slack, dans le canal :
```
/github subscribe trixidis/bikemanagerkmp releases deployments workflows
```
- `releases` : message à chaque nouvelle version, avec son changelog ;
- `deployments` : demande de validation de la production, avec les boutons **Approve / Reject** ;
- `workflows` : statut des builds.
