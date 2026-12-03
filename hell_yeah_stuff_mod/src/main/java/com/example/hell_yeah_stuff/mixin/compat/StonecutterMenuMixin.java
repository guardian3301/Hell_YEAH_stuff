package com.example.hell_yeah_stuff.mixin.compat;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Совместимость со сторонним модом <b>Item Blacklist</b>
 * ({@code github.pitbox46.itemblacklist}).
 *
 * <p>Проблема: {@code RecipeManagerMixin.onGetRecipes} подменяет возврат
 * {@code RecipeManager#getRecipesFor} на результат {@code stream().filter(...).toList()}.
 * {@code Stream.toList()} отдаёт <b>неизменяемый</b> список, а
 * {@link StonecutterMenu#setupRecipeList} начинается с
 * {@code this.recipes.clear()}. Первый вызов проходит (поле ещё
 * {@code Lists.newArrayList()}), второй — падает:
 * {@code UnsupportedOperationException} из
 * {@code ImmutableCollections$AbstractImmutableCollection.clear}.
 *
 * <p>Воспроизведение: положить в камнерез предмет, взять результат, не
 * забирая входной стак (вход остался) — второй {@code slotsChanged} роняет
 * игру при клике по слоту результата.
 *
 * <p>Здесь вызов {@code List.clear()} подменяется созданием нового
 * изменяемого списка: старый всё равно перезаписывается результатом
 * {@code getRecipesFor} либо остаётся пустым. Поведение ванильного камнереза
 * не меняется, если Item Blacklist не установлен.
 *
 * <p>Миксин помечен {@code require = 0}: если цель не найдена (другая
 * версия ванильного кода), он просто не применяется.
 */
@Mixin(StonecutterMenu.class)
public abstract class StonecutterMenuMixin {

    /** Список рецептов камнереза; перезаписывается в {@code setupRecipeList}. */
    @Shadow
    private List<RecipeHolder<StonecutterRecipe>> recipes;

    /**
     * Заменяет {@code this.recipes.clear()} на присваивание нового изменяемого
     * списка.
     *
     * @param list текущее содержимое поля {@code recipes} (может быть
     *             неизменяемым — поэтому {@code clear()} не вызывается)
     */
    @Redirect(
            method = "setupRecipeList",
            at = @At(value = "INVOKE", target = "Ljava/util/List;clear()V"),
            require = 0)
    private void hys$clearWithMutableList(List<RecipeHolder<StonecutterRecipe>> list) {
        this.recipes = new ArrayList<>();
    }
}
