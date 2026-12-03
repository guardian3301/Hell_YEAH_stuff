package com.example.hell_yeah_stuff.client;

import com.example.hell_yeah_stuff.config.HolsterItemConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Слой тактической кобуры: убранный в кобуру предмет висит на правом бедре игрока.
 *
 * <p>Предмет рисуется тем же путём, что и ванильный предмет во вторичной руке
 * (см. {@code ItemInHandLayer#renderArmWithItem}): контекст
 * {@link ItemDisplayContext#THIRD_PERSON_LEFT_HAND} и флаг «левая рука». Поэтому
 * масштаб, наклон и смена модели (заряженный арбалет, натянутый лук) берутся из
 * display-трансформов самого предмета, а не подбираются здесь, и предметы со своими
 * {@code thirdperson_lefthand} (арбалеты мода) выглядят как в руке.
 *
 * <p><b>Поза предмета целиком в JSON-конфиге</b>
 * ({@code config/hell_yeah_stuff/holster_items.json}): позиция и повороты
 * задаются вместе одним объектом, по категориям ({@code categories}) и по
 * отдельным предметам ({@code item_presets}).
 * Ванильная база {@code X(-90)} / {@code Y(180)} вписана в углы категорий, поэтому
 * отдельных глобальных поправок нет: правка меча не сдвигает арбалет.
 *
 * <p>Порядок поворотов: курс (Y) → тангаж (X) → крен (Z).
 * Курс разворачивает предмет вокруг вертикали тела (переворот «вверх ногами»
 * или поперёк бедра), крен наклоняет его к игроку.
 *
 * <p>Якорь задан в системе координат модели тела ({@code PlayerModel#body},
 * точка крепления — плечи, {@code y = 0}):
 * <ul>
 *   <li>{@code +X} — влево игрока (правая сторона — минус по X),</li>
 *   <li>{@code +Y} — вниз (таз на {@code 0.75}, бедро ниже),</li>
 *   <li>{@code +Z} — назад (как у ванильного плаща: {@code z = +0.125} за спиной),</li>
 *   <li>единица — блок (16 пикселей модели).</li>
 * </ul>
 * Все числа собраны в константах ниже — подгонять внешний вид надо здесь.
 */
public class HolsterRenderLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    /** Контекст отрисовки вторичной руки — как у ванильного offhand-предмета. */
    private static final ItemDisplayContext OFFHAND_CONTEXT = ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
    /** Ванильное зеркало display-трансформа: {@code true} для левой (вторичной) руки. */
    private static final boolean OFFHAND_MIRROR = true;

    // Правое бедро. Нога-куб занимает X от -0.244 до 0.006 (пивот -1.9 px, ширина 4 px).
    // Поза (позиция + поворот) целиком в JSON-конфиге:
    // config/hell_yeah_stuff/holster_items.json (/reload перечитывает).

    /**
     * Множитель к масштабу из display-трансформа предмета.
     * Итоговый масштаб = масштаб предмета × {@code SCALE} (0.9), то есть
     * {@code item/generated} — 0.55 × 0.9 ≈ 0.50,
     * {@code item/handheld} — 0.85 × 0.9 ≈ 0.77,
     * арбалеты мода — 0.9 × 0.9 ≈ 0.81 из их собственного {@code thirdperson_lefthand}.
     */
    private static final float SCALE = 0.9F;

    static ItemDisplayContext handContextFor(AbstractClientPlayer wearer) {
        Minecraft client = Minecraft.getInstance();
        return client.getCameraEntity() == wearer && client.options.getCameraType().isFirstPerson()
                ? ItemDisplayContext.FIRST_PERSON_LEFT_HAND : OFFHAND_CONTEXT;
    }

    public HolsterRenderLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                       AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        ItemStack holstered = ClientHolsterData.get(player.getUUID());
        if (holstered.isEmpty()) return;
        // Тапангу рисует свой слой: у неё отдельная текстура кобуры и своя
        // физика (см. TapangaHolsterLayer). Иначе предмет нарисовался бы дважды.
        if (holstered.getItem() instanceof com.example.hell_yeah_stuff.item.MalachiteTapangaItem) {
            return;
        }
        // При надетой накидке предметы на кобуре не рисуются — в обоих
        // состояниях (обычном и призраке).
        if (StealthCloakHandler.isCloaked(player)) return;
        // Призрак не скрывает убранный предмет — он был бы полупрозрачным.
        if (player.isInvisible() && !StealthCloakHandler.isGhost(player)) return;

        poseStack.pushPose();
        // Якорь к телу: поворачивается вместе с корпусом и наклоняется при приседе.
        this.getParentModel().body.translateAndRotate(poseStack);
        // Поза целиком из JSON-конфига holster_items.json: предмет
        // (item_presets) → категория (categories) → встроенные значения;
        // оси тела модели, позиция и повороты в одной записи.
        float[] pose = HolsterItemConfig.poseFor(holstered);
        poseStack.translate(pose[0], pose[1], pose[2]);
        poseStack.mulPose(Axis.YP.rotationDegrees(pose[3]));
        poseStack.mulPose(Axis.XP.rotationDegrees(pose[4]));
        poseStack.mulPose(Axis.ZP.rotationDegrees(pose[5]));
        ItemDisplayContext context = OFFHAND_CONTEXT;
        if (HolsterItemConfig.isLargeItem(holstered)) {
            context = handContextFor(player);
        } else {
            poseStack.scale(SCALE, SCALE, SCALE);
        }
        // Владелец передаётся как сущность, чтобы предикаты моделей
        // (заряд арбалета, натяжение лука) считались по нему, как у предмета в руке.
        // Seed считается так же, как в ItemInHandRenderer#renderItem.
        Minecraft.getInstance().getItemRenderer().renderStatic(
                player,
                holstered,
                context,
                OFFHAND_MIRROR,
                poseStack,
                buffer,
                player.level(),
                packedLight,
                OverlayTexture.NO_OVERLAY,
                player.getId() + context.ordinal());
        poseStack.popPose();
    }
}
