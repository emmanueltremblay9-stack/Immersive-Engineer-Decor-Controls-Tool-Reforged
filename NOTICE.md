# Notice

Engineer's Decor & Controls Reforged is an unofficial NeoForge 1.21.1 modernization fork and fusion project.

It includes modernization work based on:

1. Engineer's Decor by Stefan Wilhelm / wilechaote, licensed under the MIT License.
2. Gauges and Switches / Redstone Gauges and Switches / RsGauges by Stefan Wilhelm / wilechaote / Wile / stfwi, licensed under the MIT License.
3. Engineer's Tools by Stefan Wilhelm / wilechaote / Wile / stfwi, licensed under the MIT License.
4. RsGauges 1.20.1 port work by Waffle / ialwaysaskedforthat, used through the attribution lineage of the 1.21.1 port resources.
5. RsGauges 1.21.1 NeoForge port resources by MCFabikDE / MCFabik, licensed under the MIT License.
6. Labeled Storage Crate GUI, block model/state and textures restored from Engineer's Decor 1.1.28 by Stefan Wilhelm, licensed under the MIT License; source commit 837b8678f4fb5ebd818d14c5cbb476273be8405b.

Source references:

- https://github.com/stfwi/engineers-decor
- https://github.com/stfwi/rsgauges
- https://github.com/stfwi/engineers-tools
- https://github.com/ialwaysaskedforthat/rsgauges
- https://github.com/MCFabik/rsgauges-port

Runtime dependency:

- Immersive Engineering by BluSunrize and contributors is required at runtime. The IE mod is distributed separately under its upstream license.

## Industrial tank artwork

Dirty Studyo / Emmanuel (OblixorPrime) supplied the V36 tank models and original material atlases for this IEDCTR integration.

The two port PNGs in `textures/block/industrial_tanks/` use art from Immersive Engineering / BluSunrize and contributors. `fluid_port.png` uses the 16×16 region at (48, 0) with tonal treatment by Dirty Studyo. `redstone_port.png` uses the 16×16 region at (96, 48). Both derivatives retain the upstream add-on terms and stay outside the repository's MIT grant. [Fluid port source](https://github.com/BluSunrize/ImmersiveEngineering/blob/75a27f03e4243544243567e8d5c38d336f4f10f4/src/main/resources/assets/immersiveengineering/textures/block/multiblocks/tank.png) · [Redstone port source](https://github.com/BluSunrize/ImmersiveEngineering/blob/75a27f03e4243544243567e8d5c38d336f4f10f4/src/main/resources/assets/immersiveengineering/textures/block/multiblocks/multiblock_components.png) · [Blu's License of Common Sense](https://github.com/BluSunrize/ImmersiveEngineering/blob/75a27f03e4243544243567e8d5c38d336f4f10f4/LICENSE)

Original Engineer's Decor copyright:

Copyright (c) 2018-2019 Stefan Wilhelm (wile)

Original RsGauges copyright:

Copyright (c) 2018-2018 Stefan Wilhelm (wile)

Original Engineer's Tools copyright:

Copyright (c) 2018-2020 Stefan Wilhelm (wile)

RsGauges 1.21.1 port copyright notice preserved from the source used:

Copyright (c) 2026 MCFabikDE

Modernization and fusion changes:

Copyright (c) 2026 Emmanuel / OblixorPrime

This project is not official and is not affiliated with the original author unless explicit permission is later obtained.

Fluidlogging reference review:
Fluidloggable v2-1.21-refilled and PR15 were independently inspected against their
actual MIT LICENSE, Copyright (c) 2022 - 2023 Leximon. This cycle uses newly
authored native block-state code; no Fluidloggable code/assets are bundled and no
Fluidloggable dependency is added. See docs/testing/native-fluidlogging.md for
the pinned references and file-level reuse inventory.
