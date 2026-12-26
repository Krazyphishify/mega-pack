package dev.megapack.chainloader;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.world.chunk.RegisterTicketControllersEvent;
import net.neoforged.neoforge.common.world.chunk.TicketController;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(ChainConveyorChunkLoader.MOD_ID)
public final class ChainConveyorChunkLoader {
    public static final String MOD_ID = "chain_conveyor_chunkloader";
    private static final Logger LOG = LoggerFactory.getLogger("ChainConveyorChunkLoader");
    private static final ResourceLocation CHAIN_CONVEYOR = ResourceLocation.fromNamespaceAndPath("create", "chain_conveyor");
    private static final int VALIDATE_EVERY_TICKS = 100;

    /** Per dimension: conveyor position -> chunks currently forced for it. */
    private static final Map<ResourceKey<Level>, Map<BlockPos, LongSet>> TRACKED = new HashMap<>();
    /** Per dimension: positions found during chunk loading, handled on the next tick. */
    private static final Map<ResourceKey<Level>, ArrayDeque<BlockPos>> PENDING = new HashMap<>();

    private static final TicketController TICKETS = new TicketController(
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "chain_conveyor"),
            (level, helper) -> {
                // Keep tickets saved from the last run; they are re-checked once their chunks are loaded.
                Map<BlockPos, LongSet> map = tracked(level);
                helper.getBlockTickets().forEach((pos, set) -> {
                    LongSet chunks = new LongOpenHashSet();
                    chunks.addAll(set.ticking());
                    chunks.addAll(set.nonTicking());
                    map.put(pos.immutable(), chunks);
                });
                LOG.info("Restored chunk loading for {} chain conveyor(s) in {}", helper.getBlockTickets().size(), level.dimension().location());
            });

    public ChainConveyorChunkLoader(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, ChainLoaderConfig.SPEC);
        modBus.addListener((RegisterTicketControllersEvent e) -> e.register(TICKETS));
        NeoForge.EVENT_BUS.addListener(ChainConveyorChunkLoader::onChunkLoad);
        NeoForge.EVENT_BUS.addListener(ChainConveyorChunkLoader::onPlace);
        NeoForge.EVENT_BUS.addListener(ChainConveyorChunkLoader::onBreak);
        NeoForge.EVENT_BUS.addListener(ChainConveyorChunkLoader::onLevelTick);
        NeoForge.EVENT_BUS.addListener(ChainConveyorChunkLoader::onLevelUnload);
    }

    private static Map<BlockPos, LongSet> tracked(Level level) {
        return TRACKED.computeIfAbsent(level.dimension(), k -> new HashMap<>());
    }

    private static ArrayDeque<BlockPos> pending(Level level) {
        return PENDING.computeIfAbsent(level.dimension(), k -> new ArrayDeque<>());
    }

    private static boolean isChainConveyor(Block block) {
        return CHAIN_CONVEYOR.equals(BuiltInRegistries.BLOCK.getKey(block));
    }

    private static void onChunkLoad(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getChunk() instanceof LevelChunk chunk)) return;
        for (BlockEntity be : chunk.getBlockEntities().values()) {
            if (isChainConveyor(be.getBlockState().getBlock())) pending(level).add(be.getBlockPos().immutable());
        }
    }

    private static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel() instanceof ServerLevel level && isChainConveyor(event.getPlacedBlock().getBlock())) {
            pending(level).add(event.getPos().immutable());
        }
    }

    private static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel level && isChainConveyor(event.getState().getBlock())) {
            release(level, event.getPos());
        }
    }

    private static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            TRACKED.remove(level.dimension());
            PENDING.remove(level.dimension());
        }
    }

    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        ArrayDeque<BlockPos> queue = pending(level);
        while (!queue.isEmpty()) {
            BlockPos pos = queue.poll();
            if (!ChainLoaderConfig.ENABLED.get()) continue;
            if (level.isLoaded(pos) && isChainConveyor(level.getBlockState(pos).getBlock())) apply(level, pos);
        }
        if (level.getGameTime() % VALIDATE_EVERY_TICKS != 0) return;

        Map<BlockPos, LongSet> map = tracked(level);
        Iterator<Map.Entry<BlockPos, LongSet>> it = map.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<BlockPos, LongSet> e = it.next();
            BlockPos pos = e.getKey();
            if (!ChainLoaderConfig.ENABLED.get()) {
                unforceAll(level, pos, e.getValue());
                it.remove();
                continue;
            }
            if (!level.isLoaded(pos)) continue;
            if (!isChainConveyor(level.getBlockState(pos).getBlock())) {
                unforceAll(level, pos, e.getValue());
                it.remove();
                LOG.info("Stopped chunk loading for missing chain conveyor at {} in {}", pos.toShortString(), level.dimension().location());
            } else if (!e.getValue().equals(desired(level, pos))) {
                pending(level).add(pos); // chains or ports changed: re-apply on next tick
            }
        }
    }

    private static int warnedReflection = 0;

    /** Reads a public field from Create's ChainConveyorBlockEntity without compiling against Create. */
    private static Object field(Object be, String name) {
        try {
            return be.getClass().getField(name).get(be);
        } catch (ReflectiveOperationException | RuntimeException e) {
            if (warnedReflection++ == 0) LOG.warn("Couldn't read Create chain conveyor data ({}); loading only the conveyor's own chunk", name, e);
            return null;
        }
    }

    /** Create stores links and ports relative to the conveyor; treat huge values as absolute just in case. */
    private static BlockPos resolve(BlockPos conveyor, BlockPos stored) {
        boolean relative = Math.abs(stored.getX()) <= 512 && Math.abs(stored.getZ()) <= 512;
        return relative ? conveyor.offset(stored) : stored;
    }

    /** Adds every chunk a straight line from a to b passes through (XZ only), sampled every block. */
    private static void addLine(LongSet out, BlockPos a, BlockPos b) {
        int dx = b.getX() - a.getX(), dz = b.getZ() - a.getZ();
        int steps = Math.max(1, Math.max(Math.abs(dx), Math.abs(dz)));
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            int x = (int) Math.floor(a.getX() + 0.5 + dx * t);
            int z = (int) Math.floor(a.getZ() + 0.5 + dz * t);
            out.add(ChunkPos.asLong(x >> 4, z >> 4));
        }
    }

    /** The conveyor's own chunk, the chunks its chains run through, and (optionally) its ports' chunks. */
    private static LongSet desired(ServerLevel level, BlockPos pos) {
        LongSet set = new LongOpenHashSet();
        set.add(ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4));
        BlockEntity be = level.getBlockEntity(pos);
        if (be == null) return set;
        if (field(be, "connections") instanceof java.util.Collection<?> links) {
            for (Object o : links) if (o instanceof BlockPos rel) addLine(set, pos, resolve(pos, rel));
        }
        if (ChainLoaderConfig.INCLUDE_PORTS.get()) {
            for (String name : new String[] {"loopPorts", "travelPorts"}) {
                if (field(be, name) instanceof Map<?, ?> ports) {
                    for (Object o : ports.keySet()) {
                        if (o instanceof BlockPos rel) {
                            BlockPos port = resolve(pos, rel);
                            // The port's chunk, plus any chunk within 1 block of it, so the Packager /
                            // container it feeds stays loaded even across a chunk border.
                            for (int ox = -1; ox <= 1; ox++)
                                for (int oz = -1; oz <= 1; oz++)
                                    set.add(ChunkPos.asLong((port.getX() + ox) >> 4, (port.getZ() + oz) >> 4));
                        }
                    }
                }
            }
        }
        return set;
    }

    private static void apply(ServerLevel level, BlockPos pos) {
        Map<BlockPos, LongSet> map = tracked(level);
        LongSet current = map.getOrDefault(pos, new LongOpenHashSet());
        LongSet want = desired(level, pos);
        for (long c : current) {
            if (!want.contains(c)) TICKETS.forceChunk(level, pos, ChunkPos.getX(c), ChunkPos.getZ(c), false, true);
        }
        for (long c : want) {
            if (!current.contains(c)) TICKETS.forceChunk(level, pos, ChunkPos.getX(c), ChunkPos.getZ(c), true, true);
        }
        if (!want.equals(current)) LOG.info("Chain conveyor at {} in {}: loading {} chunk(s) along its chains", pos.toShortString(), level.dimension().location(), want.size());
        map.put(pos, want);
    }

    private static void release(ServerLevel level, BlockPos pos) {
        LongSet chunks = tracked(level).remove(pos);
        if (chunks != null) {
            unforceAll(level, pos, chunks);
            LOG.info("Stopped chunk loading for removed chain conveyor at {} in {}", pos.toShortString(), level.dimension().location());
        }
    }

    private static void unforceAll(ServerLevel level, BlockPos pos, LongSet chunks) {
        for (long c : chunks) TICKETS.forceChunk(level, pos, ChunkPos.getX(c), ChunkPos.getZ(c), false, true);
    }
}
