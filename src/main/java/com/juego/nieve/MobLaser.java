package com.juego.nieve;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Monstruo que solo muere con los lentes laser. */
public class MobLaser extends Monster {
    private int quemadura;

    public MobLaser(EntityType<? extends MobLaser> tipo, Level level) {
        super(tipo, level);
    }

    public static AttributeSupplier.Builder atributos() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 64.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8.0F));
    }

    private int descanso;

    /** Persigue siempre al jugador mas cercano del juego, aunque este en creativo. */
    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide || !isAlive()) {
            return;
        }
        if (descanso > 0) {
            descanso--;
        }
        ServerPlayer presa = null;
        for (var jugador : level().players()) {
            if (jugador instanceof ServerPlayer p && p.isAlive() && !p.isSpectator() && JuegoLaser.cazable(p)
                    && (presa == null || distanceToSqr(p) < distanceToSqr(presa))) {
                presa = p;
            }
        }
        if (presa == null) {
            return;
        }
        getLookControl().setLookAt(presa, 30.0F, 30.0F);
        if (tickCount % 10 == 0 || getNavigation().isDone()) {
            getNavigation().moveTo(presa, 1.2);
        }
        if (descanso == 0 && distanceToSqr(presa) < 2.6) {
            descanso = 20;
            swing(InteractionHand.MAIN_HAND);
            doHurtTarget(presa);
        }
    }

    /** Rayo largo: muere tras 5 segundos en total. */
    public void quemar() {
        if (++quemadura >= 100) {
            kill();
        }
    }

    @Override
    public boolean hurt(DamageSource fuente, float cantidad) {
        return fuente.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurt(fuente, cantidad);
    }

    @Override
    public boolean doHurtTarget(Entity objetivo) {
        if (objetivo instanceof ServerPlayer p && JuegoLaser.participa(p)) {
            JuegoLaser.golpe(p);
            return true;
        }
        return super.doHurtTarget(objetivo);
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }
}
