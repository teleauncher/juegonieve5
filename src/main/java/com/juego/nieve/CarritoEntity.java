package com.juego.nieve;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

/** Carrito montable: avanza hacia donde miras cada vez que pulsas espacio. */
public class CarritoEntity extends Entity {
    private static final double IMPULSO = 0.3;
    private static final double MAXIMA = 1.3;
    private static final double TURBO = 2.0;
    private static final double FRENO = 0.95;
    private static final double FRENO_HIELO = 0.99;

    private double vx, vz;
    private int pasos;
    private int espera;
    private double destinoX, destinoY, destinoZ;
    private float destinoGiro;

    public CarritoEntity(EntityType<? extends CarritoEntity> tipo, Level level) {
        super(tipo, level);
        setMaxUpStep(1.0F);
    }

    public void impulsar() {
        if (onGround() || fallDistance < 1.0F) {
            Vec3 frente = Vec3.directionFromRotation(0.0F, getYRot());
            double tope = Math.max(MAXIMA, Math.sqrt(vx * vx + vz * vz)); // no frena el turbo
            vx += frente.x * IMPULSO;
            vz += frente.z * IMPULSO;
            double total = Math.sqrt(vx * vx + vz * vz);
            if (total > tope) {
                vx *= tope / total;
                vz *= tope / total;
            }
        }
    }

    /** Revisa todo el tramo recorrido para no saltarse el bloque al ir muy rapido. */
    private boolean pasoPor(Block bloque, Vec3 desde, Vec3 hasta) {
        int partes = 1 + (int) (desde.distanceTo(hasta) / 0.4);
        for (int i = 0; i <= partes; i++) {
            Vec3 punto = desde.lerp(hasta, (double) i / partes);
            BlockPos abajo = BlockPos.containing(punto.x, punto.y - 0.2, punto.z);
            if (level().getBlockState(abajo).is(bloque)) {
                return true;
            }
        }
        return false;
    }

    private void saltar(double fuerza) {
        espera = 10;
        setDeltaMovement(getDeltaMovement().x, fuerza, getDeltaMovement().z);
        playSound(SoundEvents.SLIME_BLOCK_FALL, 1.0F, 1.3F);
    }

    // Sin dano de caida para el piloto despues de un salto
    @Override
    public boolean causeFallDamage(float distancia, float multiplicador, DamageSource fuente) {
        return false;
    }

    private boolean sobreHielo() {
        BlockPos abajo = getBlockPosBelowThatAffectsMyMovement();
        return level().getBlockState(abajo).getFriction(level(), abajo, this) > 0.8F;
    }

    @Override
    public void tick() {
        super.tick();
        if (isControlledByLocalInstance()) {
            pasos = 0;
            syncPacketPositionCodec(getX(), getY(), getZ());
            LivingEntity piloto = getControllingPassenger();
            if (piloto != null) {
                setYRot(piloto.getYRot());
            } else {
                vx = 0;
                vz = 0;
            }
            Vec3 frente = Vec3.directionFromRotation(0.0F, getYRot());
            double rapidez = Math.sqrt(vx * vx + vz * vz);
            // En el suelo gira al instante; en el hielo resbala y apenas gira
            double giro = sobreHielo() ? 0.03 : 1.0;
            vx += (frente.x * rapidez - vx) * giro;
            vz += (frente.z * rapidez - vz) * giro;
            double caida = Math.max(getDeltaMovement().y - 0.08, -1.5);
            setDeltaMovement(vx, caida, vz);
            Vec3 antes = position();
            move(MoverType.SELF, getDeltaMovement());
            if (espera > 0) {
                espera--;
            }
            if (piloto != null && espera == 0 && pasoPor(JuegoNieve.BLOQUE_SALTO_ALTO.get(), antes, position())) {
                saltar(1.1); // hacia arriba
            } else if (piloto != null && espera == 0 && pasoPor(JuegoNieve.BLOQUE_SALTO.get(), antes, position())) {
                saltar(0.65); // salto largo hacia delante
                vx = frente.x * 1.4;
                vz = frente.z * 1.4;
            }
            if (piloto != null && pasoPor(JuegoNieve.BLOQUE_IMPULSO.get(), antes, position())) {
                vx = frente.x * TURBO;
                vz = frente.z * TURBO;
                playSound(SoundEvents.FIREWORK_ROCKET_LAUNCH, 0.6F, 1.2F);
            }
            double freno = sobreHielo() ? FRENO_HIELO : FRENO;
            if (horizontalCollision) {
                freno *= 0.5;
            }
            vx *= freno;
            vz *= freno;
        } else {
            setDeltaMovement(Vec3.ZERO);
            if (pasos > 0) {
                setPos(getX() + (destinoX - getX()) / pasos,
                        getY() + (destinoY - getY()) / pasos,
                        getZ() + (destinoZ - getZ()) / pasos);
                setYRot(destinoGiro);
                pasos--;
            }
        }
    }

    @Override
    public void lerpTo(double x, double y, double z, float giro, float inclinacion, int n, boolean teleport) {
        destinoX = x;
        destinoY = y;
        destinoZ = z;
        destinoGiro = giro;
        pasos = Math.max(1, n);
    }

    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof LivingEntity vivo ? vivo : null;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (player.isSecondaryUseActive() || isVehicle()) {
            return InteractionResult.PASS;
        }
        if (!level().isClientSide) {
            player.startRiding(this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean hurt(DamageSource fuente, float cantidad) {
        if (!level().isClientSide && !isRemoved() && !isVehicle() && fuente.getEntity() instanceof Player p) {
            if (!p.getAbilities().instabuild) {
                spawnAtLocation(JuegoNieve.CARRITO_ITEM.get());
            }
            discard();
            return true;
        }
        return false;
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean isPushable() {
        return true;
    }

    @Override
    public double getPassengersRidingOffset() {
        return 0.0;
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag datos) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag datos) {
    }
}
