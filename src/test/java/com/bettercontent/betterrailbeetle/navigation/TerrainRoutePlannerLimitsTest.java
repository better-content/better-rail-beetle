package com.bettercontent.betterrailbeetle.navigation;

import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class TerrainRoutePlannerLimitsTest {
    @Test
    void nodeLimitScalesPastTheFormerFixedCeiling() {
        assertEquals(262_144, TerrainRoutePlanner.nodeCapFor(64));
        assertEquals(2_097_152, TerrainRoutePlanner.nodeCapFor(256));
    }

    @Test
    void leavesRoomForAFullSecondLegAtEverySurveyTierAndCustomCeiling() {
        for (int cap : List.of(64, 93, 128, 192)) {
            // Stopping five rails before the outbound cap leaves exactly one full leg ahead.
            int corridorLength = 2 * cap - 5;
            var placements = new Long2ObjectOpenHashMap<TerrainRoutePlanner.Placement>();
            var floor = new TerrainRoutePlanner.Placement(List.of(), false);
            for (int x = 1; x <= corridorLength; x++) placements.put(BlockPos.ZERO.east(x).asLong(), floor);
            var world = new Long2ByteOpenHashMap();
            world.defaultReturnValue((byte) 1); // loaded, rail-free halo around the corridor
            world.put(BlockPos.ZERO.asLong(), (byte) 2);
            var mesh = new TerrainRoutePlanner.TerrainMesh(placements, world, Set.of());
            var result = new AtomicReference<TerrainRoutePlanner.SearchSnapshot>();
            TerrainRoutePlanner.search(mesh, BlockPos.ZERO, Direction.EAST, cap, 1L, 1, false,
                    new AtomicBoolean(), new AtomicBoolean(), result);
            assertEquals(cap - 5, result.get().proposals().get(0).railCount(), "effective cap " + cap);
            assertTrue(result.get().proposals().stream().allMatch(proposal -> proposal.railCount() <= cap));
        }
    }

    @Test
    void sharedSearchPoolStaysBounded() {
        assertTrue(TerrainRoutePlanner.searchThreadCount() >= 1);
        assertTrue(TerrainRoutePlanner.searchThreadCount() <= 8);
    }
}
