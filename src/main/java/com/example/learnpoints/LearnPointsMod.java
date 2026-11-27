package com.example.learnpoints;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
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
                .append(Component.literal("! "))
                .append(Component.literal("+" + LP_PER_KILL + " LP").withStyle(ChatFormatting.GOLD))
                .append(Component.literal(" | LP totali: "))
                .append(Component.literal(String.valueOf(total)).withStyle(ChatFormatting.GOLD))
                .append(Component.literal(" LP").withStyle(ChatFormatting.GOLD)));
    }

    @SubscribeEvent
    public void onPlayerClone(PlayerEvent.Clone event) {
        // Il nuovo player del respawn riceve i dati persistenti del precedente.
        CompoundTag oldData = event.getOriginal().getPersistentData();
        if (oldData.contains(LP_DATA_KEY))
            event.getEntity().getPersistentData().putInt(LP_DATA_KEY, oldData.getInt(LP_DATA_KEY));
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("lp")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("get")
                        .then(Commands.argument("giocatore", EntityArgument.player())
                                .executes(context -> {
                                    ServerPlayer player = EntityArgument.getPlayer(context, "giocatore");
                                    int total = player.getPersistentData().getInt(LP_DATA_KEY);
                                    context.getSource().sendSuccess(
                                            () -> Component.literal(player.getGameProfile().getName() + " ha " + total + " LP."),
                                            false);
                                    return 1;
                                })))
                .then(Commands.literal("add")
                        .then(Commands.argument("giocatore", EntityArgument.player())
                                .then(Commands.argument("quantita", IntegerArgumentType.integer(0))
                                        .executes(context -> {
                                            ServerPlayer player = EntityArgument.getPlayer(context, "giocatore");
                                            int amount = IntegerArgumentType.getInteger(context, "quantita");
                                            CompoundTag data = player.getPersistentData();
                                            int total = data.getInt(LP_DATA_KEY) + amount;
                                            data.putInt(LP_DATA_KEY, total);
                                            context.getSource().sendSuccess(
                                                    () -> Component.literal("Aggiunti " + amount + " LP a "
                                                            + player.getGameProfile().getName() + ". Totale: " + total + " LP."),
                                                    true);
                                            return 1;
                                        }))))
                .then(Commands.literal("set")
                        .then(Commands.argument("giocatore", EntityArgument.player())
                                .then(Commands.argument("totale", IntegerArgumentType.integer(0))
                                        .executes(context -> {
                                            ServerPlayer player = EntityArgument.getPlayer(context, "giocatore");
                                            int total = IntegerArgumentType.getInteger(context, "totale");
                                            player.getPersistentData().putInt(LP_DATA_KEY, total);
                                            context.getSource().sendSuccess(
                                                    () -> Component.literal("LP di " + player.getGameProfile().getName()
                                                            + " impostati a " + total + "."),
                                                    true);
                                            return 1;
                                        }))))
                .then(Commands.literal("reset")
                        .then(Commands.argument("giocatore", EntityArgument.player())
                                .executes(context -> {
                                    ServerPlayer player = EntityArgument.getPlayer(context, "giocatore");
                                    player.getPersistentData().putInt(LP_DATA_KEY, 0);
                                    context.getSource().sendSuccess(
                                            () -> Component.literal("LP di " + player.getGameProfile().getName()
                                                    + " azzerati."),
                                            true);
                                    return 1;
                                }))));
    }
}
