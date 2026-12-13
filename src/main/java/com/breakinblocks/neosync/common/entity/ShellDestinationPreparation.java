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

@EventBusSubscriber(modid = NeoSync.MOD_ID)
public final class ShellDestinationPreparation {
    private static final int RADIUS = 2;
    private static final int TIMEOUT_TICKS = 1200;
    private static final TicketType<UUID> TICKET = TicketType.create("neosync_shell_arrival", UUID::compareTo);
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
        // Moving Sable plots use their own lookup and arrival handling.
        if (state.getSubLevelUuid() != null) {
            ready.run();
            return;
        }
        ServerLevel level = WorldUtil.findWorld(player.server.getAllLevels(), state.getWorld())
                .orElse(null);
        if (level == null) {
            failed.accept(SyncFailureReason.INVALID_TARGET_LOCATION);
            return;
        }
        ChunkPos center = new ChunkPos(state.getPos());
        if (isLoaded(level, center)) {
            ready.run();
            return;
        }

        Request request = new Request(
                player,
                player.serverLevel(),
                player.isDeadOrDying() ? null : ShellStateContainer.findNear(player),
                player.isDeadOrDying(),
                state.getUuid(),
                level,
                center,
                player.server.getTickCount(),
                ready,
                failed);
        level.getChunkSource().addRegionTicket(TICKET, center, RADIUS, player.getUUID());
        WAITING.put(player, request);
        player.sendSystemMessage(Component.translatable("event.neosync.request.preparing"));
    }

    private static boolean isLoaded(ServerLevel level, ChunkPos center) {
        for (int x = center.x - RADIUS; x <= center.x + RADIUS; x++) {
            for (int z = center.z - RADIUS; z <= center.z + RADIUS; z++) {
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
            if (player.server != event.getServer()) {
                continue;
            }
            if (player.isRemoved() || player.server.getPlayerList().getPlayer(player.getUUID()) != player) {
                release(player);
                continue;
            }
            ShellState state = ((ServerShell) player).getShellStateByUuid(request.shellId());
            SyncFailureReason failure = null;
            if (state == null
                    || state.getSubLevelUuid() != null
                    || !state.getWorld().equals(WorldUtil.getId(request.destination()))
                    || !request.center().equals(new ChunkPos(state.getPos()))) {
                failure = SyncFailureReason.INVALID_TARGET_LOCATION;
            } else if (player.serverLevel() != request.origin()
                    || player.isDeadOrDying() != request.dead()
                    || !request.dead() && ShellStateContainer.findNear(player) != request.storage()) {
                failure = SyncFailureReason.INVALID_CURRENT_LOCATION;
            } else if (player.server.getTickCount() - request.started() >= TIMEOUT_TICKS) {
                failure = () -> Component.translatable("event.neosync.request.timeout");
            } else if (!isLoaded(request.destination(), request.center())) {
                continue;
            }
            if (failure == null) {
                // Keep the full area resident until the player's own chunk tickets take effect.
                request.destination()
                        .getChunkSource()
                        .addRegionTicket(TicketType.POST_TELEPORT, request.center(), RADIUS, player.getId());
            }
            release(player);
            if (failure == null) {
                request.ready().run();
            } else {
                request.failed().accept(failure);
            }
        }
    }

    private static void release(ServerPlayer player) {
        Request request = WAITING.remove(player);
        if (request != null) {
            request.destination()
                    .getChunkSource()
                    .removeRegionTicket(TICKET, request.center(), RADIUS, player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            release(player);
        }
    }

    @SubscribeEvent
    public static void onStop(ServerStoppingEvent event) {
        for (ServerPlayer player : List.copyOf(WAITING.keySet())) {
            if (player.server == event.getServer()) {
                release(player);
            }
        }
    }
}
