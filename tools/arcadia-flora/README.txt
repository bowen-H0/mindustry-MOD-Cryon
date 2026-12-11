Arcadia flora
=============

These 36 sprite files are edited derivatives of local images selected from
/home/h/桌面/sprites/blocks. No AI image generator was used. sources.json and wall-sources.json record
both the original source SHA-256 and each edited output SHA-256.

prepare_arcadia_flora_sprites.py maps the original painted shade bands to an
explicit palette, preserves the source silhouette, and adds authored pixel
veins, folded laminae, cup rims and waxy tips. It refuses existing output files.
--refresh-created only refreshes outputs whose hashes still match this script's
manifest, so subsequent hand-drawn edits are protected.

The main vegetation shade is #438d7a, shared with ArcadiaEnvironment.vegetation
and the star-map lowland palette. The mission is named Tealshade Riverside (青荫河畔) to match that foliage.
Deep blue-green underlayers, pale wax-like surfaces and muted violet nodes are
fictional ecological motifs inspired by photoprotection under strong light;
they are not a claim that a blue supergiant uniquely determines foliage color.
Reference: NASA GISS, The Full Palette of Photosynthesis
https://www.giss.nasa.gov/research/features/201311_kiang/

Five floors: verdant carpet, blueveil moss, waxleaf mat, violet rootbed, river felt.
Six plants: fan frond, cupcrown, ribbon shrub, foldcrown tree, waxbranch tree,
mirror rosette. All are available as editor environment content. They are not
automatically scattered onto existing maps.

The Tealshade Riverside sector is registered on Arcadia's grid at sector 1,
beside the inland river on the star-map surface. No mission map is generated.
To supply the authored map, use:
  maps/cryon-arcadia/arcadia-verdant-riverside.msav
It will be picked up when the mod next loads. Until then, the registered
campaign site, research node and editor content remain inspectable.

Three continuous StaticWall types: dense foliage wall, blueveil plant wall, violet
root wall. Each has two ordinary variants plus a larger joined-cluster sprite,
adapted from local shrubs/spore-wall/dirt-wall images. Newly painted veins and
branch details use approximately 6 original-resolution pixels in width. The
fine borrowed waxbranch network is thickened to match. Source files stay intact.
