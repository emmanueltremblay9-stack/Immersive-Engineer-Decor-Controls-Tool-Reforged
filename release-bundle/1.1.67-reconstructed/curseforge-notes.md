# IEDCTR 1.1.67 — HD GUI Edition

Updated HD interfaces for the factory, machines, and storage on Minecraft 1.21.1 and NeoForge.

## HD interfaces and controls

- Corrected V5 artwork updates the machine and storage panels. Taller screens fit smaller windows with item slots, the hotbar, and mouse targets following the same layout.
- The **Small Solar Panel** opens on the silver R3 face, with a short FE gauge below the input/output slot.
- The **Factory Hopper** and **Factory Dropper** show the Manual, Redstone, and Trigger buttons moving down and returning when clicked. The **Factory Block Placer** keeps the selected side bar visibly depressed once the server confirms the selection.
- The **Small Mineral Smelter** shows its chamber glow while actively heating. The **Small Water Freezer** explains how to recover items from its legacy slot with Ctrl+Shift+R and keeps those items stored when the player's inventory is full.
- The **Metal Crafting Table**, **Labeled Crate** inventory, and **Label Editor** use the updated panels. The crate's displayed item samples the light in front of its face for better readability.

## Standard download

The standard JAR is **89.67 MB (89,674,637 bytes)**. Removing superseded GUI assets from the package and recompressing the archive saves **28.18%** compared with the untrimmed 1.1.67 build of the same code (124,859,600 bytes). The packaging change preserves gameplay and the active HD artwork. The previous public 1.1.66 JAR was 25.85 MB.

## Workshop and placement changes since 1.1.66

Build each **V36 Industrial Tank** from Immersive Engineering Steel Sheetmetal and form it with the Engineer's Hammer.

| Tank | Steel Sheetmetal blocks | Capacity |
| --- | ---: | ---: |
| Small | 36 | 1,024,000 mB |
| Large | 52 | 2,048,000 mB |
| Heavy | 132 | 8,192,000 mB |

Both ports accept and supply fluid. An Immersive Engineering pump can draw directly from the top. Redstone controls automatic discharge from the bottom, and external pipes can still transfer fluid. See the [tank assembly diagrams](https://github.com/emmanueltremblay9-stack/Immersive-Engineer-Decor-Controls-Tool-Reforged/blob/619d656286fadf354c2e993b51e8b211acc404e7/docs/testing/industrial-tanks-v36/ASSEMBLY.md).

The **Heavy Industrial Double-T Support** preserves orientation and roll when extending from the end of a matching support. Placing the same item against the side of a standing support creates a horizontal piece.

## Requirements and installation

- Minecraft **1.21.1**, **Java 21**, and **NeoForge 21.1.230+** for Minecraft 1.21.1.
- **Immersive Engineering 12.4.2-194+** is required. **JEI 19.32.0.359+** is optional.
- Back up your worlds, remove the previous IEDCTR JAR from the mods folder, and use the same 1.1.67 JAR on the client and server for multiplayer. Credits and asset notices are included in the JAR.

The exact packaged JAR was tested in Minecraft with the Freezer and Smelter active before and after a resource reload. A dedicated-server smoke test also ran with the packaged JAR.

**Résumé FR** — Interfaces HD corrigées et commandes plus lisibles pour Minecraft 1.21.1 et NeoForge. Le JAR standard de 89,67 Mo conserve les visuels HD actifs et le gameplay.
