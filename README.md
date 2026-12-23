# Turbo Game Booster — projet Android (Kotlin + Jetpack Compose)

## Obtenir l'APK depuis ton téléphone (sans Android Studio)

1. Sur github.com, crée un dépôt vide.
2. **Add file → Upload files** : envoie `TurboGameBooster.zip` tel quel (pas besoin de le dézipper).
3. **Add file → Create new file**, nom : `.github/workflows/build.yml`, colle le contenu du fichier
   `build.yml` fourni, puis **Commit**.
4. Onglet **Actions** : le build démarre (3-6 min). Une fois la coche verte, ouvre le run →
   **Artifacts** → `turbo-game-booster-apk` → télécharge, dézippe, installe `app-debug.apk`.
5. En cas d'échec (croix rouge) : ouvre l'étape « Compiler l'APK » et envoie-moi l'erreur.

## Ce qui est réellement fonctionnel

- **Boost** : demande l'arrêt des apps en arrière-plan (mesure la RAM avant/après) et active « Ne pas
  déranger » si l'accès est accordé. Si rien n'est possible, l'app l'indique.
- **Bibliothèque** : détecte les jeux installés + ajout manuel, profil par jeu (Room, 100 % local).
- **Key Mapping** : clavier physique → appuis tactiles (service d'accessibilité), éditeur visuel,
  plusieurs profils par jeu, joystick à 4 touches.
- **Game Panel / Crosshair** : overlays flottants (services au premier plan).
- **Performance** : RAM, batterie, température si disponible, CPU si accessible, latence/gigue.
- **Priorité réseau** : VPN local, le jeu garde un accès direct, les autres apps sont coupées.
- **Smart Route** : mesure les réseaux disponibles et recommande le meilleur.
- **Succès** avec contrôle d'intégrité SHA-256, **lecteur de musique** local.

## Limites assumées (rien n'est simulé)

- Souris non gérable sans root ; un appui = un tap bref ; joystick rejoué par segments de 220 ms.
- Pas de FPS. Smart Route = recommandation (Android ne force pas un autre jeu sur un réseau).
- Priorité réseau = blocage des autres apps, pas un limiteur de débit (il faudrait une pile TCP/IP).
- Non testé sur appareil : le code n'a pas pu être compilé dans l'environnement de génération.
