package dev.observer.client;
import dev.observer.core.Target;
import dev.observer.core.InstanceTracker;
import java.util.*;
import dev.observer.core.TargetMembership;
/** Persistent query: report membership changes, not motion or distance reordering. */
public final class SearchSession {
    public final InstanceTracker instances=new InstanceTracker();
    public boolean tracked(){return category.equals("structure")&&!name.equals("minecraft:buried_treasure");}
    private List<Target> previous;
    private final Map<Target,Target> identified=new IdentityHashMap<>();
    void accept(SearchComputer.Answer answer) {
        count=answer.count();
        targets=answer.targets();
        if(!tracked()){membership=answer.membership();return;}
        // The worker reuses this immutable list while only the player's distance changes.
        var all=answer.allStructures();
        if(previous!=all){
            var stable=instances.update(all);
            identified.clear();
            for(int i=0;i<all.size();i++)identified.put(all.get(i),stable.get(i));
            previous=all;
            membership=TargetMembership.of(stable);
        }
        targets=targets.stream().map(identified::get).toList();
    }
    // A truncated list cannot tell us the post-unload total. Wait for the removal delta.
    void afterRemovals(List<Target> kept) {
        computed=kept.size()==targets.size();
        targets=kept;
    }
    public final int id;
    public final String category,name;
    public long nextReport,membership;
    private long reportedMembership,reportedCount;
    public int page=1;
    public boolean announced,computed,complete;
    public long count;
    public List<Target> targets=List.of();
    public SearchSession(int id,String category,String name) {this.id=id;this.category=category;this.name=name;}
    public String queryKey() {return category+":"+name;}
    public boolean shouldReport(long now) {return computed&&(!announced?(complete||count>0):now>=nextReport&&(count!=reportedCount||membership!=reportedMembership));}
    public void reported(long now) {announced=true;reportedCount=count;reportedMembership=membership;nextReport=now+1_000_000_000L;}
    public void resetResults(){instances.clear();previous=null;identified.clear();targets=List.of();count=membership=0;computed=complete=false;}
}
