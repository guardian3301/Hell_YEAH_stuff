package com.example.hell_yeah_stuff.event;

import com.example.hell_yeah_stuff.HellYeahStuffMod;
import com.example.hell_yeah_stuff.registry.ModEnchantments;
import com.example.hell_yeah_stuff.registry.ModItems;
import com.example.hell_yeah_stuff.registry.ModMobEffects;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Бэкстеб «Кинжала в спину».
 *
 * <p>Удар считается ударом в спину, когда горизонтальные взгляды атакующего
 * и цели смотрят в одну сторону: {@code dot(look_a, look_t) > 0.5}. Множитель:
 * ×3, в приседании ×3.5, плюс 0.5 за каждый уровень зачарования «Тень».
 * С «Кровотечением» после удара накладывается эффект — 1 урон/сек,
 * длительность 3/5/7 секунд по уровню.
 */
@EventBusSubscriber(modid = HellYeahStuffMod.MODID)
public final class BackstabHandler {

    /** Порог «удар в спину»: скалярное произведение горизонтальных взглядов. */
    private static final double BEHIND_DOT = 0.5D;
    /** Множитель бэкстеба. */
    private static final float BACKSTAB_MULT = 3.0F;
    /** Множитель бэкстеба в приседании. */
    private static final float SNEAK_MULT = 3.5F;
    /** Прибавка множителя за уровень «Тени». */
    private static final float SHADOW_BONUS_PER_LEVEL = 0.5F;

    @SubscribeEvent
    static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker)) return;
        ItemStack stack = attacker.getMainHandItem();
        if (!stack.is(ModItems.BACKSTAB_DAGGER.get())) return;

        LivingEntity target = event.getEntity();
        if (target == attacker || target.isSpectator()) return;

        Vec3 attackerLook = horizontal(attacker.getLookAngle());
        Vec3 targetLook = horizontal(target.getLookAngle());
        if (attackerLook.dot(targetLook) <= BEHIND_DOT) return;

        int shadow = ModEnchantments.level(stack, ModEnchantments.SNEAKY_STRIKE);
        float mult = (attacker.isCrouching() ? SNEAK_MULT : BACKSTAB_MULT)
                + SHADOW_BONUS_PER_LEVEL * shadow;
        event.setAmount(event.getAmount() * mult);

        // Частицы крита и звук успешного удара в спину.
        if (attacker.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.CRIT,
                    target.getX(),
                    target.getY() + target.getBbHeight() * 0.5D,
                    target.getZ(),
                    10, 0.2D, 0.2D, 0.2D, 0.15D);
        }
        attacker.level().playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.0F, 1.0F);

        int bleeding = ModEnchantments.level(stack, ModEnchantments.JAGGED_STRIKE);
        if (bleeding > 0) {
            int duration = bleeding == 1 ? 60 : bleeding == 2 ? 100 : 140; // 3/5/7 сек
            target.addEffect(new MobEffectInstance(ModMobEffects.BLEEDING, duration, 0));
        }
    }

    /** Горизонтальная нормированная проекция взгляда. */
    private static Vec3 horizontal(Vec3 look) {
        Vec3 h = new Vec3(look.x, 0.0D, look.z);
        return h.lengthSqr() < 1.0E-4D ? Vec3.ZERO : h.normalize();
    }

    private BackstabHandler() {}
}
