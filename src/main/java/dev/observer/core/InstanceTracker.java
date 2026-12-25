package dev.observer.core;

import java.util.*;

/** Session-local identities. History is only for matching; unloaded snapshots are never returned. */
public final class InstanceTracker {
    private final LinkedHashMap<String,Box> history=new LinkedHashMap<>();
    private final Map<String,Target> live=new HashMap<>();
    private long serial;
    public void clear(){history.clear();live.clear();}
    public Target current(String id){return live.get(id);}
    private static long volume(Box b){
        return (long)(b.maxX()-b.minX())*(b.maxY()-b.minY())*(b.maxZ()-b.minZ());
    }
    private static int common(int a,int b,int c,int d){return Math.max(0,Math.min(b,d)-Math.max(a,c));}
    private static double score(Box a,Box b){
        long shared=(long)common(a.minX(),a.maxX(),b.minX(),b.maxX())
                *common(a.minY(),a.maxY(),b.minY(),b.maxY())
                *common(a.minZ(),a.maxZ(),b.minZ(),b.maxZ());
        if(shared==0)return 0;
        long x=volume(a),y=volume(b);
        double coverage=(double)shared/Math.min(x,y);
        return coverage<.25?0:coverage+(double)shared/Math.max(x,y);
    }
    private record Match(String id,int index,double weight){}
    public List<Target> update(List<Target> input) {
        if(input.isEmpty()){live.clear();return List.of();}
        var matches=new ArrayList<Match>();
        // Index each candidate once. A box starting farther left than the widest input cannot overlap.
        var starts=new TreeMap<Integer,List<Integer>>();
        int widest=0;
        for(int i=0;i<input.size();i++) {
            Box box=input.get(i).box();
            widest=Math.max(widest,box.maxX()-box.minX());
            starts.computeIfAbsent(box.minX(),k->new ArrayList<>()).add(i);
        }
        var split=new HashSet<String>();
        for(var e:history.entrySet()){
            Box box=e.getValue();
            int hits=0;
            for(var bucket:starts.subMap(box.minX()-widest,false,box.maxX(),false).values())
                for(int i:bucket){
                    double weight=score(box,input.get(i).box());
                    if(weight<=0)continue;
                    var previous=live.get(e.getKey());
                    if(previous!=null&&previous.key().equals(e.getKey()))weight+=.001;
                    matches.add(new Match(e.getKey(),i,weight));
                    if(++hits>1)split.add(e.getKey());
                }
        }
        matches.sort(Comparator.comparingDouble(Match::weight).reversed());
        live.clear();
        var output=new Target[input.size()];
        // On a merge, resolve both old links to the winner. On a split, only the best child inherits.
        var merged=new boolean[input.size()];
        for(var m:matches) {
            if(live.containsKey(m.id))continue;
            if(output[m.index]==null)output[m.index]=identified(m.id,input.get(m.index));
            else merged[m.index]=true;
            live.put(m.id,output[m.index]);
        }
        for(int i=0;i<output.length;i++){
            if(output[i]==null)output[i]=identified("instance-"+(++serial),input.get(i));
            var t=output[i];
            live.put(t.key(),t);
            var previous=history.remove(t.key());
            // Preserve separate footprints through a temporary merge. Retain a complete
            // footprint on partial unload, but never accumulate a trail of moving boxes.
            boolean contained=previous!=null&&previous.union(t.box()).equals(previous);
            boolean retain=previous!=null&&(merged[i]||contained&&!split.contains(t.key()));
            history.put(t.key(),retain?previous:t.box());
        }
        while(history.size()>Math.max(1024,input.size()))history.remove(history.keySet().iterator().next());
        return List.of(output);
    }
    private static Target identified(String key,Target t){
        return new Target(key,t.position(),t.box(),t.approximate(),t.evidence(),t.entityId());
    }
}
