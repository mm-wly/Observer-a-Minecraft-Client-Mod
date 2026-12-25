package dev.observer.core;

import java.util.*;
import java.util.function.BooleanSupplier;

/** Only the inner amethyst layer connects a geode. Touching shells do not join cavities. */
public final class Geodes {
    private Geodes() {}
    public static boolean core(String id) {
        return id.equals("amethyst_block")||id.equals("budding_amethyst");
    }
    public static List<Target> detect(Map<SectionKey,SectionEvidence> index,BooleanSupplier cancelled) {
        var cores=new HashMap<SectionKey,BitSet>();
        for(var e:index.values()) {
            if(cancelled.getAsBoolean())return List.of();
            for(var entry:e.anchors.entrySet())if(core(entry.getKey())) {
                var bits=cores.computeIfAbsent(e.key,k->new BitSet(4096));
                for(var p:entry.getValue())bits.set(((p.y()&15)<<8)|((p.z()&15)<<4)|(p.x()&15));
            }
        }
        return ConnectedFeatures.components(cores,index,cancelled);
    }
    static void checkShell(Map<SectionKey,SectionEvidence> index,Position start,Box box,List<Target> result) {
        var outer=box.expand(3);
        int calcite=0,basalt=0;
        for(int x=outer.minX()>>4;x<=(outer.maxX()-1)>>4;x++)
        for(int y=outer.minY()>>4;y<=(outer.maxY()-1)>>4;y++)
        for(int z=outer.minZ()>>4;z<=(outer.maxZ()-1)>>4;z++) {
            var e=index.get(new SectionKey(x,y,z));
            if(e==null)continue;
            calcite+=e.count(Set.of("calcite"));
            basalt+=e.count(Set.of("smooth_basalt"));
        }
        if(calcite<8||basalt<8)return;
        var center=box.center();
        result.add(new Target("geode:"+start,index.containsKey(center.section())?center:start,
                outer,true,"observer.evidence.amethyst_geode",-1));
    }
}
