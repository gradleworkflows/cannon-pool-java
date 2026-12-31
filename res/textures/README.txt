Put CC0 texture maps here (color/albedo JPG or PNG, tileable, 1K is enough):
  wood/   name the file after the wood: oak_1.jpg, mahogany.jpg, walnut.jpg, pine.jpg, elm.jpg, teak.jpg, ebony.jpg (grain should run left to right)
  metal/  brass_1.jpg, iron_1.jpg, bronze.jpg
  cloth/  canvas.jpg, wool.jpg, linen.jpg
  leather/ leather_1.jpg
Any number of files per name (oak_1, oak_2...): one is picked per piece. Then run: python3 tools/make_furniture2.py && python3 tools/make_furniture3.py

Folders: tiles (floor and wall tiles), ground (sand, soil, leaves, lava, clay, rock, grass), ice (cold lands), stone (marbles), moss (real moss), wood (main woods, used by the furniture tools), wood_other (floors, painted, checker, herringbone... kept for later), metal (iron, steel, copper, brass, gold, rust, plates), screws (slotted heads + the full sheet), cloth, leather, rush, other (books).
Only file names starting with the species/kind names the tools look for (oak, pine, walnut, mahogany, elm, ebony, weathered, plank, iron, brass, gold, wool, linen, canvas, leather, rush, cane) are used automatically.
