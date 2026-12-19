# Extracteur Mail · Sync 30 Numérique

## Version 1.1.0 (versionCode 2)
- Android 9+ · `com.sync30.extracteurmail` · Java natif, WebView système, SQLite et Jsoup (MIT).
- Démarrage sur la page d’accueil Web : recherche Google, URL HTTPS, raccourcis sociaux, historique et favoris.
- Huit onglets maximum, navigation arrière/avant, actualisation, mode ordinateur, restauration des onglets, recherche vocale système, traduction de pages publiques, gestion des erreurs et ouverture externe.
- Contacts conservés dans la même base locale. Collecte existante au premier plan des informations affichées sur les pages autorisées, export CSV/TXT.
- L’automatisation ne contourne pas les protections du site. Certains sites bloquent les WebViews ou leurs échanges d’authentification.
- APK signée avec le même certificat de test que la 1.0.0 : SHA-256 42d84fdf0e45ee4f2a892b529fd9f84a5d56bb600d6a7089b125ee4fce477fee.
- La vérification facultative au démarrage consulte les Releases GitHub. Installation Android déclenchée manuellement depuis la release.
- Usage personnel de test. Aucune soumission Google Play.
- Test de parsing d'e-mails, déduplication et export ; test des URL et recherches ; compilation et signature. Les essais sur appareil sont à compléter.
- Ne pas déposer les clés de signature dans Git. La Release et l'artefact contiennent la même APK de distribution signée.

Construction : `build.sh`. Variables `TOOLS`, `BUILD_TOOLS`, `ANDROID_JAR`, `KEYSTORE` et `STOREPASS`. Voir le workflow CI. La CI de contrôle possède une clé éphémère distincte, ses APK ne sont pas distribuées.
