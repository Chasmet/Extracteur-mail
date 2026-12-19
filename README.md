# Extracteur Mail · Sync 30 Numérique

## Version 1.7.0 (versionCode 8)

### Réponses préparées (X)
- Accueil web, menu navigateur ou bouton Réponses sur x.com : cinq modèles enregistrés localement, modifiables avant de copier.
- Sur un post ouvert manuellement, le destinataire est identifié par le chemin standard de son URL, sans lecture des publications, sans script X ni API. Sinon saisir son @compte après vérification personnelle.
- Copier et fermer met le texte dans le presse-papiers. L’utilisateur lit le post, ouvre le composeur X, colle, décide de publier et vérifie lui-même le résultat. Puis utiliser Réponses → Marquer comme publiée (ou Abandonner la préparation). Ne pas marquer une publication non vérifiée.
- Anti-doublons global par @compte normalisé : une nouvelle préparation est bloquée si la personne a été marquée comme répondue ou ne souhaite plus être contactée. Une préparation non résolue doit être publiée et confirmée ou abandonnée avant d'en commencer une autre. Historique local, sans transmission.
- L’envoi automatique sur une liste de résultats et les scripts d’automatisation du site ne sont pas pris en charge. Consulter les règles X : https://help.x.com/fr/rules-and-policies/x-automation. Le navigateur conserve son retour et son défilement manuels. Les contacts et les permissions sont inchangés.

## Version 1.6.0 (versionCode 7)

### Nouveautés de la 1.6.0

Trois boutons visibles dans Contacts : Tout sélectionner (ou désélectionner), Tout copier et Tout effacer. Si un filtre est actif, les actions concernent uniquement ses résultats. Si une sélection manuelle existe, Copier et Effacer affichent son nombre de contacts. La suppression demande toujours une confirmation avec le nombre exact. Les contacts d’autres filtres sont conservés. Une grande liste dépassant la capacité de copie est exportable en TXT.


Le canal personnel reste GitHub Releases. Depuis la 1.2.0, ouvrir les réglages, rechercher la mise à jour et confirmer son installation dans Android. Garder l’application en place pour préserver les données. Ne jamais désinstaller pour changer de version.

### Nouveautés de la 1.5.0

- **Contacts → + → Analyser**. Saisir une adresse ou coller du texte. L’aperçu indique les nouvelles adresses et celles déjà présentes. Confirmer pour enregistrer. L’analyse se fait sur l’appareil, avec un maximum de 2 000 adresses distinctes et 80 000 caractères par import. Le bouton Coller ne lit le presse-papiers que sur demande.
- **Web → Extraire**. Choisir la page chargée sans défilement, ou le défilement automatique. Le dernier choix est mémorisé. La lecture se limite au texte affiché et aux liens e-mail visibles de la page autorisée, sans ouvrir d’autres profils. Le navigateur interrompt la lecture s’il repère un contrôle d’accès ou une limite de requêtes. Le bilan signale les pages trop longues pour une lecture complète.
- **Collectes → Voir les ajouts**. Consulter, chercher et exporter en CSV ou TXT les seules adresses ajoutées lors d’une opération, y compris un import. Les doublons ne changent pas de source. La croix du filtre réaffiche le carnet. Le détail est disponible pour les opérations réalisées à partir de cette version, tant qu’elles figurent dans les 50 dernières entrées du journal. Effacer le journal laisse les contacts intacts.
- Les adresses de format ASCII courant, les liens mailto encodés et les alias avec un signe + sont pris en charge. La détection ne vérifie pas si la boîte existe. Les destinataires des champs de copie et le corps des liens sont ignorés.

### Profils et contacts

Ouvrir **Web → Profils et contacts**. Le panneau réunit sept médias français et anglophones qui indiquent une adresse professionnelle sur leur site. Les profils X sont référencés par les médias. La visibilité des comptes, la disponibilité des adresses et la délivrabilité peuvent changer.

- **Page contact** ouvre la page officielle dans l’application. Lire les consignes du média et choisir uniquement les coordonnées adaptées. La lecture de la page nécessite une action et une confirmation. Elle est réservée aux sources autorisées.
- **Profil X** ouvre le profil via Android. Les adresses de connexion des abonnés ne sont pas publiées par X. Le panneau ne comporte aucun parcours automatique des abonnés ni import de contacts.
- Pour revenir au panneau depuis une page, utiliser le menu du navigateur.

| Média | Profil de la marque | Contact officiel |
| --- | --- | --- |
| ActuIA | [X](https://x.com/actuiafr) | [IA et partenariats](https://www.actuia.com/contact/) |
| Presse-citron | [X](https://x.com/pressecitron) | [Partenariats](https://www.presse-citron.net/contact/) |
| BlogNT | [X](https://x.com/BlogNT) | [Actualité numérique](https://www.blog-nouvelles-technologies.fr/contact/) |
| Begeek | [X](https://x.com/begeek) | [Presse](https://www.begeek.fr/contact) |
| Android Authority | [X](https://x.com/AndroidAuth) | [Applications et sponsoring](https://www.androidauthority.com/contact/) |
| 9to5Google | [X](https://x.com/9to5google) | [Android](https://9to5google.com/contact/) |
| 9to5Mac | [X](https://x.com/9to5mac) | [Logiciels](https://9to5mac.com/contact/) |

Les pages de contact sont des sources d’information. La présence d’une adresse sur un site public ne vaut pas accord pour recevoir de la publicité. [Règles de X](https://help.x.com/fr/rules-and-policies/x-automation) et [recommandations de la CNIL](https://www.cnil.fr/fr/la-prospection-commerciale-par-courrier-electronique-sms-mms-et-automate-dappel).

### Utilisation

- **Web** — Recherche ou adresse dans un seul champ, huit raccourcis, historique et favoris. Le compteur ouvre les onglets. « Agrandir la page » masque les commandes du bas jusqu’au retour Android ou à « Afficher les commandes ». Le menu donne accès au mode ordinateur, à la traduction et aux autres outils. Sur une page, les commandes de lecture et de navigation se placent en bas.
- **Collectes** — Totaux locaux et journal des 50 dernières collectes réelles de cette version. Le journal contient le domaine, la date, les compteurs et le motif d’arrêt. Les anciennes collectes gardent leur compteur global. Quitter le Web suspend la collecte, la reprise reste manuelle.
- **Contacts** — Recherche, filtre par source, tri et sélection par appui long ou sur l’initiale. Exporter une sélection ou les résultats visibles en CSV ou TXT. Chaque suppression demande confirmation.
- **Réglages** — Thème sombre par défaut, clair ou système, taille du texte web de 85 à 130 %, mises à jour intégrées et gestion des sessions. Désactiver l’historique n’efface ni les onglets ouverts ni les favoris.
- La démo a été retirée. Les adresses de démo des anciennes versions restent en base, hors liste, recherche, compteurs de contacts et exports. Les domaines réservés aux exemples et aux environnements locaux sont filtrés à la lecture et à l’insertion. Les nouvelles entrées sont comparées à la [liste des extensions de domaine IANA](https://data.iana.org/TLD/tlds-alpha-by-domain.txt) du 19 décembre 2026, intégrée dans l’application. Une extension créée après cette date pourra être ignorée avant la prochaine actualisation. Ce contrôle ne démontre ni l’existence du domaine ni celle de la boîte. Le compteur historique global des collectes est conservé, y compris les sessions anciennes dont la source est inconnue.

### Environnement

- Android 9+ · `com.sync30.extracteurmail` · Java natif, WebView système, SQLite et Jsoup (MIT). Les icônes sont dessinées localement. Voir ICON-LICENSE.txt.
- Recherche Google et URL HTTPS dans la WebView indépendante de l’application.
- Huit onglets maximum, navigation arrière/avant, actualisation, mode ordinateur, restauration des onglets, recherche vocale système, traduction de pages publiques, gestion des erreurs et ouverture externe.
- Contacts conservés dans la même base locale. Collecte existante au premier plan des informations affichées sur les pages autorisées, export CSV/TXT.
- L’automatisation ne contourne pas les protections du site. Certains sites bloquent les WebViews ou leurs échanges d’authentification.
- APK signée avec le même certificat de test que la 1.0.0 : SHA-256 42d84fdf0e45ee4f2a892b529fd9f84a5d56bb600d6a7089b125ee4fce477fee.
- Mise à jour intégrée : vérification publique de la dernière GitHub Release au démarrage/reprise (temporisation 15 min), puis chaque heure si l’application est ouverte et l’option activée. Téléchargement dans le stockage privé avec progression et annulation. Validation de la taille, SHA-256 si publié, package, versionCode et certificat identiques à l’application installée. Une URI content:// à lecture seule est accordée à l’installateur Android. L’utilisateur confirme l’autorisation d’installation et la mise à jour. Pas de service de vérification en arrière-plan lorsque l’application est fermée.
- Distribution personnelle par GitHub. Aucune soumission Google Play.
- Test de parsing d'e-mails, déduplication et export ; test des URL et recherches ; compilation et signature. Tests de comparaison numérique des versions, validation des URL officielles, restrictions des redirections, empreintes SHA-256. Les essais de téléchargement intégré et d’installation sur appareil sont à compléter.
- Ne pas déposer les clés de signature dans Git. La Release et l'artefact contiennent la même APK de distribution signée.

Construction : `build.sh`. Variables `TOOLS`, `BUILD_TOOLS`, `ANDROID_JAR`, `KEYSTORE` et `STOREPASS`. Voir le workflow CI. La CI de contrôle possède une clé éphémère distincte, ses APK ne sont pas distribuées.

### Contrôles Android

Le scénario de qa/smoke.py utilise un émulateur Android 15 hors ligne. Il vérifie la mise à niveau depuis la 1.3.0 avec passage par la 1.4.0 si disponible. Il contrôle notamment la conservation des données synthétiques, les quatre écrans, les thèmes, les raccourcis, le filtrage des exemples, la recherche, un import confirmé, les doublons et le choix du format d’export par opération. Les tests de page utilisent une page synthétique locale dans Chrome. Les connexions aux sites réels, la création du fichier par le sélecteur système et l’installation interactive nécessitent des essais séparés.

La suite qa/bulk.py vérifie sur un émulateur isolé la migration 1.5.0 → 1.6.0, les trois commandes visibles, la copie par collage de contrôle, l’annulation de la suppression, la suppression filtrée puis la suppression de tous les contacts visibles. Les 20 anciennes lignes de démonstration doivent rester intactes.
