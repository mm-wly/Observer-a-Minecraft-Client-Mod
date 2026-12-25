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
        var remaining=new TreeSet<Position>();
        for(var e:index.values()) {
            if(cancelled.getAsBoolean())return List.of();
            e.anchors.forEach((id,points)->{if(core(id))remaining.addAll(points);});
        }
        var result=new ArrayList<Target>();
        var queue=new ArrayDeque<Position>();
        int[][] steps={{1,0,0},{-1,0,0},{0,1,0},{0,-1,0},{0,0,1},{0,0,-1}};
        while(!remaining.isEmpty()) {
            var start=remaining.pollFirst();
            queue.add(start);
            Box box=Box.block(start);
            int size=0;
            while(!queue.isEmpty()) {
                if((size++&255)==0&&cancelled.getAsBoolean())return List.of();
                var p=queue.remove();
                box=box.union(Box.block(p));
                for(var d:steps) {
                    var n=p.offset(d[0],d[1],d[2]);
                    if(remaining.remove(n))queue.add(n);
                }
            }
            if(size<8)continue;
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
            if(calcite<8||basalt<8)continue;
            var center=box.center();
            result.add(new Target("geode:"+start,index.containsKey(center.section())?center:start,
                    outer,true,"observer.evidence.amethyst_geode",-1));
        }
        return List.copyOf(result);
    }
}
