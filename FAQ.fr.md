# LapinouMod : questions et réponses

[English](FAQ.md)

## Avant de commencer

### Est-ce que ça marchera sur ma Fire TV ?
LapinouMod fonctionne sur Fire OS 7. Fire OS 8 et 14 devraient fonctionner, mais personne ne les a encore testés. Il ne fonctionne pas sur Fire OS 6 et les versions plus anciennes, ni sur les appareils Vega OS comme la Fire TV Stick 4K Select. Votre version est affichée dans les paramètres de la Fire TV, sous **Ma Fire TV > À propos**.

### Est-ce qu'il « roote » ma Fire TV ou supprime quelque chose ?
Non. Il ajoute un écran d'accueil et ne supprime rien. Vous pouvez le désactiver à tout moment, et la Fire TV fonctionne alors comme Amazon l'a conçue.

### De quoi ai-je besoin pour l'installer ?
D'un ordinateur sous Windows, macOS ou Linux, sur le même réseau que la Fire TV, et de 10 minutes environ.

### Est-ce gratuit ?
Oui, et son code est ouvert, sous licence MIT.

## L'utiliser

### Comment changer l'application qui s'ouvre au démarrage ?
Choisissez la tuile **Startup app** (application de démarrage), ou maintenez le bouton central sur une application. Choisissez **None** (aucune) pour démarrer sur l'écran d'accueil.

### Comment masquer une application, ou la faire revenir ?
Maintenez le bouton central sur l'application pour la masquer. **Hidden apps** (applications masquées) la fait revenir.

### Comment retrouver l'écran d'accueil d'Amazon ?
Choisissez la tuile **LapinouMod** et coupez l'interrupteur. Pour le réactiver, ouvrez LapinouMod depuis la liste des applications de la Fire TV.

### Pourquoi l'écran met-il quelques secondes à apparaître ?
Sur Fire OS 7, toutes les applications doivent attendre après un appui sur Accueil. Cela prend 3 à 5 secondes, et LapinouMod affiche un écran sombre pendant ce temps.

## Quand quelque chose ne marche pas

### Le programme d'installation ne trouve pas la Fire TV. Que vérifier ?
Réveillez la télé, vérifiez que le débogage ADB est activé, et vérifiez l'adresse IP. L'ordinateur et la télé doivent être sur le même réseau, pas sur un réseau invité.

### Le bouton Accueil ouvre de nouveau la page d'Amazon. Pourquoi ?
Ouvrez LapinouMod et vérifiez que l'interrupteur est activé. Si la page dit que le service d'accessibilité est désactivé, relancez l'installation.

### Comment l'enlever ?
Réactivez le débogage ADB et lancez `Uninstall.cmd`, ou `sh install.sh --uninstall` sur Mac et Linux. Vous pouvez aussi le désinstaller sur la télé comme n'importe quelle application.

## Vie privée

### Qu'envoie-t-il sur internet ?
Seulement ce qu'il faut pour la météo. Pour trouver votre région, il contacte geojs.io, qui voit votre adresse internet publique. Les prévisions viennent d'Open-Meteo. Si vous choisissez une ville vous-même, geojs.io n'est plus contacté. Il n'y a ni compte, ni pub, ni pistage.

### Pourquoi demande-t-il le service d'accessibilité ?
C'est ainsi qu'il remarque que la page d'accueil d'Amazon s'est ouverte. Il voit quelle application est au premier plan. Il ne demande pas à lire l'écran ni vos appuis sur les touches.

### Où signaler un problème ?
Ouvrez un ticket sur [GitHub](https://github.com/lapintong/LapinouMod/issues).
