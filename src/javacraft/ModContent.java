package javacraft;

import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Declarative adapters. Never load Java classes from the input archive. */
final class ModContent {
    record Ore(int stone,int deep,int tries,int size,int lo,int hi,boolean triangle,float discard) {}
    record Mineral(int id,int min,int max,boolean fortune) {
        Item.Stack draw(Random r,int level){
            int n=min+r.nextInt(max-min+1);
            if(fortune && level>0)n*=1+Math.max(0,r.nextInt(Math.min(255,level)+2)-1);
            return new Item.Stack(id,Math.min(Item.maxStack[id],n));
        }
    }
    static final List<Ore> ores=new ArrayList<>();
    static final Map<Integer,Mineral> minerals=new HashMap<>();
    static final boolean[] oreBlocks=new boolean[Item.MAX];
    static int cube(String key){
        int id=RecipeMods.item(key);
        if(id<FIRST||!Block.exists[id])throw new IllegalArgumentException();
        return id;
    }
    static void ore(String[] t){
        if(t.length!=9||ores.size()>=128)throw new IllegalArgumentException();
        int a=cube(t[1]),b=cube(t[2]),n=Integer.parseInt(t[3]),size=Integer.parseInt(t[4]);
        int lo=Integer.parseInt(t[5]),hi=Integer.parseInt(t[6]),discard=Integer.parseInt(t[8]);
        if(n<1||n>32||size<1||size>48||lo<Chunk.MIN_Y||hi>Chunk.MAX_Y||lo>=hi||discard<0||discard>100)
            throw new IllegalArgumentException();
        ores.add(new Ore(a,b,n,size,lo,hi,t[7].equals("1"),discard*.01f));
        for(int id:new int[]{a,b}){oreBlocks[id]=true;Block.harvest[id]=1;Block.hardness[id]=3f;}
    }
    static void mineral(String[] t){
        if(t.length!=6)throw new IllegalArgumentException();
        int id=cube(t[1]),out=RecipeMods.item(t[2]),min=Integer.parseInt(t[3]),max=Integer.parseInt(t[4]);
        if(out<=0||min<1||max<min||max>Item.maxStack[out])throw new IllegalArgumentException();
        minerals.put(id,new Mineral(out,min,max,t[5].equals("1")));
    }
    static final int FIRST=1536;
    static final byte[] armor=new byte[Item.MAX],tools=new byte[Item.MAX], tier=new byte[Item.MAX];
    static final Map<String,Integer> ids=new LinkedHashMap<>();
    static final Set<String> cubes=new HashSet<>();
    static final Path registry=Path.of("launcher","content-ids.tsv");
    static final String KEY="[a-z0-9_.-]{1,64}:[a-z0-9_./-]{1,128}";
    static final Set<String> suppressed=new HashSet<>();
    static boolean hide(String layer){return suppressed.contains(layer);}
    static void hook(String[] t){
        if(t.length!=2||!Set.of("clouds","weather","totem","hurt","nausea","fire","spyglass","portal","itemname","crosshair").contains(t[1]))
            throw new IllegalArgumentException();
        suppressed.add(t[1]);
    }
    static int armorCount,items,blocks,food,equipment,cooking,skipped;
    static boolean valid(String k){return k.matches(KEY)&&!k.startsWith("minecraft:");}

    static void restore() throws IOException {
        if(!Files.exists(registry))return;
        for(String row:Files.readAllLines(registry)){
            String[] t=row.split("\\t");
            if(t.length!=3 || !valid(t[2]) || ids.containsKey(t[2]) || !t[0].equals(""+(FIRST+ids.size()))
                    || FIRST+ids.size()>=Item.MAX || !Set.of("block","item").contains(t[1]))
                throw new IOException("Invalid content ID registry: "+registry);
            int id=FIRST+ids.size();ids.put(t[2],id);
            Item.name[id]="[Нет мода] "+t[2];Item.maxStack[id]=64;Item.icon[id]=Block.icon[Block.BEDROCK];
            if(t[1].equals("block")){
                cubes.add(t[2]);
                Block.def(id,Item.name[id]).h(-1);
                Block.exists[id]=false;
                Arrays.fill(Block.tex[id],Item.icon[id]);
            }
        }
    }

    static void save() throws IOException {
        if(ids.isEmpty())return;
        Files.createDirectories(registry.getParent());
        var lines=new ArrayList<String>();
        ids.forEach((key,id)->lines.add(id+"\t"+(cubes.contains(key)?"block":"item")+"\t"+key));
        Path tmp=Files.createTempFile(registry.getParent(),"content-",".tmp");
        try {
            Files.write(tmp,lines);
            Files.move(tmp,registry,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
        } finally {Files.deleteIfExists(tmp);}
    }

    static void definitions(Path path) throws IOException {
        if(Files.size(path)>8_000_000)throw new IOException("Adapter too large");
        try(var lines=Files.lines(path)){
            lines.filter(s->s.startsWith("@def ")).forEach(line->{
                try {define(line.split(" "));} catch(IllegalArgumentException ex){skipped++;}
            });
        }
    }

    // @def key kind material nutrition saturation*100 base64-name base64-ARGB
    static void define(String[] t){
        if(t.length!=8||!valid(t[1])||t[6].length()>768||t[7].length()!=1368)throw new IllegalArgumentException();
        String key=t[1],kind=t[2];
        boolean block=kind.equals("block");
        int tool=List.of("pickaxe","axe","shovel","sword","hoe").indexOf(kind);
        int slot=List.of("helmet","chestplate","leggings","boots").indexOf(kind);
        if(!block&&tool<0&&slot<0&&!kind.equals("item"))throw new IllegalArgumentException();
        int mat=Integer.parseInt(t[3]),h=Integer.parseInt(t[4]),s=Integer.parseInt(t[5]);
        if(mat<0||mat>5||h<0||h>20||s<0||s>2000)throw new IllegalArgumentException();
        String name=new String(Base64.getDecoder().decode(t[6]),StandardCharsets.UTF_8).replaceAll("[\\p{Cntrl}§]","").strip();
        byte[] raw=Base64.getDecoder().decode(t[7]);
        if(name.isEmpty()||name.length()>120||raw.length!=1024)throw new IllegalArgumentException();
        int id=ids.getOrDefault(key,FIRST+ids.size());
        if(id>=Item.MAX||Item.exists[id]||(ids.containsKey(key)&&block!=cubes.contains(key)))throw new IllegalArgumentException();
        int tile=Textures.contentTile(key,raw);
        ids.put(key,id);
        Item.key[id]=key; Item.name[id]=name; Item.icon[id]=tile; Item.exists[id]=true; Item.maxStack[id]=64;
        if(block){
            cubes.add(key);
            Block.def(id,name).h(2f).tool(Block.T_PICK);
            Block.key[id]=key;Block.icon[id]=tile;Arrays.fill(Block.tex[id],tile);blocks++;
        }else if(slot>=0){
            armor[id]=(byte)(slot+1);tier[id]=(byte)mat;Item.maxStack[id]=1;
            Item.maxDamage[id]=Item.maxDamage[Item.armor(mat,slot)];armorCount++;
        }else if(tool>=0){
            tools[id]=(byte)(tool+1);tier[id]=(byte)mat;
            Item.maxDamage[id]=Item.maxDamage[Item.tool(mat,tool)];
            Item.maxStack[id]=1;equipment++;
        }else if(h>0){Item.food(id,h,s/100f);food++;}
        else items++;
    }
    static void process(String[] t){
        if(t.length!=5)throw new IllegalArgumentException();
        int in=RecipeMods.item(t[2]),out=RecipeMods.item(t[3]),count=Integer.parseInt(t[4]);
        if(in<=0||out<=0||count<1||count>Item.maxStack[out])throw new IllegalArgumentException();
        if(t[1].equals("stonecutting")){
            int[][] old=Recipes.stonecut.getOrDefault(in,new int[0][]);
            int[][] next=Arrays.copyOf(old,old.length+1);next[old.length]=new int[]{out,count};Recipes.stonecut.put(in,next);
        }else{
            if(count!=1)throw new IllegalArgumentException();
            var book=switch(t[1]){
                case "smelting" -> Recipes.smelt;
                case "blasting" -> Recipes.blastSmelt;
                case "smoking" -> Recipes.smokeSmelt;
                default -> throw new IllegalArgumentException();
            };
            book.put(in,out);
        }
        cooking++;
    }
    static File[] active(){
        var files=new File("mods").listFiles((dir,name)->name.endsWith(".jcm"));
        if(files==null)return new File[0];Arrays.sort(files);return files;
    }
    static void prepare(Path preview) throws IOException {
        restore();
        int saved=ids.size();
        for(File f:active())try{definitions(f.toPath());}catch(IOException ex){System.err.println(f+": "+ex);}
        if(preview==null){if(ids.size()!=saved)save();return;}
        armorCount=items=blocks=food=equipment=cooking=skipped=0;
        definitions(preview);
    }
    static String report(){
        return " armor="+armorCount+" ores="+ores.size()+" hooks="+suppressed.size()+" items="+items+" blocks="+blocks+" food="+food+" tools="+equipment+" processing="+cooking+" skipped="+skipped;
    }
}
