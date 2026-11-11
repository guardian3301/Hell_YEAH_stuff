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
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

import java.util.Set;

/**
 * Модель «нательной» тактической кобуры — рисуется как броня, но на другом
 * удалении от тела.
 *
 * <p>Тело игрока рисуется в несколько слоёв, каждый следующий чуть дальше от
 * центра: сама модель ({@code 0}), второй слой скина — куртка/штанины
 * ({@link HumanoidModel#OVERLAY_SCALE}, {@code 0.25}), затем броня
 * ({@code 1.0}). Кобура встаёт между скином и бронёй — {@link #OFFSET}
 * ({@code 0.53}), поэтому порядок получается ровно таким:
 * <b>тело → второй слой → кобура → броня</b>. Броня при этом перекрывает
 * кобуру там, где у неё есть пиксели, а в прорезях кобура видна.
 *
 * <p>Модель — одна замкнутая полоса вокруг торса, на ноги ничего не
 * надевается. Полоса — нижняя часть туловища с тремя дополнительными
 * пикселями вниз и одним снятым сверху: {@code y 9..15} при торсе
 * {@code y 0..12}, то есть нижние три пикселя свисают на бёдра. Куб
 * {@code 8×6×4}, видимы только боковые грани ({@link #SIDES}): верх и низ
 * полосы не нужен и без того упирается в тело.
 *
 * <p><b>Почему раздувание — это scale, а не CubeDeformation.</b> UV куба
 * считается от его размеров: боковой ряд занимает {@code depth + width +
 * depth + width} пикселей. Раздутый куб дал бы ряд {@code 28.2} пикселя вместо
 * {@code 24} — кольцо не замыкалось бы, арты уезжали на соседние грани и
 * заворачивались по вертикали. Поэтому куб держится точных размеров (UV ложится
 * пиксель в пиксель), а отдаление от тела даёт покомпонентный {@code scale}
 * дочерней части с пивотом в центре полосы — он растягивает только геометрию,
 * развёртка остаётся на месте (как у ванильной брони).
 *
 * <p><b>Развёртка.</b> Текстура {@code tactical_holster_layer_1.png} — лист
 * {@code 24×6}, весь лист и есть развёртка полосы. Раскладка граней —
 * ванильная, порядок бокового ряда {@code [WEST][NORTH][EAST][SOUTH]}, каждый
 * пиксель текстуры ложится в пиксель модели без растяжения: WEST
 * {@code x 0..3}, NORTH {@code 4..11}, EAST {@code 12..15}, SOUTH
 * {@code 16..23}.
 *
 * <p>Стандартный куб кладёт боковой ряд на {@code v + depth}, поэтому, чтобы
 * ряд начался ровно с {@code v 0} шестипиксельного листа, {@code texOffs}
 * сдвинут на {@code -4}: {@code texOffs(0, -4)}. Отрицательный ряд — это
 * верх/низ куба, а они не входят в {@link #SIDES} и никогда не рисуются.
 */
public class HolsterArmorModel<T extends LivingEntity> extends HumanoidModel<T> {

    /** Удаление от тела в пикселях модели: между вторым слоем (0.25) и бронёй (1.0). */
    public static final float OFFSET = 0.53F;

    /** Слой модели — регистрируется в {@code ClientSetup#onRegisterLayerDefinitions}. */
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(HellYeahStuffMod.MODID, "tactical_holster"), "main");

    /** Высота полосы в пикселях текстуры: весь лист 24×6 занят ею. */
    private static final int BAND_HEIGHT = 6;

    /** Видимы только боковые грани: верх и низ полосы упираются в тело. */
    private static final Set<Direction> SIDES = Set.of(
            Direction.WEST, Direction.NORTH, Direction.EAST, Direction.SOUTH);

    public HolsterArmorModel(ModelPart root) {
        super(root);
        applyOffset(this.body.getChild("belt"));
    }

    /**
     * Растягивает полосу на {@link #OFFSET} от тела: масштаб по каждой оси
     * равен {@code (half + OFFSET) / half} для её полуширины. Пивот части стоит
     * в центре полосы, так что масштаб раздвигает все грани наружу одинаково —
     * ровно как {@code CubeDeformation}, только без искажения UV.
     */
    private static void applyOffset(ModelPart band) {
        band.xScale = (4.0F + OFFSET) / 4.0F;
        band.yScale = (BAND_HEIGHT / 2.0F + OFFSET) / (BAND_HEIGHT / 2.0F);
        band.zScale = (2.0F + OFFSET) / 2.0F;
    }

    /**
     * Собирает модель: полный ванильный скелет {@link HumanoidModel#createMesh}
     * (пивоты и поза нужны слою как у брони), но {@code body} — пустая
     * часть-контейнер с одной дочерней полосой. Остальные части остаются
     * ванильными — в {@link HolsterArmorLayer} они скрыты.
     */
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        // Пояс: пивот в центре полосы (торс y 0..12, полоса y 9..15), куб вокруг него.
        // Имя контейнера — ванильное, snake_case: иначе addOrReplaceChild создаст
        // новую часть рядом со старой, а поле body останется на ванильной.
        mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO)
                .addOrReplaceChild("belt", CubeListBuilder.create()
                                .texOffs(0, -4)
                                .addBox(-4.0F, -BAND_HEIGHT / 2.0F, -2.0F,
                                        8.0F, BAND_HEIGHT, 4.0F, SIDES),
                        PartPose.offset(0.0F, 12.0F, 0.0F));
        return LayerDefinition.create(mesh, 24, BAND_HEIGHT);
    }
}
