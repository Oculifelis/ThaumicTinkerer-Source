# Thaumaturgic Tinkerer for Minecraft 1.21.1

Same mod id (thaumaturgictinkerer), version (1.0.0) and features as the 26.1.2 build at the repo root. NeoForge 21.1.259,
Thaumaturge 1.21.1 1.1.0, Curios 9.5.1, lithostitched 1.8.1. JEI 19.64 support kept.

Same features. Nothing cut. What works differently underneath:
- Recipes use the 1.21.1 ingredient format (`"type"` key for custom ingredients).
- Item models are plain `models/item` files with overrides; item properties registered in `client/ItemSwitches` read the
  same data components the 26.1.2 `items/` definitions read.
- Ichorcloth armor textures sit at `textures/models/armor/*_layer_1/2.png`.
- The Bedrock Dimension uses the 1.21.1 dimension type and biome fields (fixed night, nether-style fog).
- Displays, transvectors and the warp gate drop their contents from `onRemove`.
- Old Thaumaturge `IPlayerKnowledge` calls use the 1.21.1 `PlayerKnowledge` names; save data goes through small
  `compat/ValueInput` and `ValueOutput` helpers over NBT.

Thaumaturge jar: put `thaumaturge-1.21.1-NeoForge-1.1.0.jar` in `libs/` (not committed).
- Data under src/main/resources is a converted copy of the root's data files. Carry data changes over by hand.
