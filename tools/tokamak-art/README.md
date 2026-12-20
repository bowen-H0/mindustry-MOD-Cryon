# Tokamak 64px artwork

The atlas `tokamak64-atlas.png` was produced with the built-in imagegen tool.
It is retained as a source asset, outside the game sprite tree.

Prompt specification: a 4×4 equal-cell sprite atlas with transparent backgrounds,
flat top-down Mindustry industrial pixel graphics, restrained blue-grey steel,
copper coils, pale cyan TF accents, violet electrical devices and orange divertor.
Row 1: vacuum, TF and divertor upper shells with transparent observation windows,
then a right-facing connection arm. Row 2: PF coil, CS solenoid, right-facing fuel
injector and right-facing RF heater. Row 3: three dark chamber bottom plates and
a generic foundation. Row 4: four white irregular hollow plasma rings. No labels,
perspective, painterly shading or filled glowing discs. The three existing
deuterium reactor top, bottom and plasma-0 textures were supplied as references.

`../prepare_tokamak64_layers.py` crops the atlas to 64×64 sprites, removes
translucent background residue, opens the observation windows and saves separate
`-top`, `-bottom`, arm and `-full` icon files. It only creates missing files.
The generated plasma masks were discarded in favor of exact 64px copies of the
four original deuterium reactor masks. All original reference files are retained.

Runtime draw order: bottom → shared-port channel floor → liquid tint → continuous
plasma ribbon → top with actual connection apertures. Ribbon position follows the
channel centerline; brightness and temperature come from local simulation cells.
Boundary interpolation matches on both sides. There are no independent per-cell
rings. The older generated art and ring masks are retained unchanged.
