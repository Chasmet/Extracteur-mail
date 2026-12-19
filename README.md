# Extracteur Mail · Sync 30 Numérique

## Version 1.3.0 (versionCode 4)

Le canal personnel reste GitHub Releases. Depuis la 1.2.0, ouvrir les réglages, rechercher la mise à jour et confirmer son installation dans Android. Garder l’application en place pour préserver les données. Ne jamais désinstaller pour changer de version.

### Utilisation

- **Web** — Recherche ou adresse dans un seul champ, huit raccourcis, historique et favoris. Le compteur ouvre les onglets. « Agrandir la page » masque les commandes du bas jusqu’au retour Android ou à « Afficher les commandes ». Le menu donne accès au mode ordinateur, à la traduction et aux autres outils. Sur une page, les commandes de lecture et de navigation se placent en bas.
- **Collectes** — Totaux locaux et journal des 50 dernières collectes réelles de cette version. Le journal contient le domaine, la date, les compteurs et le motif d’arrêt. Les anciennes collectes gardent leur compteur global. Quitter le Web suspend la collecte, la reprise reste manuelle. La démonstration utilise 20 adresses fictives et ne les ajoute plus aux contacts.
- **Contacts** — Recherche, filtre par source, tri et sélection par appui long ou sur l’initiale. Exporter une sélection ou les résultats visibles en CSV ou TXT. Chaque suppression demande confirmation.
- **Réglages** — Thème sombre par défaut, clair ou système, taille du texte web de 85 à 130 %, mises à jour intégrées et gestion des sessions. Désactiver l’historique n’efface ni les onglets ouverts ni les favoris.
- Les adresses de démonstration enregistrées avec une version antérieure sont conservées comme les autres contacts. Le filtre par source permet de les retrouver.

### Environnement

- Android 9+ · `com.sync30.extracteurmail` · Java natif, WebView système, SQLite et Jsoup (MIT). Les icônes sont dessinées localement. Voir ICON-LICENSE.txt.
- Recherche Google et URL HTTPS dans la WebView indépendante de l’application.
- Huit onglets maximum, navigation arrière/avant, actualisation, mode ordinateur, restauration des onglets, recherche vocale système, traduction de pages publiques, gestion des erreurs et ouverture externe.
- Contacts conservés dans la même base locale. Collecte existante au premier plan des informations affichées sur les pages autorisées, export CSV/TXT.
- L’automatisation ne contourne pas les protections du site. Certains sites bloquent les WebViews ou leurs échanges d’authentification.
- APK signée avec le même certificat de test que la 1.0.0 : SHA-256 42d84fdf0e45ee4f2a892b529fd9f84a5d56bb600d6a7089b125ee4fce477fee.
- Mise à jour intégrée : vérification publique de la dernière GitHub Release au démarrage/reprise (temporisation 15 min), puis chaque heure si l’application est ouverte et l’option activée. Téléchargement dans le stockage privé avec progression et annulation. Validation de la taille, SHA-256 si publié, package, versionCode et certificat identiques à l’application installée. Une URI content:// à lecture seule est accordée à l’installateur Android. L’utilisateur confirme l’autorisation d’installation et la mise à jour. Pas de service de vérification en arrière-plan lorsque l’application est fermée.
- Usage personnel de test. Aucune soumission Google Play.
- Test de parsing d'e-mails, déduplication et export ; test des URL et recherches ; compilation et signature. Tests de comparaison numérique des versions, validation des URL officielles, restrictions des redirections, empreintes SHA-256. Les essais de téléchargement intégré et d’installation sur appareil sont à compléter.
- Ne pas déposer les clés de signature dans Git. La Release et l'artefact contiennent la même APK de distribution signée.

Construction : `build.sh`. Variables `TOOLS`, `BUILD_TOOLS`, `ANDROID_JAR`, `KEYSTORE` et `STOREPASS`. Voir le workflow CI. La CI de contrôle possède une clé éphémère distincte, ses APK ne sont pas distribuées.


### Contrôles Android

Le scénario de qa/smoke.py utilise un émulateur jetable Android 15 hors ligne. Il installe la version 1.2.0, charge 20 contacts de test dans sa base sur une image de développement Android jetable, puis installe la 1.3.0 par-dessus. Les captures, les éventuels avertissements et les diagnostics sont conservés dans les artefacts du test. La création du fichier par le sélecteur système, la connexion à des sites externes et la confirmation de l’installateur interactif nécessitent des essais séparés.
