# Cataclysm (Fabric 1.21.1)

Nine cataclysms with fully custom client-side rendering (procedural textures, own core shader, animated flipbook fire/smoke,
bloom, color grading, sounds, camera shake). **Install the mod on both client and server** (+ Fabric API).

| Cataclysm | What it does |
|---|---|
| Meteor | Glowing rock falls from space, crater, mushroom cloud, fire rain |
| Tsunami | One huge breaking wave that rolls toward you, flooding behind it |
| Hurricane | Giant storm with funnel, rain curtains, lightning, flying rock debris |
| Nuke | Falling bomb, flash, shockwave, mushroom cloud |
| Earthquake | Glowing fissures (molten texture), collapsing buildings, flying rocks |
| Meltdown | Reactor blast, plume, then a lasting radiation zone |
| Smite | A divine lightning beam hits the ground (purple sky) |
| Judgement | A golden pentagram charges, beams of light rise, holy blast |
| Volcano | Lava fountains, lava bombs, lava rivers, ash plume with volcanic lightning, lava lake in the crater |

## Cataclysm Wand
`/cataclysm wand`, Creative > Tools & Utilities, or craft it: nether star + 2 sticks (diagonal, star at the top right). Right-click to open the custom menu:
pick a power level (I-V), then click a cataclysm. STOP ALL and a block-damage toggle are at the bottom. Operators only (level 2).

## Commands (operators)
`/cataclysm <meteor|tsunami|hurricane|nuke|earthquake|meltdown|smite|judgement|volcano> [level 1-5] [x y z]`
`/cataclysm stop` | `/cataclysm destruction <true|false>` | `/cataclysm particles <true|false>` | `/cataclysm wand`
(`/catastrophe` still works as an alias.) Without coordinates the block you look at is used; the tsunami starts in front of you.

## Client settings (performance)
`config/cataclysm/config.properties` (created on first launch): `quality=low|medium|high`, `shake`, `flashes`, `letterbox`, `bloom`.
Lower the quality if your FPS drops during level IV-V disasters.

## Your own textures
On every launch the mod writes all its generated textures to `config/cataclysm/textures/_generated/`.
Copy a PNG one folder up (`config/cataclysm/textures/`) and edit it: it replaces the generated one, no rebuild needed.
Names: `firea`/`smokea` (4x4 atlas = 16 frames), `glow`, `beam`, `ring`, `rays`, `wave`, `storm`, `cloudt`, `penta`, `lava`, `rock`, `vig`.
(You can also bake PNGs into the jar under `assets/catastrophes/textures/fx/`.)

## Build
GitHub Actions with JDK 25 (see workflow) or `./gradlew build`. Use the jar without `-sources`.
