package dev.observer.client;

import dev.observer.core.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import java.util.*;

/** Reads only loaded ClientChunkCache entries. Unknown neighbors fail conservatively. */
final class AnchorDetector {
    static String block(ClientLevel level,Position p) {
        var c=level.getChunkSource().getChunk(p.x()>>4,p.z()>>4,ChunkStatus.FULL,false);
        if(c==null||p.y()<level.getMinY()||p.y()>level.getMaxY())return "unknown";
        return BuiltInRegistries.BLOCK.getKey(c.getBlockState(new BlockPos(p.x(),p.y(),p.z())) .getBlock()).toString();
    }
    private static java.util.function.Function<Position,String> reader(ClientLevel level) {
        var cursor=new BlockPos.MutableBlockPos();
        var names=new IdentityHashMap<net.minecraft.world.level.block.Block,String>();
        return p->{
            var c=level.getChunkSource().getChunk(p.x()>>4,p.z()>>4,ChunkStatus.FULL,false);
            if(c==null||p.y()<level.getMinY()||p.y()>level.getMaxY())return "unknown";
            return names.computeIfAbsent(c.getBlockState(cursor.set(p.x(),p.y(),p.z())).getBlock(),block->{
                String id=BuiltInRegistries.BLOCK.getKey(block).toString();
                return id.startsWith("minecraft:")?id.substring(10):id;
            });
        };
    }
    static Optional<Target> treasure(ClientLevel l,Position p) {
        return AnchorChecks.treasure(reader(l),p);
    }
    static Optional<Target> dungeon(ClientLevel l,Position p) {
        return AnchorChecks.dungeon(reader(l),p);
    }
}
