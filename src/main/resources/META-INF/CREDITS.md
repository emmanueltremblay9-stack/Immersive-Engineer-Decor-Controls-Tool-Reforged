# Credits

## Original Projects

- Stefan Wilhelm / wilechaote / Wile / stfwi: original Engineer's Decor, original Gauges and Switches / RsGauges, and original Engineer's Tools.
- Labeled Storage Crate GUI, block model/state and textures are restored from Engineer's Decor 1.1.28 at commit 837b8678f4fb5ebd818d14c5cbb476273be8405b; the original MIT attribution is retained.

Source references:

- https://github.com/stfwi/engineers-decor
- https://github.com/stfwi/rsgauges
- https://github.com/stfwi/engineers-tools
- https://github.com/ialwaysaskedforthat/rsgauges

## Community Port Work Used

- Waffle / ialwaysaskedforthat: RsGauges 1.20.1 port lineage credited by the 1.21.1 port source.
- MCFabikDE / MCFabik: RsGauges 1.21.1 NeoForge port resources used for the controls module.

Source reference:

- https://github.com/MCFabik/rsgauges-port

## Modernization Work

- Emmanuel / OblixorPrime: NeoForge 1.21.1 modernization, package/namespace migration, fusion architecture, build setup, resource cleanup, documentation, and local Prism test packaging.

## Runtime Dependency

- BluSunrize and Immersive Engineering contributors: Immersive Engineering, required at runtime. This fork depends on IE for referenced industrial assets, manual behavior, and FE compatibility; IE remains a separate upstream project under its own license.

## Industrial tank assets

- Dirty Studyo / Emmanuel (OblixorPrime) supplied the V36 Small, Large and Heavy Industrial Tank models and original material atlases for IEDCTR, and applied the fluid-port tonal treatment.
- Immersive Engineering / BluSunrize and contributors supplied the art used for the two port texture crops. The upstream IE tank model used as a reference credits Damien A.W. Hazard. See the source links and add-on terms in `NOTICE.md`. [Blu's License of Common Sense](https://github.com/BluSunrize/ImmersiveEngineering/blob/75a27f03e4243544243567e8d5c38d336f4f10f4/LICENSE)

## User-provided GUI artwork

- Small Fluid Funnel reference artwork supplied by the repository owner for this integration. The Toolkit code is MIT-licensed at the pinned commit, but no separate artwork license statement was supplied; this attribution records provenance without claiming a separate license.
- Passive Fluid Accumulator reference artwork supplied by the repository owner for this integration. No separate artwork license statement accompanied the PNG; this records provenance without asserting a separate license.

## Reviewed fluidlogging reference

- Leximon, NightEpiphany / MoreThanHidden, and KoalaNalle / PricelessKoala:
  Fluidloggable and its PR15 modded-fluid synchronization corrections, reviewed
  during the native implementation. No upstream code, assets or mixins are copied.
- Exact commits, verified MIT license and reuse inventory:
  [native-fluidlogging.md](docs/testing/native-fluidlogging.md).

## User-provided GUI artwork

- The Fluid Barrel reference image (`fluid barrel.png`) was supplied by the repository owner for exact GUI integration. No separate artwork license statement accompanied the source. The original reference, pixel-exact Toolkit JSON, native Toolkit render, and validation record are kept in `docs/gui-art/fluid-barrel/`.
## Small Water Freezer GUI artwork

- Artwork: `Small Water Freezer.png`, supplied in the local IEDCTR image folder, 941×1672, SHA-256 `be8066887498aa01d029123da7a33ad32a1e935907ae3a3e706ccdd09bfaa3eb`. The resource copy is byte-for-byte identical; the source file was left unchanged.
- Design reference: [GUI Architect Designer DEV PR #3](https://github.com/emmanueltremblay9-stack/Master-Generalist-GUI-Architect-Designer-DEV/pull/3), observed source commit `42215126e1c777073644658518af1ef7840b00c9`.
- The panel crop is `(259, 614, 422, 443)` from the source image and is mapped into the 209×235 Freezer menu. Example item art, text, values, and gauge fills are replaced with live menu data.
- No separate artwork license was present in the accessible source material; this integration follows the project owner’s explicit request.

## Retained fluid-machine V1 artwork

- Funnel V1 and Passive Fluid Accumulator V1 are owner-retained concepts preserved in [GUI Architect Designer DEV PR5](https://github.com/emmanueltremblay9-stack/Master-Generalist-GUI-Architect-Designer-DEV/pull/5), source commit `0c166b34fb19cdf4a54373ff5e9c4770a854be12`. The runtime copies both 1254-square PNGs byte-for-byte.
- Funnel SHA-256: `c5dcc2ee56fdace5f9bf66456e0a4dca91ce4fddb78887a9a6b60ff914336a64`; Accumulator SHA-256: `da2a83c0f8cc68be5f69ad4f3cc392cc4a600206ae39ac8b81142e421e466872`.
- These flattened originals replace the legacy gray runtime backgrounds, not the machine mechanics. No separate artwork license statement was supplied; this records provenance without asserting a separate license.
