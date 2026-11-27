package com.example.learnpoints;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Monster;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod(LearnPointsMod.MODID)
public class LearnPointsMod {
    public static final String MODID = "learnpoints";

    // Modifica qui la quantità di Learn Points assegnata per ogni uccisione valida.
    private static final int LP_PER_KILL = 10;
    private static final String LP_DATA_KEY = MODID + ":learn_points";

    public LearnPointsMod() {
        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void onMonsterKilled(LivingDeathEvent event) {
        // Gli eventi di morte avvengono anche sul client: applica la ricompensa solo sul server.
        if (event.getEntity().level().isClientSide || !(event.getEntity() instanceof Monster))
            return;

        // DamageSource.getEntity() identifica anche il proprietario di frecce e altri proiettili.
        if (!(event.getSource().getEntity() instanceof ServerPlayer player))
            return;

        CompoundTag data = player.getPersistentData();
        int total = data.getInt(LP_DATA_KEY) + LP_PER_KILL;
        data.putInt(LP_DATA_KEY, total);

        // Il display name conserva traduzione e nome personalizzato della creatura.
        player.sendSystemMessage(Component.literal("Hai ucciso ")
                .append(event.getEntity().getDisplayName())
                .append(Component.literal("! +" + LP_PER_KILL + " LP | LP totali: " + total)));
    }

    @SubscribeEvent
    public void onPlayerClone(PlayerEvent.Clone event) {
        // Il nuovo player del respawn riceve i dati persistenti del precedente.
        CompoundTag oldData = event.getOriginal().getPersistentData();
        if (oldData.contains(LP_DATA_KEY))
            event.getEntity().getPersistentData().putInt(LP_DATA_KEY, oldData.getInt(LP_DATA_KEY));
    }
}
