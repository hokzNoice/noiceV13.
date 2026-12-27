package dev.nc.cosmetics;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;

/** Block ESP et Storage ESP, en solo uniquement (comme la free cam). */
final class Esp {
    static final String[] NAMES = {"Diamond", "Debris", "Gold", "Emerald", "Spawner"};
    private static final Block[][] TARGETS = {
            {Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE},
            {Blocks.ANCIENT_DEBRIS},
            {Blocks.GOLD_ORE, Blocks.DEEPSLATE_GOLD_ORE, Blocks.NETHER_GOLD_ORE},
            {Blocks.EMERALD_ORE, Blocks.DEEPSLATE_EMERALD_ORE},
            {Blocks.SPAWNER}};
    private static final int[] COLORS = {0xFF00FFC8, 0xFFC46A4A, 0xFFFFD447, 0xFF33FF66, 0xFFFF3355};
    private static final int RADIUS = 4, MAX = 500; // rayon en chunks

    private static final List<BlockPos> found = new ArrayList<>();
    private static int timer;

    static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(Esp::tick);
    }

    static void rescan() {
        found.clear();
        timer = 0;
    }

    private static void tick(Minecraft mc) {
        Config c = NcClient.config;
        if (mc.player == null || mc.level == null || !mc.hasSingleplayerServer()
                || (!c.blockEsp && !c.storageEsp)) {
            rescan();
            return;
        }
        int target = Math.floorMod(c.espBlock, TARGETS.length);
        int cx = SectionPos.blockToSectionCoord(mc.player.getBlockX());
        int cz = SectionPos.blockToSectionCoord(mc.player.getBlockZ());

        // Recherche des blocs une fois par seconde
        boolean scan = c.blockEsp && timer-- <= 0;
        if (scan) {
            timer = 20;
            found.clear();
        }

        try (var ignored = mc.collectPerTickGizmos()) {
            for (int x = cx - RADIUS; x <= cx + RADIUS; x++) {
                for (int z = cz - RADIUS; z <= cz + RADIUS; z++) {
                    if (!(mc.level.getChunkSource().getChunk(x, z, ChunkStatus.FULL, false) instanceof LevelChunk chunk)) continue;
                    if (scan) scan(mc, chunk, x, z, TARGETS[target]);
                    if (c.storageEsp) {
                        for (BlockEntity be : chunk.getBlockEntities().values()) {
                            int color = storageColor(be);
                            if (color != 0) box(be.getBlockPos(), color);
                        }
                    }
                }
            }
            if (c.blockEsp) {
                for (BlockPos pos : found) box(pos, COLORS[target]);
            }
        }
    }

    private static void scan(Minecraft mc, LevelChunk chunk, int cx, int cz, Block[] wanted) {
        LevelChunkSection[] sections = chunk.getSections();
        for (int i = 0; i < sections.length && found.size() < MAX; i++) {
            LevelChunkSection s = sections[i];
            // Saute les sections qui ne contiennent aucun bloc recherché
            if (s.hasOnlyAir() || !s.maybeHas(state -> is(state.getBlock(), wanted))) continue;
            int baseY = SectionPos.sectionToBlockCoord(mc.level.getSectionYFromSectionIndex(i));
            for (int x = 0; x < 16; x++)
                for (int y = 0; y < 16; y++)
                    for (int z = 0; z < 16; z++)
                        if (found.size() < MAX && is(s.getBlockState(x, y, z).getBlock(), wanted))
                            found.add(new BlockPos(cx * 16 + x, baseY + y, cz * 16 + z));
        }
    }

    private static boolean is(Block block, Block[] wanted) {
        for (Block b : wanted) if (b == block) return true;
        return false;
    }

    private static int storageColor(BlockEntity be) {
        if (be instanceof TrappedChestBlockEntity) return 0xFFFF0000; // avant ChestBlockEntity (classe parente)
        if (be instanceof ChestBlockEntity || be instanceof BarrelBlockEntity
                || be instanceof ShulkerBoxBlockEntity) return 0xFFFFA000;
        if (be instanceof EnderChestBlockEntity) return 0xFF7800FF;
        if (be instanceof AbstractFurnaceBlockEntity || be instanceof HopperBlockEntity
                || be instanceof DispenserBlockEntity) return 0xFF8C8C8C;
        return 0;
    }

    private static void box(BlockPos pos, int color) {
        Gizmos.cuboid(new AABB(pos), GizmoStyle.stroke(color)).setAlwaysOnTop();
    }
}
