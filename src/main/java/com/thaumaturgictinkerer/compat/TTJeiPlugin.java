package com.thaumaturgictinkerer.compat;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaCrystalAccess;
import com.thaumaturgictinkerer.TTDataMaps;
import com.thaumaturgictinkerer.TTKRegistry;
import com.thaumaturgictinkerer.ThaumaturgicTinkerer;
import com.thaumaturgictinkerer.crops.CropGenes;
import com.thaumaturgictinkerer.crops.InfusedSeedsItem;
import com.thaumaturgictinkerer.summon.MobAspectItem;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.placement.HorizontalAlignment;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

/**
 * JEI: categories for the three data-map "recipes" (imbued fire transmutations, infused crop harvests, soul summoning)
 * and information pages for the items that come from an in-world mechanic. Arcane, crucible and infusion recipes are
 * Thaumaturge's own types, which its plugin shows. The data maps are synced, so this also works on servers. Loaded
 * only with JEI.
 */
@JeiPlugin
public final class TTJeiPlugin implements IModPlugin {
    public record FireTransmutation(Block from, String fire, Block into) {}

    public record CropHarvest(ItemStack seeds, List<ItemStack> loot, List<Integer> weights) {}

    public record SoulSummoning(EntityType<?> entity, List<Item> aspects) {}

    static final RecipeType<FireTransmutation> IMBUED_FIRE = RecipeType.create(ThaumaturgicTinkerer.MODID, "imbued_fire", FireTransmutation.class);
    static final RecipeType<CropHarvest> INFUSED_CROP = RecipeType.create(ThaumaturgicTinkerer.MODID, "infused_crop", CropHarvest.class);
    static final RecipeType<SoulSummoning> SOUL_SUMMONING = RecipeType.create(ThaumaturgicTinkerer.MODID, "soul_summoning", SoulSummoning.class);

    private static final String[] INFO = {"shard_nether", "shard_end", "reinforced_phial_nether", "reinforced_phial_end",
            "portal_nether_cut", "portal_end_cut", "bedrock_raw", "blood_sword", "summon_tablet", "infused_seeds", "soul_mould"};

    @Override
    public ResourceLocation getPluginUid() {
        return ThaumaturgicTinkerer.id("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new FireCategory(gui), new CropCategory(gui), new SummonCategory(gui));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        TTKRegistry.FIRE_ITEMS.values().forEach(fire -> registration.addRecipeCatalyst(fire.get(), IMBUED_FIRE));
        registration.addRecipeCatalyst(TTKRegistry.INFUSED_SEEDS.get(), INFUSED_CROP);
        registration.addRecipeCatalysts(SOUL_SUMMONING, TTKRegistry.SUMMON.get(), TTKRegistry.BLOOD_SWORD.get());
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        List<FireTransmutation> fires = new ArrayList<>();
        BuiltInRegistries.BLOCK.getDataMap(TTDataMaps.FIRE_TRANSMUTATION).forEach((key, table) ->
                BuiltInRegistries.BLOCK.getOptional(key).ifPresent(from -> table.forEach((fire, into) -> {
                    if (from.asItem() != Items.AIR && into.asItem() != Items.AIR && TTKRegistry.FIRE_ITEMS.containsKey(fire)) {
                        fires.add(new FireTransmutation(from, fire, into));
                    }
                })));
        registration.addRecipes(IMBUED_FIRE, fires);

        List<CropHarvest> crops = new ArrayList<>();
        var level = Minecraft.getInstance().level;
        if (level != null) {
            level.registryAccess().lookupOrThrow(IAspect.REGISTRY_KEY).listElements().forEach(aspect -> {
                List<TTDataMaps.CropLoot> loot = aspect.getData(TTDataMaps.CROP_LOOT);
                if (loot != null && !loot.isEmpty()) {
                    crops.add(harvest(level, aspect, loot));
                }
            });
        }
        registration.addRecipes(INFUSED_CROP, crops);

        List<SoulSummoning> souls = new ArrayList<>();
        BuiltInRegistries.ENTITY_TYPE.getDataMap(TTDataMaps.MOB_ASPECTS).forEach((key, kinds) ->
                BuiltInRegistries.ENTITY_TYPE.getOptional(key).ifPresent(type -> {
                    if (kinds.stream().allMatch(TTJeiPlugin::knownKind)) {
                        souls.add(new SoulSummoning(type, kinds.stream()
                                .map(kind -> TTKRegistry.mobAspect(kind, MobAspectItem.Grade.PLAIN)).toList()));
                    }
                }));
        registration.addRecipes(SOUL_SUMMONING, souls);

        for (String name : INFO) {
            BuiltInRegistries.ITEM.getOptional(ThaumaturgicTinkerer.id(name)).ifPresent(item ->
                    registration.addIngredientInfo(item, Component.translatable("jei.thaumaturgictinkerer.info." + name)));
        }
    }

    private static boolean knownKind(String kind) {
        return TTKRegistry.MOB_ASPECTS.containsKey(kind + "/" + MobAspectItem.Grade.PLAIN);
    }

    private static CropHarvest harvest(net.minecraft.world.level.Level level, Holder.Reference<IAspect> aspect,
                                       List<TTDataMaps.CropLoot> loot) {
        ItemStack seeds = InfusedSeedsItem.write(new ItemStack(TTKRegistry.INFUSED_SEEDS.get()), aspect.key().location(), Map.of());
        List<ItemStack> stacks = new ArrayList<>();
        List<Integer> weights = new ArrayList<>();
        for (TTDataMaps.CropLoot entry : loot) {
            ItemStack stack = entry.crystalAspect().isPresent()
                    ? CropGenes.aspect(level, entry.crystalAspect().get())
                            .map(a -> EssentiaCrystalAccess.create(a, entry.count())).orElse(ItemStack.EMPTY)
                    : new ItemStack(entry.item(), entry.count());
            if (!stack.isEmpty()) {
                stacks.add(stack);
                weights.add(entry.weight());
            }
        }
        return new CropHarvest(seeds, stacks, weights);
    }

    /** The spawn egg for a creature, if it has one under the usual {@code <id>_spawn_egg} name. */
    private static ItemStack egg(EntityType<?> type) {
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        return BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath(id.getNamespace(), id.getPath() + "_spawn_egg"))
                .map(ItemStack::new).orElse(ItemStack.EMPTY);
    }

    private static final class FireCategory extends AbstractRecipeCategory<FireTransmutation> {
        FireCategory(IGuiHelper gui) {
            super(IMBUED_FIRE, Component.translatable("jei.thaumaturgictinkerer.imbued_fire"),
                    gui.createDrawableItemLike(TTKRegistry.FIRE_ITEMS.get("ignis").get()), 120, 26);
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, FireTransmutation recipe, IFocusGroup focuses) {
            builder.addInputSlot(4, 5).setStandardSlotBackground().addItemStack(new ItemStack(recipe.from()));
            builder.addSlot(RecipeIngredientRole.CATALYST, 34, 5).addItemStack(new ItemStack(TTKRegistry.FIRE_ITEMS.get(recipe.fire()).get()));
            builder.addOutputSlot(98, 5).setOutputSlotBackground().addItemStack(new ItemStack(recipe.into()));
        }

        @Override
        public void createRecipeExtras(IRecipeExtrasBuilder builder, FireTransmutation recipe, IFocusGroup focuses) {
            builder.addRecipeArrowWidget().setPosition(62, 5);
        }
    }

    private static final class CropCategory extends AbstractRecipeCategory<CropHarvest> {
        CropCategory(IGuiHelper gui) {
            super(INFUSED_CROP, Component.translatable("jei.thaumaturgictinkerer.infused_crop"),
                    gui.createDrawableItemLike(TTKRegistry.INFUSED_SEEDS.get()), 150, 40);
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, CropHarvest recipe, IFocusGroup focuses) {
            builder.addInputSlot(4, 5).setStandardSlotBackground().addItemStack(recipe.seeds());
            int total = recipe.weights().stream().mapToInt(Integer::intValue).sum();
            for (int i = 0; i < recipe.loot().size() && i < 5; i++) {
                int percent = Math.round(100f * recipe.weights().get(i) / Math.max(1, total));
                builder.addOutputSlot(56 + i * 18, 5).setOutputSlotBackground().addItemStack(recipe.loot().get(i))
                        .addRichTooltipCallback((view, tooltip) ->
                                tooltip.add(Component.translatable("jei.thaumaturgictinkerer.weight", percent + "%")));
            }
        }

        @Override
        public void createRecipeExtras(IRecipeExtrasBuilder builder, CropHarvest recipe, IFocusGroup focuses) {
            builder.addRecipeArrowWidget().setPosition(26, 5);
        }
    }

    private static final class SummonCategory extends AbstractRecipeCategory<SoulSummoning> {
        SummonCategory(IGuiHelper gui) {
            super(SOUL_SUMMONING, Component.translatable("jei.thaumaturgictinkerer.soul_summoning"),
                    gui.createDrawableItemLike(TTKRegistry.SUMMON.get()), 140, 40);
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, SoulSummoning recipe, IFocusGroup focuses) {
            for (int i = 0; i < recipe.aspects().size(); i++) {
                builder.addInputSlot(4 + i * 18, 5).setStandardSlotBackground().addItemStack(new ItemStack(recipe.aspects().get(i)));
            }
            ItemStack egg = egg(recipe.entity());
            if (!egg.isEmpty()) {
                builder.addOutputSlot(118, 5).setOutputSlotBackground().addItemStack(egg);
            }
        }

        @Override
        public void createRecipeExtras(IRecipeExtrasBuilder builder, SoulSummoning recipe, IFocusGroup focuses) {
            builder.addRecipeArrowWidget().setPosition(86, 5);
            builder.addText(recipe.entity().getDescription(), 140, 10).setPosition(0, 28).setColor(0xFF404040)
                    .setTextAlignment(HorizontalAlignment.CENTER);
        }
    }
}
