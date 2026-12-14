package com.breakinblocks.neosync.common.entity;

import com.breakinblocks.neosync.NeoSync;
import com.breakinblocks.neosync.api.event.PlayerSyncEvents.SyncFailureReason;
import com.breakinblocks.neosync.api.shell.ServerShell;
import com.breakinblocks.neosync.api.shell.ShellState;
import com.breakinblocks.neosync.api.shell.ShellStateContainer;
import com.breakinblocks.neosync.common.utils.WorldUtil;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

@EventBusSubscriber(modid = NeoSync.MOD_ID)
public final class ShellDestinationPreparation {
    private static final int RADIUS = 2;
    private static final int TIMEOUT_TICKS = 1200;
    public static final DeferredRegister<TicketType> TICKET_TYPES =
            DeferredRegister.create(Registries.TICKET_TYPE, NeoSync.MOD_ID);
    private static final Supplier<TicketType> TICKET = TICKET_TYPES.register(
            "shell_arrival",
            () -> new TicketType(
                    40,
                    TicketType.FLAG_LOADING
                            | TicketType.FLAG_KEEP_DIMENSION_ACTIVE
                            | TicketType.FLAG_CAN_EXPIRE_IF_UNLOADED));
    private static final Map<ServerPlayer, Request> WAITING = new HashMap<>();

    private record Request(
            ServerPlayer player,
            ServerLevel origin,
            ShellStateContainer storage,
            boolean dead,
            UUID shellId,
            ServerLevel destination,
            ChunkPos center,
            long started,
            Runnable ready,
            Consumer<SyncFailureReason> failed) {}

    private ShellDestinationPreparation() {}

    public static boolean isWaiting(ServerPlayer player) {
        return WAITING.containsKey(player);
    }

    public static void whenReady(
            ServerPlayer player, ShellState state, Runnable ready, Consumer<SyncFailureReason> failed) {
        if (isWaiting(player)) {
            return;
        }
        ServerShell shell = (ServerShell) player;
        if (!shell.canBeApplied(state) || state.getProgress() < ShellState.PROGRESS_DONE) {
            failed.accept(SyncFailureReason.INVALID_SHELL);
            return;
        }
        ServerLevel level = WorldUtil.findWorld(player.level().getServer().getAllLevels(), state.getWorld())
                .orElse(null);
        if (level == null) {
            failed.accept(SyncFailureReason.INVALID_TARGET_LOCATION);
            return;
        }
        ChunkPos center = ChunkPos.containing(state.getPos());
        if (isLoaded(level, center)) {
            ready.run();
            return;
        }

        Request request = new Request(
                player,
                player.level(),
                player.isDeadOrDying() ? null : ShellStateContainer.find(player.level(), player.blockPosition()),
                player.isDeadOrDying(),
                state.getUuid(),
                level,
                center,
                player.level().getServer().getTickCount(),
                ready,
                failed);
        level.getChunkSource().addTicketWithRadius(TICKET.get(), center, RADIUS);
        WAITING.put(player, request);
        player.sendSystemMessage(Component.translatable("event.neosync.request.preparing"));
    }

    private static boolean isLoaded(ServerLevel level, ChunkPos center) {
        for (int x = center.x() - RADIUS; x <= center.x() + RADIUS; x++) {
            for (int z = center.z() - RADIUS; z <= center.z() + RADIUS; z++) {
                if (level.getChunkSource().getChunkNow(x, z) == null) {
                    return false;
                }
            }
        }
        return true;
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        if (WAITING.isEmpty()) {
            return;
        }
        for (Request request : List.copyOf(WAITING.values())) {
            ServerPlayer player = request.player();
            if (player.level().getServer() != event.getServer()) {
                continue;
            }
            if (player.isRemoved()
                    || player.level().getServer().getPlayerList().getPlayer(player.getUUID()) != player) {
                WAITING.remove(player);
                continue;
            }
            ShellState state = ((ServerShell) player).getShellStateByUuid(request.shellId());
            SyncFailureReason failure = null;
            if (state == null
                    || !state.getWorld().equals(WorldUtil.getId(request.destination()))
                    || !request.center().equals(ChunkPos.containing(state.getPos()))) {
                failure = SyncFailureReason.INVALID_TARGET_LOCATION;
            } else if (player.level() != request.origin()
                    || player.isDeadOrDying() != request.dead()
                    || !request.dead()
                            && ShellStateContainer.find(player.level(), player.blockPosition()) != request.storage()) {
                failure = SyncFailureReason.INVALID_CURRENT_LOCATION;
            } else if (player.level().getServer().getTickCount() - request.started() >= TIMEOUT_TICKS) {
                failure = () -> Component.translatable("event.neosync.request.timeout");
            } else if (!isLoaded(request.destination(), request.center())) {
                if ((event.getServer().getTickCount() - request.started()) % 20 == 0) {
                    request.destination().getChunkSource().addTicketWithRadius(TICKET.get(), request.center(), RADIUS);
                }
                continue;
            }
            if (failure == null) {
                // Keep the full area resident until the player's own chunk tickets take effect.
                request.destination().getChunkSource().addTicketWithRadius(TICKET.get(), request.center(), RADIUS);
            }
            WAITING.remove(player);
            if (failure == null) {
                request.ready().run();
            } else {
                request.failed().accept(failure);
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            WAITING.remove(player);
        }
    }

    @SubscribeEvent
    public static void onStop(ServerStoppingEvent event) {
        for (ServerPlayer player : List.copyOf(WAITING.keySet())) {
            if (player.level().getServer() == event.getServer()) {
                WAITING.remove(player);
            }
        }
    }
}
