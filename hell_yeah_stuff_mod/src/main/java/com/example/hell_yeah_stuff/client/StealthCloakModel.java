package com.example.hell_yeah_stuff.client;

import com.example.hell_yeah_stuff.HellYeahStuffMod;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

/**
 * Модель скрытной накидки — ванильный скелет игрока, раздутый на
 * {@link #OFFSET_BODY} (торс, капюшон) и {@link #OFFSET_ARM} (рукава) пикселей
 * от тела.
 *
 * <p><b>Почему раздувание — это {@link CubeDeformation}, а не {@code scale}.</b>
 * {@code poseStack.scale} масштабирует модель от точки начала координат: все
 * части уезжают наружу пропорционально своему удалению от неё, поэтому накидка
 * «сползает» с тела и висит криво. {@code CubeDeformation} растит каждый куб
 * вокруг его собственного центра, пивоты и поза остаются ванильными — модель
 * просто становится толще на {@link #OFFSET_BODY} px. UV при этом не меняется
 * вовсе: {@code CubeDefinition.bake} передаёт {@code grow} отдельно от
 * {@code dimensions}, и раскладка считается по исходным размерам куба.
 *
 * <p><b>Порядок слоёв.</b> Тело {@code 0}, второй слой скина
 * {@code 0.25}, кобура {@code 0.53}, внешняя броня {@link #ARMOR_OFFSET},
 * накидка — на {@link #OFFSET_BODY} ({@code 1.03}) для торса и капюшона и на
 * {@link #OFFSET_ARM} ({@code 1.01}) для рукавов. Зазоры минимальные: грани
 * брони и накидки не совпадают (z-fighting невозможен), но накидка сидит по
 * броне, а не висит над ней. Рукавам зазор урезан сильнее, потому что
 * раздувание абсолютное и на узкой части заметнее: рукав {@code 4} px при
 * {@code 1.05} раздувался бы на {@code +52%}, тогда как торс {@code 8} px —
 * всего на {@code +26%}. Дробный шаг — как у кобуры ({@code 0.53}).
 *
 * <p><b>Свисающий пиксель.</b> Торс ванильно {@code 8×12×4}; здесь
 * {@code 8×13×4} — куб вытянут на 1 px вниз, поэтому подол накидки на пиксель
 * длиннее торса. В развёртке это последняя строка бокового ряда
 * ({@code v = 32}, {@code u 16..40}), см. {@link #createLayer()}.
 *
 * <p><b>Развёртка — лист {@code 64×64}.</b> Боковой ряд куба занимает
 * {@code depth + height} строк, у торса это {@code 4 + 13 = 17}: при
 * {@code texOffs(16, 16)} ряд идёт {@code v 20..33} и в лист высотой 32 уже не
 * влезает. Поэтому лист 64×64: строки {@code 0..33} заняты, ниже — свободное
 * место. Раскладка граней ванильная, порядок бокового ряда
 * {@code [WEST][NORTH][EAST][SOUTH]}:
 *
 * <pre>
 * голова (texOffs 0,0, куб 8×8×8, grow 1.03)
 *   низ    u  8..16  v  0..8      верх   u 16..24  v  0..8
 *   запад  u  0..8   v  8..16     север  u  8..16  v  8..16
 *   восток u 16..24  v  8..16     юг     u 24..32  v  8..16
 * торс (texOffs 16,16, куб 8×13×4, grow 1.03)
 *   низ    u 20..28  v 16..20     верх   u 28..36  v 16..20
 *   запад  u 16..20  v 20..33     север  u 20..28  v 20..33
 *   восток u 28..32  v 20..33     юг     u 32..40  v 20..33
 *   строка v 32 — свисающий пиксель подола
 * рукав (texOffs 40,16, куб 4×12×4, grow 0.52; левый — зеркальный)
 *   низ    u 44..48  v 16..20     верх   u 48..52  v 16..20
 *   запад  u 40..44  v 20..32     север  u 44..48  v 20..32
 *   восток u 48..52  v 20..32     юг     u 52..56  v 20..32
 * </pre>
 *
 * <p>Область шляпы ({@code u 32..64, v 0..16}) и ног ({@code u 0..24,
 * v 16..32}) не рисуется — в {@link StealthCloakCuriosRenderer} эти части
 * скрыты, поэтому их можно оставлять прозрачными (в ванильной раскладке они
 * ещё и частично перекрываются с торсом).
 */
public class StealthCloakModel<T extends LivingEntity> extends HumanoidModel<T> {

    /**
     * Раздувание внешней брони — ванильный {@code LayerDefinitions.OUTER_ARMOR_DEFORMATION}.
     * Накидка обязана быть снаружи него, иначе нагрудник её перекроет.
     */
    public static final float ARMOR_OFFSET = 1.0F;

    /**
     * Зазор торса и капюшона над бронёй, px. Минимальный, при котором грани
     * ещё не совпадают: {@code 0} дал бы z-fighting. Дробный шаг — как у кобуры
     * ({@link HolsterArmorModel#OFFSET} = {@code 0.53}).
     */
    public static final float GAP_BODY = 0.03F;

    /** Торс и капюшон под бронёй: {@code 1.0 + 0.03 = 1.03} px от тела. */
    public static final float OFFSET_BODY = ARMOR_OFFSET + GAP_BODY;

    /**
     * Раздувание рукавов: ширина {@code 4 + 2 * 0.52 = 5.04} px — растяжение
     * текстуры {@code 1.26×}, как у торса.
     *
     * <p>Раньше рукав был {@code 6.06} px (раздувание 1.03, в прилипку к
     * броне) и текстура растягивалась на {@code 1.52×} — рукав выглядел
     * раздутым. Теперь плечи брони скрываются миксином
     * ({@code HumanoidArmorLayerMixin}, см. {@code StealthCloakHandler}), и
     * рукаву достаточно перекрыть второй слой скина ({@code 4.5} px) с
     * зазором: {@code 0.52} против {@code 0.25} у скина.
     */
    public static final float OFFSET_ARM = 0.52F;

    /** Второй слой скина — ванильный {@code HumanoidModel.OVERLAY_SCALE}. */
    public static final float SKIN_OVERLAY = HumanoidModel.OVERLAY_SCALE;

    /** Нательная кобура: накидка на голом теле обязана быть снаружи неё. */
    public static final float HOLSTER_OFFSET = HolsterArmorModel.OFFSET;

    /** Зазор над вторым слоем скина и кобурой, px. */
    public static final float GAP_SKIN = 0.03F;

    /**
     * Торс без брони: поверх кобуры ({@code 0.53 + 0.03 = 0.56}). Кобура
     * занимает {@code y 9..15}, а накидка — {@code y 0..13}, поэтому их
     * пиксели пересекаются на поясе: ниже кобуры накидку опускать нельзя,
     * иначе ремень проткнёт плащ.
     */
    public static final float OFFSET_BARE_BODY = HOLSTER_OFFSET + GAP_SKIN;

    /**
     * Рукава без брони: поверх рукавов скина ({@code 0.25 + 0.03 = 0.28}).
     *
     * <p>Это и есть «тонкий» вариант: {@code 4 + 2 * 0.28 = 4.56} px против
     * {@code 6.02} px под бронёй — на четверть тоньше. Брони на руках нет,
     * поэтому держать рукав на удалении {@code 1.0} незачем.
     */
    public static final float OFFSET_BARE_ARM = SKIN_OVERLAY + GAP_SKIN;

    /** Высота торса: ванильные 12 px + 1 свисающий пиксель подола. */
    public static final int BODY_HEIGHT = 13;

    /** Лист развёртки: боковой ряд торса доходит до строки {@code v = 32}. */
    public static final int TEXTURE_WIDTH = 64;
    public static final int TEXTURE_HEIGHT = 64;

    /** Слой под бронёй — регистрируется в {@code ClientSetup#onRegisterLayerDefinitions}. */
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(HellYeahStuffMod.MODID, "stealth_cloak"), "main");

    /** Слой на голом теле: тоньше, потому что не нужно обходить броню. */
    public static final ModelLayerLocation LAYER_BARE = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(HellYeahStuffMod.MODID, "stealth_cloak_bare"), "main");

    public StealthCloakModel(ModelPart root) {
        super(root);
    }

    /**
     * Ванильный скелет с раздуванием по частям: торс и капюшон на
     * {@link #OFFSET_BODY}, рукава — на {@link #OFFSET_ARM}. Единственное
     * отличие от ванильной геометрии — торс вытянут до {@link #BODY_HEIGHT},
     * чтобы подол свисал на пиксель.
     *
     * <p>Замена идёт через {@code addOrReplaceChild}: имена частей ванильные
     * ({@code body}, {@code right_arm}, {@code left_arm}), иначе рядом
     * появились бы вторые части, а поля модели остались бы на старых.
     * Пивоты и размеры кубов — ванильные, поэтому UV ложится пиксель в
     * пиксель, а поза копируется как у брони.
     */
    public static LayerDefinition createLayer() {
        return build(OFFSET_BODY, OFFSET_ARM);
    }

    /**
     * То же самое, но для случая «брони на теле нет»: торс над кобурой
     * ({@link #OFFSET_BARE_BODY}), рукава над скином ({@link #OFFSET_BARE_ARM}).
     * Рукав выходит {@code 4.56} px вместо {@code 6.02} — заметно тоньше.
     */
    public static LayerDefinition createBareLayer() {
        return build(OFFSET_BARE_BODY, OFFSET_BARE_ARM);
    }

    /**
     * Собирает скелет с заданными раздуваниями торса и рукавов.
     *
     * <p>Голова и ноги остаются ванильными: их раздувание задаётся вызовом
     * {@code HumanoidModel.createMesh}, и для капюшона берётся тот же параметр,
     * что и для торса — они визуально одно целое.
     */
    private static LayerDefinition build(float bodyOffset, float armOffset) {
        CubeDeformation growBody = new CubeDeformation(bodyOffset);
        CubeDeformation growArm = new CubeDeformation(armOffset);
        MeshDefinition mesh = HumanoidModel.createMesh(growBody, 0.0F);

        mesh.getRoot().addOrReplaceChild("body",
                CubeListBuilder.create()
                        .texOffs(16, 16)
                        .addBox(-4.0F, 0.0F, -2.0F, 8.0F, BODY_HEIGHT, 4.0F, growBody),
                PartPose.ZERO);

        // Рукава — ванильные размеры и пивоты, раздувание своё (0.52).
        mesh.getRoot().addOrReplaceChild("right_arm",
                CubeListBuilder.create()
                        .texOffs(40, 16)
                        .addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, growArm),
                PartPose.offset(-5.0F, 2.0F, 0.0F));
        mesh.getRoot().addOrReplaceChild("left_arm",
                CubeListBuilder.create()
                        .texOffs(40, 16).mirror()
                        .addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, growArm),
                PartPose.offset(5.0F, 2.0F, 0.0F));

        return LayerDefinition.create(mesh, TEXTURE_WIDTH, TEXTURE_HEIGHT);
    }
}
