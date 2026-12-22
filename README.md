# Cover Home

[Français](#français) · [English](#english)

<img src="docs/player.png" width="360" alt="Cover Home music player">

## Français

### Pourquoi

Avant One UI 9, déverrouiller l'écran externe d'un Galaxy Z Flip laissait sur le fond d'écran et l'horloge. Depuis One UI 9, on arrive sur Now Brief ou sur une page de widgets, et aucun réglage ne permet de revenir en arrière.

Cover Home rétablit cet accueil : après le déverrouillage, l'écran externe affiche votre fond d'écran et votre horloge en plein écran, ou un lecteur quand de la musique est en cours.

Un simple widget ne suffit pas, car One UI 9 lui impose des marges. Cover Home affiche donc son propre écran.

### Fonctionnement

| Situation | Ce qui s'affiche |
|---|---|
| Aucune musique | Fond d'écran, horloge, date et batterie |
| Musique en cours | Pochette en plein écran, titre, artiste, barre de lecture et boutons |
| Musique en pause | Le lecteur reste 30 secondes, puis devient une pastille pour reprendre la lecture |
| Appel, navigation, minuteur ou progression | Une pastille reprenant la notification |

- **Balayer** ferme Cover Home et ouvre la page d'accueil de l'écran externe, au lieu de la dernière application.
- **Toucher le titre ou l'artiste** ouvre l'application de musique.
- **Toucher la pastille** ouvre l'application concernée ou reprend la musique.
- **Les boutons extérieurs du lecteur** (♥, ✕, etc.) sont ceux que fournit l'application de musique.
- **Verrouiller** ramène à Cover Home au prochain déverrouillage.

L'horloge et la batterie se déplacent, se redimensionnent et changent de couleur. L'horloge propose trois styles, 12 polices et l'import d'un fichier TTF ou OTF. L'écran de fond et l'écran de musique gardent chacun leurs positions et leurs tailles.

### Installation

Il faut un Galaxy Z Flip sous Android 12 ou plus récent. Le projet vise One UI 9.

1. Téléchargez l'APK depuis les [versions publiées](https://github.com/Quinterop/cover-home/releases/latest), puis ouvrez-le sur le téléphone ou installez-le avec `adb install`.
2. Ouvrez Cover Home et autorisez l'**affichage par-dessus les autres applications**, puis l'**accès aux notifications**. Si une option est grisée, ouvrez la page d'informations de l'application, puis ⋮ > **Autoriser les paramètres restreints**.
3. Touchez **Choose wallpaper** pour le fond d'écran, puis **Edit clock and battery** pour la disposition.
4. Activez **Show on the cover after unlocking**.
5. Pliez, verrouillez, puis déverrouillez le téléphone.

L'interface de l'application est en anglais.

### En cas de problème

| Problème | Solution |
|---|---|
| L'écran de Samsung apparaît brièvement | Cochez **Use overlay method** |
| Balayer ouvre Now Brief | Désactivez Now Brief dans Paramètres > Écran externe |
| Balayer n'ouvre pas la page d'accueil | Activez **Home button helper** (service d'accessibilité facultatif) |
| ♥ et ✕ sont inversés | Cochez **Swap the two outer player buttons** |
| L'application de musique ne s'ouvre pas sur l'écran externe | Autorisez-la dans Good Lock > MultiStar |

### Autorisations et confidentialité

- **Affichage par-dessus les autres applications** : ouvrir Cover Home sur l'écran externe.
- **Accès aux notifications** : lire la musique en cours et remplir la pastille.
- **Accessibilité (facultatif)** : appuyer sur Accueil. Le service ne peut pas lire l'écran.

L'application ne demande pas l'accès à Internet. Le contenu des notifications n'est pas enregistré.

### Limites

- Projet personnel et expérimental : le comportement peut varier selon le modèle et la version de One UI.
- La Now Bar de Samsung ne peut pas être intégrée. La pastille en est une imitation, basée sur les notifications.
- Une notification ou l'appareil photo ouverts depuis l'écran de verrouillage peuvent se retrouver sous Cover Home. Balayez pour les afficher.

### Compiler

Sous Debian ou Ubuntu :

```sh
sudo apt install aapt apksigner zipalign dalvik-exchange android-sdk-platform-23 openjdk-17-jdk-headless
./build.sh
```

La première compilation crée `debug.keystore`. Conservez ce fichier : Android n'accepte une mise à jour que si elle est signée avec la même clé. Pour passer d'un APK signé avec une autre clé au vôtre, désinstallez d'abord l'ancien, ce qui efface ses réglages.

## English

### Why

Before One UI 9, unlocking a Galaxy Z Flip's cover screen left you on your wallpaper and clock. One UI 9 sends you to Now Brief or a widget page instead, and no setting brings the old behavior back.

Cover Home restores that landing screen: after unlocking, the cover shows your wallpaper and clock fullscreen, or a player while music is playing.

A plain widget isn't enough because One UI 9 forces margins around it, so Cover Home shows its own screen.

### Behavior

| Situation | What you see |
|---|---|
| No music | Wallpaper, clock, date and battery |
| Music playing | Fullscreen album art, title, artist, seek bar and buttons |
| Music paused | The player stays for 30 seconds, then becomes a pill you can tap to resume |
| Call, navigation, timer or progress | A pill showing the notification |

- **Swiping** closes Cover Home and opens the cover's home page instead of the last app.
- **Tapping the title or artist** opens the music app.
- **Tapping the pill** opens the app it came from, or resumes the music.
- **The player's outer buttons** (♥, ✕ and so on) are the ones the music app provides.
- **Locking** brings you back to Cover Home at the next unlock.

The clock and battery can be moved, resized and recolored. The clock has three styles, 12 fonts, and can import a TTF or OTF file. The wallpaper and music screens each keep their own positions and sizes.

### Setup

You need a Galaxy Z Flip on Android 12 or later. The project targets One UI 9.

1. Download the APK from the [latest release](https://github.com/Quinterop/cover-home/releases/latest), then open it on the phone or install it with `adb install`.
2. Open Cover Home and allow **Appear on top**, then **Notification access**. If either is greyed out, open the app's info page, then ⋮ > **Allow restricted settings**.
3. Tap **Choose wallpaper**, then **Edit clock and battery** to arrange the screen.
4. Turn on **Show on the cover after unlocking**.
5. Fold, lock and unlock the phone.

### Troubleshooting

| Problem | Fix |
|---|---|
| Samsung's screen flashes first | Tick **Use overlay method** |
| Swiping opens Now Brief | Turn off Now Brief in Settings > Cover screen |
| Swiping doesn't reach the home page | Turn on **Home button helper** (optional accessibility service) |
| ♥ and ✕ are on the wrong sides | Tick **Swap the two outer player buttons** |
| The music app won't open on the cover | Allow it in Good Lock > MultiStar |

### Permissions and privacy

- **Appear on top:** opens Cover Home on the cover screen.
- **Notification access:** reads what is playing and fills the pill.
- **Accessibility (optional):** presses Home. The service cannot read the screen.

The app does not request internet access. Notification content is not saved.

### Limitations

- This is a personal, experimental project: behavior may vary by model and One UI version.
- Samsung's Now Bar can't be embedded. The pill imitates it using notifications.
- A notification or the camera opened from the lock screen may end up underneath Cover Home. Swipe to reveal it.

### Building

On Debian or Ubuntu:

```sh
sudo apt install aapt apksigner zipalign dalvik-exchange android-sdk-platform-23 openjdk-17-jdk-headless
./build.sh
```

The first build creates `debug.keystore`. Keep that file: Android only accepts an update signed with the same key. To replace an APK signed with a different key, uninstall the old one first, which erases its settings.

---

Images: `docs/` holds renders of the app's own drawing code with placeholder artwork, not phone screenshots. · Les images de `docs/` sont des rendus du code de dessin de l'application avec des pochettes fictives, pas des captures d'écran.
