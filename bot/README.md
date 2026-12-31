# CHK Bot pour Android

Application Android indépendante d’Extracteur Mail sous le package `com.sync30.bot`. L’installation et les mises à jour de CHK Bot laissent le package `com.sync30.extracteurmail` en place. Android sépare leurs cookies, réglages et historiques. Le partage de texte Android et le bouton **Coller un lien ou un texte** permettent de transférer une sélection sans partager les identifiants.

## Première mission

1. Sur l’accueil, **Essayer sur le fil local** ouvre une page hors ligne de cinq messages et trois auteurs, puis lance une mission d’essai. Le compteur et le journal permettent de vérifier chaque réponse. Réinitialiser le fil efface seulement les données de l’atelier.
2. Sur un site qui accepte ce type d’automatisation, entre l’adresse HTTPS et connecte-toi directement dans le navigateur. Ouvre la discussion ou le fil puis touche **Mission**.
3. Indique les sujets à suivre. Par exemple, `jeux Android, football -pub` cherche les deux premiers mots ensemble ou le football, en excluant les publicités marquées « pub ». Les guillemets indiquent une expression exacte.
4. Si tu laisses le modèle vide, le moteur propose une réponse en français ou en anglais grâce à ses règles et aux exemples que tu as fournis dans **Réglages**. Relis et corrige la proposition. Les exemples utilisent une ligne par paire, par exemple `où installer le jeu => Il est disponible sur Google Play.`
5. Pour répondre sans validation individuelle, choisis un filtre, un texte prédéfini, ton nom affiché à exclure et un plafond. Le site doit autoriser l’automatisation et les destinataires doivent avoir demandé la réponse. Les variables `{auteur}` et `{sujet}` personnalisent le modèle. L’application examine le fil tant qu’elle reste visible. **Arrêter** interrompt la suite. Un clic déjà envoyé peut aboutir.
6. L’exploration des discussions permet d’ouvrir au maximum huit permaliens reconnus du même domaine. Les liens externes, URL d’actions, paramètres et ancres sont écartés. Le bouton de réponse doit se trouver dans l’article ou être lié à son formulaire. Le bot ne cible pas les iframes, les mots de passe, les pages de paiement, les CAPTCHA et les interfaces sans structure HTML reconnue.
7. Le journal conserve localement le domaine, l’auteur affiché, une référence de la publication, la date et l’état. Le doublon est bloqué avant le clic. Le bot attend un nouveau texte dans la bonne discussion et un éditeur fermé ou vidé. C’est une confirmation visuelle, pas une garantie de stockage sur le serveur. En cas de doute, vérifie manuellement le fil. Oublier une entrée permet un nouvel essai. Les homonymes peuvent être confondus et un changement de nom peut échapper au filtre.

## X

- Sur le site X, ouvre un post avec une adresse de la forme `https://x.com/nom/status/123`. Dans **Mission**, colle le texte du post ou utilise ton modèle, puis **Préremplir dans X**. Vérifie le destinataire et le texte dans le composeur. Si le site ignore les paramètres, reviens au bon message et colle la réponse copiée. Valide toi-même l’envoi et son état dans le journal. Aucune automatisation du site X.
- Pour les mentions entrantes, l’option **Réponses aux mentions · API X** nécessite un accès développeur avec jeton OAuth 2 utilisateur, renouvelé avant expiration. Les autorisations nécessaires sont `users.read`, `tweet.read` et `tweet.write`. Les appels peuvent coûter des crédits. Le jeton est chiffré sur l’appareil avec Android Keystore dès Android 6 et uniquement en mémoire sur Android 5. Ne fournis jamais le mot de passe du compte ou une clé secrète d’application.
- Enregistre une règle puis annonce le code et son effet sur ton compte conformément aux règles X. Une demande doit avoir le texte exact `@toncompte CODE`. Une campagne de marque, d’éditeur ou d’annonceur nécessite l’approbation de X. Le lancement manuel de la mission peut lire jusqu’à 100 mentions et envoyer au maximum trois réponses prédéfinies. Le module traite les refus STOP, évite un nouvel envoi au même compte et conserve à part les identifiants X, le curseur de lecture et les réservations. Les historiques API et navigateur sont distincts.
- [Règles X](https://help.x.com/fr/rules-and-policies/x-automation) · [Mentions](https://docs.x.com/x-api/users/get-mentions) · [Publication](https://docs.x.com/x-api/posts/create-post) · [Tarification](https://docs.x.com/x-api/getting-started/pricing)

## Construction et distribution

Le projet Gradle se trouve dans `bot/`, sur la branche `bot-android`. Utiliser Java 17, Android SDK 34 et le wrapper Gradle 8.7. Code natif Java 8, minimum Android 5. Le script JavaScript dans les assets est exécuté uniquement par WebView pendant une mission. Garder Android System WebView à jour.

```sh
cd bot
./gradlew assembleDebug
./gradlew assembleRelease -PbotRevision=1
```

Le suffixe de version est un entier. La version 1.0.n utilise le code n + 1. La CI détermine n à partir des versions déjà publiées. Le build Debug utilise son propre package. Installer la version stable signée pour bénéficier des mises à jour.

- `.github/workflows/bot-android.yml` compile, teste et fournit les artefacts Gradle. Si les secrets de dépôt CHK_BOT_KEYSTORE_BASE64 et CHK_BOT_STORE_PASSWORD sont définis, le workflow signe avec l’alias chkbot et appelle le contrôle de distribution. Sinon, le responsable signe hors ligne le paquet Gradle avec le même keystore et dépose uniquement le fichier signé dans bot/dist. Ne jamais déposer l’accès ou la clé privée dans Git.
- `.github/workflows/bot-web.yml` exécute les contrôles de navigation avec un navigateur isolé et des ressources locales.
- `.github/workflows/bot-release.yml` vérifie la signature, le package et la version, teste l’installation sur Android 15, crée une Release publique stable bot-v1.0.n et compare l’APK téléchargé avec l’original. Le tag principal du dépôt reste celui d’Extracteur Mail.
- Le bot vérifie releases/latest puis recherche la version bot-v la plus récente dans les 30 dernières publications du dépôt partagé. Le téléchargement est limité aux origines de distribution GitHub, avec contrôle du SHA-256 si publié, du certificat, du package et du code de version. L’installation nécessite la validation Android. La détection se fait au démarrage et périodiquement selon le système.
