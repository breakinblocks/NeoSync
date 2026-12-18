package e2e;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.slf4j.Logger;

/** Throwaway probe: exercises the NeoSync treadmill chain and prints evidence. */
@Mod("e2etest")
public class E2ETest {
    private static final Logger LOG = LogUtils.getLogger();
    private static final BlockPos BACK = new BlockPos(-4, 71, 7);
    private static final BlockPos FRONT = new BlockPos(-4, 71, 6);
    private static int phase = 0;
    private static int ticks = 0;
    private static ServerPlayer player;
    private static Entity pig;

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent ev) {
        LOG.info("E2E_LOGIN player={}", ev.getEntity().getName());
        player = (ServerPlayer) ev.getEntity();
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post ev) {
        if (!(ev.getLevel() instanceof ServerLevel level) || player == null) {
            return;
        }
        ticks++;
        switch (phase) {
            case 0 -> {
                if (ticks > 40) {
                    phase = 1;
                    ticks = 0;
                    Block treadmill = BuiltInRegistries.BLOCK
                            .getValue(Identifier.fromNamespaceAndPath("neosync", "treadmill"));
                    LOG.info("E2E treadmill block = {}", treadmill);
                    if (treadmill == null || treadmill == BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace("air"))) {
                        LOG.info("E2E_FAIL treadmill block not registered");
                        phase = 99;
                        return;
                    }
                    BlockState backState = treadmill.defaultBlockState()
                            .setValue(BlockStateProperties.HORIZONTAL_FACING, net.minecraft.core.Direction.NORTH);
                    LOG.info("E2E backState = {}", backState);
                    level.setBlockAndUpdate(BACK, backState);
                    level.setBlockAndUpdate(FRONT, backState);
                    LOG.info("E2E_PLACED blocks at {} {}", BACK, FRONT);
                    pig = EntityType.PIG.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                    pig.moveTo(FRONT.getX() + 0.5, FRONT.getY() + 1.0, FRONT.getZ() + 0.5);
                    level.addFreshEntity(pig);
                    LOG.info("E2E_PIG summoned at {}", pig.position());
                }
            }
            case 1 -> {
                if (ticks > 100) {
                    phase = 2;
                    ticks = 0;
                    LOG.info("E2E_PIG_POS {}", pig == null ? "null" : pig.position());
                    LOG.info("E2E_PIG_ON_GROUND {}", pig == null ? "null" : pig.onGround());
                    var be = level.getBlockEntity(BACK);
                    LOG.info("E2E_BE_CLASS {}", be == null ? "null" : be.getClass().getName());
                    LOG.info("E2E_BE_DATA {}", dumpFields(be));
                }
            }
            case 2 -> {
                if (ticks > 100) {
                    phase = 3;
                    ticks = 0;
                    LOG.info("E2E_BE_DATA_AFTER {}", dumpFields(level.getBlockEntity(BACK)));
                    LOG.info("E2E_PIG_POS_AFTER {}", pig == null ? "null" : pig.position());
                }
            }
            default -> {
            }
        }
    }

    private static String dumpFields(Object be) {
        if (be == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder();
        for (java.lang.reflect.Field f : be.getClass().getDeclaredFields()) {
            try {
                f.setAccessible(true);
                Object v = f.get(be);
                if (v == null || v instanceof Number || v instanceof Boolean || v instanceof String) {
                    sb.append(f.getName()).append('=').append(v).append(' ');
                }
            } catch (Exception ignored) {
            }
        }
        return sb.toString();
    }
}
