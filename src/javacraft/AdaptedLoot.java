package javacraft;
import java.util.*;

final class AdaptedLoot {
    private record Entry(int item, int weight, int min, int max) {}
    record Table(List<Entry> entries, int total) {
        Item.Stack draw(Random random) {
            int roll=random.nextInt(total);
            for (Entry e:entries) {
                if ((roll-=e.weight)<0) {
                    int n=e.min+random.nextInt(e.max-e.min+1);
                    return n==0 ? null : new Item.Stack(e.item,n);
                }
            }
            throw new IllegalStateException();
        }
    }
    static final Map<Integer,Table> blocks=new HashMap<>(), mobs=new HashMap<>();
    // A table replaces one native drop only when every entry can be resolved.
    static void register(String[] words) {
        if (words.length<6 || words.length>258 || (words.length-2)%4!=0) throw new IllegalArgumentException();
        int source;
        boolean block=words[0].equals("@block");
        if (block) {
            source=RecipeMods.item(words[1]);
            if (source<=0 || source>=Block.COUNT || !Block.exists[source]) throw new IllegalArgumentException();
        } else {
            var spec=MobRegistry.byKey(words[1]);
            if (spec==null) throw new IllegalArgumentException();
            source=spec.id;
        }
        int total=0;
        List<Entry> entries=new ArrayList<>();
        for(int i=2;i<words.length;i+=4){
            int id=RecipeMods.item(words[i]),weight=Integer.parseInt(words[i+1]);
            int min=Integer.parseInt(words[i+2]),max=Integer.parseInt(words[i+3]);
            if(id<=0||weight<1||weight>1000000||min<0||max<min||max>Item.maxStack[id])throw new IllegalArgumentException();
            entries.add(new Entry(id,weight,min,max));total+=weight;
        }
        (block?blocks:mobs).put(source,new Table(entries,total));
    }
}
