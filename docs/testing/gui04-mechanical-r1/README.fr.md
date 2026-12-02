# GUI04 — boutons mécaniques d’origine, intégration R1

## Objectif et périmètre

Remplacer les aplats opaques du poussoir manuel, de la commande Redstone et de la
commande cycle par leurs trois dessins d’origine, avec un enfoncement individuel.
La cible est la présentation normale du Factory Block Placer dans la PR210.
Cette intégration conserve les cadres, rivets, séparateurs, 54 positions de slots,
hitboxes, tooltips synchronisés et actions réseau existants. Elle ne change aucun
mode de machine, aucune validation serveur et aucun autre écran.

## Sources immuables

| Source | Révision ou empreinte |
| --- | --- |
| GOV, `Master-Generalist-GUI-Architect-Designer-GPT` | `7583217c741ae8ab566e8867de71c651dd3b13b8`, paquet 0.7.0 candidat |
| Sources GOV consultées | `README.md`, `SOURCE_MANIFEST.json`, `PROJECT_PROFILE.json`, `sources/ROLE_AND_AUTHORITY.md`, `sources/PLATFORM_PROFILES.md` |
| Consommateur avant modification | `317535e759e0d64d709b38d500a3ad3bf331b27c`, branche `codex/iedctr-prism-test-20261123` |
| Paquet graphique | `GUI04-Mechanical-R1.zip`, 13 859 979 octets, SHA-256 `91bafe5384b3333296a6c04a3b74ca31b4f5872744ee4767906184aa60f0e948` |
| Image maître conservée | `gui11_v5c/04.png`, SHA-256 `d7bce151b9baad808b69954ffa574b174534a3cefceff8aed76bb65060d8700c` |
| Cible vérifiée | Minecraft 1.21.1, NeoForge 21.1.230, Java 21, ModDev 2.0.141, Parchment 2024.11.17 |

Les quatre PNG ajoutés sont des copies exactes du paquet R1. Leurs tailles et
empreintes figurent dans `ASSET_AUDIT.json` et dans la matrice des ressources GUI.
Le maître aplati et les anciens assets restent conservés. Les faces sont des
régions extraites ; les pixels révélés par l’enfoncement sont une reconstruction
du paquet R1, pas des calques cachés retrouvés. Cette intégration ne constitue
ni une admission au GUI Vault ni une autorisation de réutilisation dans un autre
projet. Aucun droit supplémentaire n’est déduit de la licence du code.

Références de plateforme :
[écrans NeoForge 1.21.1](https://docs.neoforged.net/docs/1.21.1/gui/screens/) et
[textures NeoForge 1.21.1](https://docs.neoforged.net/docs/1.21.1/resources/client/textures/).
Les signatures de rendu employées existent déjà dans le code du consommateur ;
la compilation complète reste une preuve distincte.

## Contrat de rendu

`FactoryPlacerMechanicalArtwork` dessine la base à découpes puis exactement une
tuile de chacun des trois atlas. Toute la composition partage la même pose
native et le facteur `323 / 1254`. Le facteur du contrat graphique initial
`322.666… / 1254` et les hitboxes entières ne servent pas à placer les textures.

| Commande | Position native | Taille de tuile | Atlas |
| --- | --- | --- | --- |
| Manuel | 713, 455 | 109 × 104 | 436 × 104 |
| Redstone | 848, 455 | 111 × 104 | 444 × 104 |
| Cycle | 985, 455 | 112 × 104 | 448 × 104 |

Chaque atlas contient S0, S1, S2, S3 horizontalement. S0 est l’original ; S3 est
enfoncé. L’alpha original 253/254 impose une base à découpes : superposer les
tiles sur le maître complet doublerait la contribution d’alpha. Les textures
utilisent le chargement PNG normal sans filtrage linéaire ajouté. Les atlas ne
contiennent pas de marges entre frames. Les masques et aperçus du paquet graphique
ne sont pas embarqués dans le JAR.

## Contrat d’interaction

Une instance du même `FactoryPlacerButtonAnimation` appartient à chaque bouton.
La course est calculée sur une horloge monotone, avec 75 ms pour l’enfoncement
continu et 100 ms pour le retour ; le rendu choisit parmi les quatre états.
Un clic bref termine son enfoncement avant de revenir, même si appui et relâchement
surviennent entre deux images. Un nouvel appui pendant le retour repart de la
profondeur courante. Maintenir le bouton ne répète ni animation ni action.

Le clic gauche accepté avec curseur vide envoie l’action existante à l’appui.
Le relâchement est capturé même hors du bouton. Sortir de la face commence le
retour visuel ; la capture reste attribuée au bouton initial jusqu’au relâchement,
sans transfert vers un autre bouton ou un slot. Resize, fermeture et perte de
focus réinitialisent uniquement la présentation. Les tooltips des commandes
reviennent au repos pour laisser l’enfoncement visible pendant le geste.

| Commande | Action conservée | Valeur |
| --- | --- | --- |
| Manuel | 21 | 1 |
| Redstone | 20 | Cycle des bits `0 → 1 → 4 → 0`, bit continu conservé |
| Cycle | 20 | `logic ^ 2` |
| Rangées | 22 | 0, 1 ou 2 |

Les frames expriment l’entrée locale, jamais une réussite de placement. Signal,
mode et résultat restent ceux du serveur. R1 ne fournit pas de variantes
graphiques persistantes pour les modes Redstone/Cycle ; les tooltips continuent
à afficher les modes synchronisés.

## Vérifications et limites

Critères observables : repos identique au maître, zéro changement hors des faces,
alpha préservé, mouvement indépendant, retour après clic bref ou sortie, aucune
répétition de paquet au maintien, géométrie et actions existantes conservées.

Les contrôles statiques du paquet ont été réexécutés par un agent distinct de
l’intégrateur, dans la même équipe : 35 empreintes concordantes, 12 combinaisons
individuelles et quatre compositions complètes vérifiées. Aucun pixel ne change
hors des masques ; S0 recompose exactement le RGBA original. Le rapport joint
conserve observations et limites. Cette revue ne vaut pas acceptation visuelle
du propriétaire ni qualification indépendante externe.

Les checks Java purs de géométrie/actions et des timelines ont été compilés puis
exécutés avec le compilateur Java21 réel. Les tests JUnit ajoutent une vérification
des quatre ressources, de la transparence des découpes, de l’alpha de chaque frame
et de la recomposition complète. Ils sont distincts des checks Java purs déjà
exécutés. La matrice statique vérifie les 22 ressources des 18 scènes, dont les
quatre textures mécaniques R1.

| Contrôle local exécuté | Observation |
| --- | --- |
| Checks Java21 des timelines | PASS : stages, maintien, double événement, clic bref, retour, nouvel appui et indépendance |
| Checks Java21 existants de géométrie/actions | PASS : 54 slots, sélection, viewports, entrées et protocole |
| Oracle Python R1 | 43/43 PASS, avec pixels et JAR de fixture explicitement synthétiques |
| Tests Python de livraison et attente écran existants | 37/37 PASS |
| Matrice des 18 interfaces | 9/9 PASS |
| Projection historique et couche R1 | 17/17 PASS, anciens records préservés et mutations inconnues rejetées |

La couche de projection historique R1 enregistre exactement les différences des
huit fichiers existants depuis le commit de départ. Elle permet aux anciens
contrôles de relire leur version historique sans modifier les fichiers actuels,
le JAR ni les tests natifs. Les nouveaux assets et classes ne passent pas par
cette projection. Aucun ancien record n’a été réécrit.

La compilation Gradle locale n’a pas démarré : le téléchargement de la distribution
Gradle9.2.1 a échoué sur l’accès réseau. Aucun faux environnement Minecraft ni
stub n’est utilisé pour la déclarer réussie. Les workflows existants qualifient
le commit poussé avec compilation, JUnit, GameTests, JAR ordinaire puis captures
natives. Le harness exige des captures repos/appuyé/relâché des trois boutons,
les frames réellement observées et la provenance des nouvelles classes/textures.
Les résultats natifs antérieurs ne qualifient pas ce changement.

L’état de ce document à sa préparation est donc : intégration source réalisée,
contrôles statiques/Java purs exécutés, qualification Minecraft du candidat
`NOT_PERFORMED` localement, acceptation propriétaire `PENDING`. Les rapports CI
du commit testé donnent le résultat d’exécution ultérieur ; ce document n’en
présume pas le résultat. La course maximale représente environ 1,03 unité logique :
sa perception selon la taille de fenêtre doit être examinée dans les captures.
Accessibilité complète, nouveaux états persistants, fusion, installation et
publication ne sont pas établis par cette passe.
