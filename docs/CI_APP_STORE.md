# Publication sur l'App Store

Le workflow `.github/workflows/app-store.yml` archive l'app iOS (framework KMP compris), la signe et
l'envoie sur **App Store Connect**. Rien n'est soumis à Apple tant que tu n'as pas validé.

Il se déclenche sur **les mêmes branches que le Play Store** : un push sur `release/1.6.0` publie donc
les deux plateformes en même temps. La piste (`release/internal/1.6.0`…) ne concerne que le Play Store :
côté iOS, le build va toujours dans TestFlight / App Store Connect.

## Utilisation

1. `git push -u origin release/1.6.0` → version `1.6.0`, numéro de build `10 + n° du run`.
2. Attendre le traitement par Apple (~15 min, mail « build is ready »). Le build est alors dans **TestFlight**.
3. App Store Connect → *Distribution* → créer la version `1.6.0` (bouton +) si elle n'existe pas →
   section *Build* → choisir le build → **Soumettre pour vérification**.

Manuel : *Actions → App Store → Run workflow* (version forçable).

## Mise en place (une seule fois)

### 1. Clé API App Store Connect
App Store Connect → *Utilisateurs et accès* → *Intégrations* → *Clés de l'API App Store Connect* →
*Générer une clé* avec le rôle **App Manager**. Noter le **Key ID** et l'**Issuer ID**, télécharger le `.p8`
(téléchargeable une seule fois).

### 2. Certificat de distribution (.p12)
Sur le Mac : *Trousseau d'accès* → certificat **Apple Distribution** de l'équipe (avec sa clé privée) →
clic droit → *Exporter* en `.p12` avec un mot de passe.
Pas de certificat ? developer.apple.com → *Certificates* → *+* → *Apple Distribution*.

### 3. Profil de provisionnement
developer.apple.com → *Profiles* → le profil **App Store** de `com.bikemanager.ios` (actuellement
« Bike Manager App store connect profile ») → *Download*. Il doit inclure le certificat du point 2.
Le workflow utilise le nom contenu dans le profil, peu importe lequel.

### 4. Secrets GitHub
*Settings → Secrets and variables → Actions → New repository secret*

| Secret | Contenu | Pour le générer (macOS) |
|---|---|---|
| `IOS_GOOGLE_SERVICE_INFO_PLIST` | `iosApp/iosApp/Firebase/Release/GoogleService-Info.plist` en base64 | `base64 -i GoogleService-Info.plist \| pbcopy` |
| `IOS_DIST_CERT_P12_BASE64` | Le `.p12` en base64 | `base64 -i cert.p12 \| pbcopy` |
| `IOS_DIST_CERT_PASSWORD` | Mot de passe du `.p12` | |
| `IOS_PROVISIONING_PROFILE_BASE64` | Le `.mobileprovision` en base64 | `base64 -i profil.mobileprovision \| pbcopy` |
| `ASC_KEY_ID` | Key ID de la clé API | |
| `ASC_ISSUER_ID` | Issuer ID | |
| `ASC_PRIVATE_KEY` | Contenu **brut** du fichier `.p8` (avec les lignes BEGIN/END) | `cat AuthKey_XXXX.p8 \| pbcopy` |

## Numéro de build

Le `CFBundleVersion` doit augmenter à chaque envoi. Le workflow utilise `10 + github.run_number` (le dernier
envoyé à la main était 8). Si besoin, la variable de dépôt `IOS_BUILD_NUMBER_OFFSET` permet de le remonter.

`Info.plist` lit maintenant la version depuis les réglages du projet (`MARKETING_VERSION` /
`CURRENT_PROJECT_VERSION`), comme Android : dans Xcode, la version se change dans *General → Identity*.

## Points d'attention

- **Conformité export** : sans la clé `ITSAppUsesNonExemptEncryption` dans `Info.plist`, App Store Connect
  pose la question du chiffrement à chaque build avant de le rendre disponible. Si l'app n'utilise que le
  chiffrement standard (HTTPS, Firebase), ajouter `ITSAppUsesNonExemptEncryption = NO` évite cette étape.
- Le certificat de distribution expire au bout d'un an et le profil aussi : il faudra alors mettre à jour
  les deux secrets.
