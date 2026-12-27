package javacraft;
import java.io.*;
import java.util.*;
import java.nio.charset.StandardCharsets;

public final class GeneratedContentTest {
    static void check(boolean value, String test) { if (!value) throw new AssertionError(test); }
    static int add(String key, String kind) {
        byte[] raw=new byte[1024]; Arrays.fill(raw,(byte)255);
        String line="@def demo:"+key+" "+kind+" 2 "+(key.equals("fruit")?"3 120":"0 0")+" "+
                Base64.getEncoder().encodeToString(key.getBytes(StandardCharsets.UTF_8))+" "+
                Base64.getEncoder().encodeToString(raw);
        ModContent.define(line.split(" "));
        return RecipeMods.item("demo:"+key);
    }
    public static void main(String[] args) throws Exception {
        Block.init();Item.init();Recipes.init();
        int metal=add("metal","item"), fruit=add("fruit","item"), ore=add("ore","block");
        int sword=add("sword","sword"), chest=add("chestplate","chestplate");
        check(Item.isTool(sword) && Item.attackDamage(sword)>1,"tool");
        check(Item.armorSlot(chest)==1 && Item.armorDefense(chest)>0,"armor");
        check(Item.food[fruit]==3 && Item.edible[fruit],"food");
        check(Block.isFullCube(ore) && Textures.pixels(Block.icon[ore])[0]==-1,"cube");
        ModContent.process("@process smelting demo:ore demo:metal 1".split(" "));
        check(Recipes.smelt.get(ore)==metal,"smelting");
        ModContent.hook("@hide hurt".split(" "));
        check(ModContent.hide("hurt")&&!ModContent.hide("weather"),"hook");
        ModContent.ore("@ore demo:ore demo:ore 2 4 -40 -10 1 0".split(" "));
        check(Block.isOre(ore),"ore");
        var buffer=new ByteArrayOutputStream();
        World.writeStack(new DataOutputStream(buffer),new Item.Stack(sword,1,23));
        var result=World.readStack(new DataInputStream(new ByteArrayInputStream(buffer.toByteArray())),21);
        check(result.id==sword && result.damage==23,"stack round trip");
        System.out.println("OK generated content");
    }
}
