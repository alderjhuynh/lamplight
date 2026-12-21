package com.aura.lamplight.ambrosia.cookinganims.delight;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

public final class CuttingBoardRecipe implements Recipe<SingleRecipeInput> {
    private final Ingredient input;
    private final Ingredient tool;
    private final List<Result> results;
    private PlacementInfo placement;

    public CuttingBoardRecipe(Ingredient input, Ingredient tool, List<Result> results) {
        this.input = input;
        this.tool = tool;
        this.results = results;
    }

    public record Result(ItemStackTemplate item, float chance) {
        static final Codec<Result> CODEC = RecordCodecBuilder.<Result>create(i -> i.group(
                ItemStackTemplate.CODEC.fieldOf("item").forGetter(Result::item),
                Codec.floatRange(0.0F, 1.0F).optionalFieldOf("chance", 1.0F).forGetter(Result::chance)
        ).apply(i, Result::new));
        static final StreamCodec<RegistryFriendlyByteBuf, Result> STREAM_CODEC = StreamCodec.composite(
                ItemStackTemplate.STREAM_CODEC, Result::item, ByteBufCodecs.FLOAT, Result::chance, Result::new);
    }

    private static final MapCodec<CuttingBoardRecipe> MAP_CODEC = RecordCodecBuilder.<CuttingBoardRecipe>mapCodec(i -> i.group(
            Ingredient.CODEC.fieldOf("ingredient").forGetter(CuttingBoardRecipe::getInput),
            Ingredient.CODEC.fieldOf("tool").forGetter(CuttingBoardRecipe::getTool),
            Result.CODEC.listOf(1, 4).fieldOf("results").forGetter(r -> r.results)
    ).apply(i, CuttingBoardRecipe::new));

    private static final StreamCodec<RegistryFriendlyByteBuf, CuttingBoardRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, CuttingBoardRecipe::getInput,
            Ingredient.CONTENTS_STREAM_CODEC, CuttingBoardRecipe::getTool,
            Result.STREAM_CODEC.apply(ByteBufCodecs.list()), r -> r.results,
            CuttingBoardRecipe::new);

    public static final RecipeSerializer<CuttingBoardRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    public Ingredient getInput() {
        return this.input;
    }

    public Ingredient getTool() {
        return this.tool;
    }

    public List<ItemStackTemplate> getResults() {
        return this.results.stream().map(Result::item).toList();
    }

    public List<ItemStack> roll(RandomSource random, int fortune) {
        List<ItemStack> rolled = new ArrayList<>();
        for (Result result : this.results) {
            ItemStack stack = result.item().create();
            float chance = result.chance() + fortune * 0.1F;
            int count = 0;
            for (int n = 0; n < stack.getCount(); n++) {
                if (random.nextFloat() < chance) {
                    count++;
                }
            }
            if (count > 0) {
                rolled.add(stack.copyWithCount(count));
            }
        }
        return rolled;
    }

    @Override
    public boolean matches(SingleRecipeInput in, Level level) {
        return this.input.test(in.item());
    }

    @Override
    public ItemStack assemble(SingleRecipeInput in) {
        return this.results.get(0).item().create();
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public boolean showNotification() {
        return false;
    }

    @Override
    public String group() {
        return "";
    }

    @Override
    public RecipeSerializer<CuttingBoardRecipe> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public RecipeType<CuttingBoardRecipe> getType() {
        return ModRecipeTypes.CUTTING;
    }

    @Override
    public PlacementInfo placementInfo() {
        if (this.placement == null) {
            this.placement = PlacementInfo.create(this.input);
        }
        return this.placement;
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        return RecipeBookCategories.CRAFTING_MISC;
    }
}
