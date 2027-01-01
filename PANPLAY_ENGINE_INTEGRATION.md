# PanPlay engine integration — Five Stars Port

## Objective

Reuse the PanPlay 1.2.7 execution engine already integrated and maintained in
`rafael8informatica-a11y/PES2021-PORT`, while keeping Five Stars Port's
application identity, launcher UI, game-folder flow and GTA V profile separate.

## Pinned source snapshot

- Source repository: `https://github.com/rafael8informatica-a11y/PES2021-PORT`
- Source ref: `21f3efa6af913998af9c8c5a5692ba12cc8e39b3`
- Engine lineage: PanPlay 1.2.7, with the separately pinned PanVK 27.0.0 driver metadata.
- Integration status and limitations: see the source repository's
  `PANPLAY_1.2.7_INTEGRATION_STATUS.md`.

The source snapshot is pinned deliberately. Do not silently follow a moving
branch or upgrade the engine while adapting GTA V.

## Components to reuse

- PanPlay container and component management.
- Wine/Proton startup and prefix management.
- FEX/Box64 architecture translation selection.
- DXVK and VKD3D configuration.
- PanVK driver management and Vulkan capability checks.
- Winlator-derived X server, native socket/shared-memory support.
- Audio, controller/input and session logging infrastructure.

## Five Stars-specific work

1. Keep `com.fivestars.port` as the Android application ID and retain a
   Five Stars-owned launcher UI. Do not expose the original PanPlay manager
   as the primary home screen.
2. Adapt runtime paths, authorities, intents and app-private storage to
   `com.fivestars.port`; do not leave PES package identifiers in runtime code.
3. Add a GTA V Legacy profile and validate the selected folder before launch.
4. Connect the Five Stars launch action to a real runtime start operation only
   after the runtime is staged and its preflight passes.
5. Keep the original PES 2021 repository independent.

## Android compatibility constraint

The PanPlay 1.2.7 integration notes document a legacy executable-runtime
constraint: its Wine/wineserver execution model currently expects
`targetSdk 28` because newer target SDK W^X behavior can block execution
from app-private storage. This must be assessed and applied consistently
before importing the runtime. Do not keep Five Stars at targetSdk 35 and
assume the runtime will work unchanged.

## Validation gates

- A: Five Stars debug APK builds after engine source integration.
- B: runtime components install and pass checksum/architecture preflight.
- C: Wine/Proton initializes a prefix and executes a small Windows test program.
- D: a Windows GUI/3D test renders on the Android display surface.
- E: GTA V Legacy files pass validation and the game process starts.
- F: GTA V renders and accepts input/audio on the target phone in repeatable tests.

Passing a build does not pass any runtime gate. A launcher screen or a
successful Wine boot is not proof that GTA V runs.

## Licensing and provenance

Preserve the PanPlay MIT and Winlator LGPL-2.1 notices from the source
integration. Keep third-party notices adjacent to imported code and assets.
Do not copy proprietary GTA V game files into this repository or APK.
