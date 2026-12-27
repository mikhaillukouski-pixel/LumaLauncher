package javacraft;

import java.util.Arrays;

public final class CaveGenerationTest {
    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    public static void main(String[] args) {
        Block.init();
        Item.init();
        // Humid or inland regions must still have ordinary stone between cave biomes.
        WorldGen inland = new WorldGen(1798310702364L, 0, 0, false);
        int covered = 0, spikes = 0;
        for (int cx = -8; cx < 8; cx++) {
            Chunk chunk = new Chunk(cx, 0);
            inland.generate(chunk);
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                boolean found = false;
                for (int y = -55; y <= 72; y++) {
                    int block = chunk.get(x, y, z);
                    if (block == Block.DRIPSTONE_BLOCK) found = true;
                    if (block == Block.POINTED_DRIPSTONE) spikes++;
                }
                if (found) covered++;
            }
        }
        check(covered > 0 && covered < 2048 && spikes > 0 && spikes < 1024, "dripstone coverage");
        long[] seeds = {42, 1234567, 891, 777};
        int air = 0, water = 0, lava = 0, seams = 0, interior = 0;
        int dryStone = 0, special = 0;
        for (long seed : seeds) {
            WorldGen gen = new WorldGen(seed, 0, 0, false);
            check(gen.biomeSource.lookup(0,.7,0,0,.5,0)==WorldGen.BIOME_LUSH_CAVES,"lush");
            check(gen.biomeSource.lookup(0,0,.7,0,.5,0)==WorldGen.BIOME_DRIPSTONE_CAVES,"dripstone");
            check(gen.biomeSource.lookup(0,0,0,-.7,1,0)==WorldGen.BIOME_DEEP_DARK,"deep dark");
            check(gen.biomeSource.lookup(0,0,0,0,.65,0)<WorldGen.BIOME_LUSH_CAVES,"stone");
            Chunk first = null;
            for (int cz=-3;cz<3;cz++) {
                Chunk previous = null;
                for (int cx=-3;cx<3;cx++) {
                    Chunk c = new Chunk(cx,cz);
                    gen.generate(c);
                    if (first==null) first=c;
                    for (int z=0;z<16;z++) for (int x=0;x<16;x++) {
                        check(c.get(x,-64,z)==Block.BEDROCK,"bedrock");
                        for (int y=-59;y<=45;y++) {
                            int id=c.get(x,y,z);
                            if (id==Block.LAVA) lava++;
                            if (id==Block.WATER) water++;
                            if (id==Block.AIR) {
                                air++;
                                check(y>WorldGen.LAVA_ZONE_MAX_Y,"deep air");
                                int floor=c.get(x,y-1,z);
                                if (floor==Block.STONE || floor==Block.DEEPSLATE) dryStone++;
                                if (floor==Block.MOSS_BLOCK || floor==Block.DRIPSTONE_BLOCK) special++;
                            }
                            if (previous!=null && x==0) {
                                if ((id==Block.AIR)!=(previous.get(15,y,z)==Block.AIR)) seams++;
                                if ((c.get(7,y,z)==Block.AIR)!=(c.get(8,y,z)==Block.AIR)) interior++;
                            }
                        }
                    }
                    previous=c;
                }
            }
            Chunk repeat = new Chunk(-3,-3);
            gen.generate(repeat);
            check(Arrays.equals(first.blocks,repeat.blocks) && Arrays.equals(first.meta,repeat.meta),"repeatability");
        }
        System.out.printf("air %d water %d lava %d stone floors %d decorated %d edge changes %d interior %d%n",
                air, water, lava, dryStone, special, seams, interior);
        check(seams < interior*1.35 && seams > interior*.65,"chunk seams");
        check(water>0 && lava>0 && air>water*2 && dryStone>special,"cave distribution");
    }
}
