# Extracteur Mail · Sync 30 Numérique

APK de test 1.0.0 (1), com.sync30.extracteurmail, Android 9+. Java, WebView système, SQLite et jsoup 1.18.3 (MIT, https://jsoup.org/license).

Ouvrir une page HTTPS dont la collecte est autorisée, puis utiliser « Analyser et défiler ». Le navigateur parcourt la liste affichée au premier plan, sans ouvrir les profils, contourner de restriction ou envoyer de messages. Sur les longues pages, chaque lecture traite les 200 000 premiers caractères et jusqu’à 3 000 liens mailto. Fin après trois positions inchangées ou 1 000 lectures. Résultats locaux, export CSV et TXT. La démonstration utilise 20 adresses fictives example.org. Les données de démonstration sont enregistrées comme les autres. Le menu Contacts permet leur suppression.

La vérification facultative au démarrage consulte les Releases GitHub. Installation manuelle. Aucune publication Play Store. Signature de test SHA-256 42d84fdf0e45ee4f2a892b529fd9f84a5d56bb600d6a7089b125ee4fce477fee. Ne jamais déposer une clé dans le dépôt.

Construction : voir build.sh et le workflow Android. Variables TOOLS (répertoire contenant ecj.jar et jsoup.jar), BUILD_TOOLS (35.0.0), ANDROID_JAR (API 35), KEYSTORE et STOREPASS. Le test JVM utilise des données fictives. Les essais sur appareil et la signature de diffusion restent à valider.
