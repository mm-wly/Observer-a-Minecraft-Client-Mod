package dev.observer.core;

import java.util.*;
import java.util.function.BooleanSupplier;

/** Six-connected source bodies; primitive voxel queue avoids per-edge allocation in large seas. */
public final class ConnectedFeatures {
    private ConnectedFeatures() {}
    public static List<Target> lava(Map<SectionKey,BitSet> sections,BooleanSupplier cancelled) {
        return components(sections,null,cancelled);
    }
    static List<Target> components(Map<SectionKey,BitSet> sections,Map<SectionKey,SectionEvidence> shells,BooleanSupplier cancelled) {
        var keys=new ArrayList<>(sections.keySet());keys.sort(Comparator.comparingInt(SectionKey::x).thenComparingInt(SectionKey::y).thenComparingInt(SectionKey::z));
        var ids=new HashMap<SectionKey,Integer>();var bits=new BitSet[keys.size()];var neighbors=new int[keys.size()][];
        for(int i=0;i<keys.size();i++){if(cancelled.getAsBoolean())return List.of();ids.put(keys.get(i),i);bits[i]=(BitSet)sections.get(keys.get(i)).clone();}
        for(int i=0;i<keys.size();i++) {
            if(cancelled.getAsBoolean())return List.of();
            var k=keys.get(i);neighbors[i]=new int[]{ids.getOrDefault(k.offset(-1,0,0),-1),ids.getOrDefault(k.offset(1,0,0),-1),ids.getOrDefault(k.offset(0,-1,0),-1),ids.getOrDefault(k.offset(0,1,0),-1),ids.getOrDefault(k.offset(0,0,-1),-1),ids.getOrDefault(k.offset(0,0,1),-1)};
        }
        var out=new ArrayList<Target>();var queue=new VoxelQueue();
        for(int section=0;section<bits.length;section++)for(int first=bits[section].nextSetBit(0);first>=0;first=bits[section].nextSetBit(0)) {
            if(cancelled.getAsBoolean())return List.of();
            var origin=position(keys.get(section),first);int minX=origin.x(),minY=origin.y(),minZ=origin.z(),maxX=minX,maxY=minY,maxZ=minZ;long count=0;
            enqueue(section,first,first,bits,queue);
            int runs=0;
            while(!queue.empty()) {
                if((runs++&255)==0&&cancelled.getAsBoolean())return List.of();
                long run=queue.remove();
                int s=(int)(run>>>16),i=(int)(run&4095),last=(i&~15)|(int)((run>>>12)&15);
                var k=keys.get(s);int x=i&15,y=i>>8,z=(i>>4)&15;
                int wx=k.x()*16+x,wy=k.y()*16+y,wz=k.z()*16+z;
                count+=last-i+1;
                minX=Math.min(minX,wx);minY=Math.min(minY,wy);minZ=Math.min(minZ,wz);
                maxX=Math.max(maxX,wx+last-i);maxY=Math.max(maxY,wy);maxZ=Math.max(maxZ,wz);
                if(x==0)enqueue(neighbors[s][0],i+15,i+15,bits,queue);
                if((last&15)==15)enqueue(neighbors[s][1],last-15,last-15,bits,queue);
                int down=y==0?3840:-256,up=y==15?-3840:256;
                int north=z==0?240:-16,south=z==15?-240:16;
                enqueue(y==0?neighbors[s][2]:s,i+down,last+down,bits,queue);
                enqueue(y==15?neighbors[s][3]:s,i+up,last+up,bits,queue);
                enqueue(z==0?neighbors[s][4]:s,i+north,last+north,bits,queue);
                enqueue(z==15?neighbors[s][5]:s,i+south,last+south,bits,queue);
            }
            if(shells!=null) {
                if(count>=8)Geodes.checkShell(shells,origin,new Box(minX,minY,minZ,maxX+1,maxY+1,maxZ+1),out);
            } else if(count>=12&&maxX-minX<16&&maxZ-minZ<16&&maxY-minY<4) {
                var box=new Box(minX,minY,minZ,maxX+1,maxY+1,maxZ+1);
                out.add(new Target("lava:"+origin,origin,box,true,"observer.evidence.lava",-1));
            }
        }
        return List.copyOf(out);
    }
    // Claim the whole X run at enqueue time. Always consume oversized bodies so no tail
    // can be mistaken for a second small lake. Bits 0..11 = first voxel, 12..15 = last X.
    private static void enqueue(int section,int from,int to,BitSet[] remaining,VoxelQueue queue) {
        if(section<0)return;
        var bits=remaining[section];
        for(int at=bits.nextSetBit(from);at>=0&&at<=to;) {
            int first=Math.max(at&~15,bits.previousClearBit(at)+1);
            int end=Math.min((at|15)+1,bits.nextClearBit(at));
            bits.clear(first,end);
            queue.add(((long)section<<16)|(((end-1)&15)<<12)|first);
            if(end>to)break;
            at=bits.nextSetBit(end);
        }
    }
    private static final class VoxelQueue {
        long[] items=new long[1024];int head,size;
        boolean empty(){return size==0;}
        void add(long v) {
            if(size==items.length){long[] next=new long[items.length*2];for(int i=0;i<size;i++)next[i]=items[(head+i)%items.length];items=next;head=0;}
            items[(head+size)%items.length]=v;size++;
        }
        long remove(){long v=items[head];head=(head+1)%items.length;size--;return v;}
    }
    public static Position position(SectionKey k,int bit) {return new Position(k.x()*16+(bit&15),k.y()*16+(bit>>8),k.z()*16+((bit>>4)&15));}
}
