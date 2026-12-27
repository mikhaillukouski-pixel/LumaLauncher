package javacraft;

import java.nio.file.*;
import java.util.*;

public final class RecipeMods {
    static int item(String key) {
        if (key.equals("_")) return 0;
        if (key.equals("#minecraft:planks")) return Recipes.ANY_PLANKS;
        if (key.equals("#minecraft:logs")) return Recipes.ANY_LOG;
        if (key.equals("#c:wood_sticks") || key.equals("#forge:rods/wooden")) return Item.STICK;
        if (ModContent.valid(key)) {
            Integer id=ModContent.ids.get(key);
            if(id==null||!Item.exists[id])throw new IllegalArgumentException();
            return id;
        }
        if (!key.matches("(minecraft:)?[a-z0-9_]+")) throw new IllegalArgumentException();
        String id = key.replace("minecraft:", "");
        for (int i = 1; i < Item.MAX; i++)
            if (Item.exists[i] && (id.equals(Item.key[i]) || key.equals(Item.key[i]))) return i;
        throw new IllegalArgumentException();
    }

    static int read(Path file) throws Exception {
        if (Files.size(file) > 8000000) return 0;
        int n = 0;
        for (String line : Files.readAllLines(file)) {
            try {
                String[] t = line.split(" ");
                if(t[0].equals("@def"))continue;
                if(t[0].equals("@ore")){ModContent.ore(t);continue;}
                if(t[0].equals("@mineral")){ModContent.mineral(t);continue;}
                if(t[0].equals("@hide")){ModContent.hook(t);continue;}
                if(t[0].equals("@process")){ModContent.process(t);continue;}
                if(t[0].equals("@block") || t[0].equals("@mob")) {
                    AdaptedLoot.register(t);
                    continue;
                }
                int id = item(t[0]), count = Integer.parseInt(t[1]);
                if (id <= 0 || count < 1 || count > Item.maxStack[id]) continue;
                Recipes.R r = new Recipes.R();
                r.w = Integer.parseInt(t[2]);
                r.h = Integer.parseInt(t[3]);
                r.shapeless = r.w == 0;
                if (t.length < 5 || t.length > 13 || r.w < 0 || r.w > 3 || r.h < 0 || r.h > 3
                        || (!r.shapeless && r.w*r.h != t.length-4)) continue;
                r.in = new int[t.length-4];
                boolean any = false;
                for (int i=0; i<r.in.length; i++) {
                    r.in[i] = item(t[i+4]);
                    if (r.shapeless && r.in[i]==0) throw new IllegalArgumentException();
                    any |= r.in[i]!=0;
                }
                if (!any) continue;
                r.out = new Item.Stack(id, count);
                Recipes.list.add(n++, r);
            } catch (IllegalArgumentException | IndexOutOfBoundsException ignored) {ModContent.skipped++;}
        }
        return n;
    }

    static void load() {
        try {ModContent.prepare(null);} catch(java.io.IOException ex){throw new IllegalStateException("Cannot preserve mod content IDs",ex);}
        var files = ModContent.active();
        if (files == null) return;
        Arrays.sort(files);
        for (var file : files) {
            try { System.out.println(file.getName()+" recipes "+read(file.toPath())); }
            catch (Exception ex) { System.err.println(ex); }
        }
    }

    public static void main(String[] args) throws Exception {
        Block.init();
        Item.init();
        if (args.length == 0) load();
        else {
            Path path=Path.of(args[0]);ModContent.prepare(path);
            System.out.println("recipes="+read(path)+" loot="+(AdaptedLoot.blocks.size()+AdaptedLoot.mobs.size())+ModContent.report());
        }
    }
}
