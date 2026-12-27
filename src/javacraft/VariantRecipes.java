package javacraft;

import static javacraft.Block.*;
import static javacraft.Variants.*;
import static javacraft.Recipes.shaped;
import static javacraft.Recipes.shapeless;

final class VariantRecipes {
    // Each group accepts every source colour except the output colour.
    private static final int[][] COLORS={WOOL_BY_COLOR,CARPET_BY_COLOR,BED_BY_COLOR};
    static boolean matches(int group,int id){
        int index=-10-group;
        int[] values=COLORS[index/16];
        if(id==values[index%16])return false;
        for(int v:values)if(v==id)return true;
        return false;
    }
    static int preview(int group){
        int index=-10-group;
        return COLORS[index/16][index%16==0?1:0];
    }
    private static void one(int out,int count,int material,String... shape) {
        shaped(out,count,shape,'X',material);
    }
    private static void cut(int base,int out,int count) {
        int[][] before=Recipes.stonecut.getOrDefault(base,new int[0][]);
        for(int[] row:before)if(row[0]==out)return;
        int[][] next=java.util.Arrays.copyOf(before,before.length+1);
        next[before.length]=new int[]{out,count};
        Recipes.stonecut.put(base,next);
    }
    private static void shapes(int base,int stair,int slab) {
        one(stair,4,base,"X  ","XX ","XXX");
        one(slab,6,base,"XXX");
        cut(base,stair,1); cut(base,slab,2);
    }
    private static int block(String k){
        for(int i=1;i<COUNT;i++)if(k.equals(key[i]))return i;
        throw new IllegalStateException(k);
    }
    static void init() {
        for(int i=0;i<LOGS.length;i++){
            int p=planks(i);
            shapeless(part(i,0),1,p);
            one(part(i,1),1,p,"XX");
            shaped(part(i,2),3,new String[]{"PSP","PSP"},'P',p,'S',Item.STICK);
            shaped(part(i,3),1,new String[]{"SPS","SPS"},'P',p,'S',Item.STICK);
            one(part(i,4),2,p,"XXX","XXX");
            shaped(part(i,5),3,new String[]{"PPP","PPP"," S "},'P',p,'S',Item.STICK);
            shaped(HANGING+i,6,new String[]{"C C","LLL","LLL"},'C',CHAIN,'L',stripForLog(LOGS[i]));
            if(isFlammable(p)){
                for(int j=0;j<6;j++) Recipes.fuel.put(part(i,j),j==0?100:j==5?200:300);
                Recipes.fuel.put(HANGING+i,800);
            }
            if(i==7)continue;
            for(int j=0;j<2;j++){
                int id=BARK+2*(i>7?i-1:i)+j;
                one(id,3,j==0?LOGS[i]:stripForLog(LOGS[i]),"XX","XX");
                shapeless(p,4,id);
                if(isFlammable(p)){Recipes.fuel.put(id,300);Recipes.smelt.put(id,Item.CHARCOAL);}
            }
        }
        for(int i=0;i<BOATS.length;i++){
            shapeless(CHEST_BOAT+i,1,BOATS[i],CHEST);
            Recipes.fuel.put(CHEST_BOAT+i,1200);
        }
        shaped(Item.JUNGLE_BOAT,1,new String[]{"P P","PPP"},'P',JUNGLE_PLANKS);
        for(int c=0;c<16;c++){
            for(int row=0;row<COLORS.length;row++)
                shapeless(COLORS[row][c],1,Item.WHITE_DYE+c,-10-16*row-c);
            shaped(BANNER+c,1,new String[]{"WWW","WWW"," S "},'W',WOOL_BY_COLOR[c],'S',Item.STICK);
            Recipes.fuel.put(BANNER+c,300);
        }
        for(int i=0;i<WALLS.length;i++){
            one(WALL+i,6,WALLS[i],"XXX","XXX"); cut(WALLS[i],WALL+i,1);
        }
        for(int i=0;i<SHAPES.length;i++)shapes(SHAPES[i],SHAPE+2*i,SHAPE+2*i+1);
        one(RED_SANDSTONE,1,RED_SAND,"XX","XX");
        one(CUT_RED,4,RED_SANDSTONE,"XX","XX");
        one(POLISHED_TUFF,4,TUFF,"XX","XX");
        one(TUFF_BRICKS,4,POLISHED_TUFF,"XX","XX");
        one(POLISHED_BASALT,4,BASALT,"XX","XX");
        one(QUARTZ_BRICKS,4,QUARTZ_BLOCK,"XX","XX");
        one(BUTTON,1,POLISHED_BLACKSTONE,"X");
        one(PLATE,1,POLISHED_BLACKSTONE,"XX");
        int[] chiseled={CHISELED_NETHER_BRICKS,CHISELED_POLISHED_BLACKSTONE,CHISELED_QUARTZ,CHISELED_TUFF,CHISELED_TUFF_BRICKS,CHISELED_RED_SANDSTONE,CHISELED_SANDSTONE,CHISELED_DEEPSLATE,PURPUR_PILLAR};
        String[] source={"nether_brick","polished_blackstone","quartz","tuff","tuff_brick","red_sandstone","sandstone","cobbled_deepslate","purpur"};
        for(int j=0;j<source.length;j++)one(chiseled[j],1,block(source[j]+"_slab"),"X","X");
        shapes(CHISELED_SANDSTONE,SANDSTONE_STAIRS,SANDSTONE_SLAB);
        shapes(CHISELED_RED_SANDSTONE,SHAPE+4,SHAPE+5);
        shapes(PURPUR_PILLAR,PURPUR_STAIRS,PURPUR_SLAB);
        shapes(QUARTZ_PILLAR,QUARTZ_STAIRS,QUARTZ_SLAB);
        shapes(CHISELED_QUARTZ,QUARTZ_STAIRS,QUARTZ_SLAB);
        for(int f=0;f<8;f++){
            int base=copper(f,0),cutBlock=copper(f,1);
            if(f!=0){
                one(cutBlock,4,base,"XX","XX");
                shapes(cutBlock,copper(f,2),copper(f,3));
            }
            cut(base,cutBlock,4); cut(base,copper(f,2),4); cut(base,copper(f,3),8);
            one(copper(f,4),1,copper(f,3),"X","X");
            shaped(copper(f,5),4,new String[]{" C ","CBC"," R "},'C',base,'B',Item.BLAZE_ROD,'R',Item.REDSTONE);
            one(copper(f,6),4,base," X ","X X"," X ");
            if(f<4)for(int j=0;j<9;j++)shapeless(copper(f+4,j),1,copper(f,j),Item.HONEYCOMB);
        }
        one(copper(0,7),3,Item.COPPER_INGOT,"XX","XX","XX");
        one(copper(0,8),2,Item.COPPER_INGOT,"XXX","XXX");
        one(POT,1,Item.BRICK,"X X"," X ");
        shaped(SENSOR,1,new String[]{" A ","ASA"},'A',Item.AMETHYST_SHARD,'S',SCULK_SENSOR);
        shaped(CRAFTER,1,new String[]{"III","ICI","RDR"},'I',Item.IRON_INGOT,'C',CRAFTING_TABLE,'R',Item.REDSTONE,'D',DROPPER);
        one(DECORATED_POT,1,Item.BRICK," X ","X X"," X ");
        one(DRIPSTONE_BLOCK,1,POINTED_DRIPSTONE,"XX","XX");
        one(Item.LEATHER,1,Item.RABBIT_HIDE,"XX","XX");
        one(MAGMA_BLOCK,1,Item.MAGMA_CREAM,"XX","XX");
        one(MELON,1,Item.MELON_SLICE,"XXX","XXX","XXX");
        one(NETHER_WART_BLOCK,1,Item.NETHER_WART,"XXX","XXX","XXX");
        one(PACKED_ICE,1,ICE,"XXX","XXX","XXX");
        one(BLUE_ICE,1,PACKED_ICE,"XXX","XXX","XXX");
        shaped(COARSE_DIRT,4,new String[]{"DG","GD"},'D',DIRT,'G',GRAVEL);
        shaped(JACK_O_LANTERN,1,new String[]{"P","T"},'P',CARVED_PUMPKIN,'T',TORCH);
        shapeless(MUDDY_MANGROVE_ROOTS,1,MUD,MANGROVE_ROOTS);
        shapeless(Item.ORANGE_DYE,1,TORCHFLOWER);
        shapeless(Item.RED_DYE,1,Item.BEETROOT);
        shapeless(Item.FIRE_CHARGE,3,Item.GUNPOWDER,Item.BLAZE_POWDER,Item.CHARCOAL);
        shapeless(Item.HONEY_BOTTLE,4,HONEY_BLOCK,Item.GLASS_BOTTLE,Item.GLASS_BOTTLE,Item.GLASS_BOTTLE,Item.GLASS_BOTTLE);
        shapeless(Item.RABBIT_STEW,1,Item.COOKED_RABBIT,Item.CARROT,Item.BAKED_POTATO,Item.RED_MUSHROOM,Item.BOWL);
        one(SNOW_LAYER,6,SNOW_BLOCK,"XXX");
        one(CUT_SANDSTONE_SLAB,6,CUT_SANDSTONE,"XXX");
        one(CUT_RED_SLAB,6,CUT_RED,"XXX");
        one(SANDSTONE_STAIRS,4,CUT_SANDSTONE,"X  ","XX ","XXX");
        one(SHAPE+4,4,CUT_RED,"X  ","XX ","XXX");
        Recipes.smelt.put(RED_SANDSTONE,SMOOTH_RED_SANDSTONE);
        shapes(SMOOTH_RED_SANDSTONE,SMOOTH_RED_STAIRS,SMOOTH_RED_SLAB);
        shapeless(Item.CYAN_DYE,2,PITCHER);
        shapeless(Item.COPPER_INGOT,9,copper(4,0));
        int[] patterns={Item.CREEPER_HEAD,OXEYE_DAISY,Item.ENCHANTED_GOLDEN_APPLE,Item.WITHER_SKELETON_SKULL};
        for(int i=0;i<4;i++) {
            shapeless(PATTERN+i,1,Item.PAPER,patterns[i]);
            shaped(EXTRA_TRIM+i,2,new String[]{"DTD","DBD","DDD"},'T',EXTRA_TRIM+i,'D',Item.DIAMOND,'B',TERRACOTTA);
        }
        shaped(Item.BOLT_TRIM,2,new String[]{"DTD","DBD","DDD"},'T',Item.BOLT_TRIM,'D',Item.DIAMOND,'B',copper(4,0));
        int[] bases={COBBLESTONE,SANDSTONE,END_STONE,NETHERRACK,COBBLESTONE,COBBLED_DEEPSLATE,
                BLACKSTONE,PURPUR_BLOCK,PRISMARINE,COBBLESTONE,COBBLED_DEEPSLATE,MOSSY_COBBLE,Item.BREEZE_ROD,COPPER_BLOCK,NETHERRACK};
        for(int i=0;i<bases.length;i++){
            int template=i==14?Item.NETHERITE_UPGRADE_TEMPLATE:Item.COAST_TRIM+i;
            shaped(template,2,new String[]{"DTD","DBD","DDD"},'T',template,'D',Item.DIAMOND,'B',bases[i]);
        }
    }
}
