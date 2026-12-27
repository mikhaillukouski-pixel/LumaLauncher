package javacraft;

import static javacraft.Block.*;

/** Stable IDs in the shared item/block namespace. 1200..1232 are items. */
final class Variants {
    static final int WOOD = 1097, HANGING = 1157, BARK = 1168, WALL = 1233, EXTRA_TRIM = 1410, PATTERN = 1414,
            SHAPE = 1260, CUT_SANDSTONE = 1273, CUT_RED = 1274,
            BUTTON = 1275, PLATE = 1276, POT = 1277, SENSOR = 1278, CRAFTER = 1279,
            COPPER = 1300, BANNER = 1372, CHEST_BOAT = 1400;
    static final int POLISHED_TUFF = 1280,
            CHISELED_NETHER_BRICKS = 1281,
            CHISELED_POLISHED_BLACKSTONE = 1282,
            CHISELED_QUARTZ = 1283,
            CHISELED_TUFF = 1284,
            CHISELED_TUFF_BRICKS = 1285,
            POLISHED_BASALT = 1286,
            QUARTZ_BRICKS = 1287,
            CHISELED_RED_SANDSTONE = 1288,
            CUT_SANDSTONE_SLAB = 1289,
            CUT_RED_SLAB = 1290,
            SMOOTH_RED_SANDSTONE = 1291,
            SMOOTH_RED_STAIRS = 1292,
            PITCHER = 1293,
            SMOOTH_RED_SLAB = 1294;
    static final int[] TYPES = {OAK_BUTTON,OAK_PRESSURE_PLATE,OAK_FENCE,OAK_FENCE_GATE,OAK_TRAPDOOR,OAK_SIGN};
    static final int[] LOGS = {SPRUCE_LOG,BIRCH_LOG,JUNGLE_LOG,ACACIA_LOG,DARK_OAK_LOG,
            MANGROVE_LOG,CHERRY_LOG,BAMBOO_BLOCK,CRIMSON_STEM,WARPED_STEM,OAK_LOG};
    static final int[] BOATS = {Item.SPRUCE_BOAT,Item.BIRCH_BOAT,Item.JUNGLE_BOAT,Item.ACACIA_BOAT,
            Item.DARK_OAK_BOAT,Item.MANGROVE_BOAT,Item.CHERRY_BOAT,Item.BAMBOO_RAFT};
    static final int[] WALLS = {ANDESITE,BLACKSTONE,BRICKS,COBBLED_DEEPSLATE,DEEPSLATE_TILES,DIORITE,
            END_STONE_BRICKS,GRANITE,MOSSY_COBBLE,MOSSY_STONE_BRICKS,MUD_BRICKS,NETHER_BRICKS,
            POLISHED_BLACKSTONE_BRICKS,POLISHED_BLACKSTONE,POLISHED_DEEPSLATE,PRISMARINE,
            RED_NETHER_BRICKS,RED_SANDSTONE,SANDSTONE,TUFF_BRICKS,TUFF,POLISHED_TUFF};
    static final int[] SHAPES = {MUD_BRICKS,RED_NETHER_BRICKS,RED_SANDSTONE,SMOOTH_QUARTZ,SMOOTH_SANDSTONE,POLISHED_TUFF};
    static final int[] STAGES = {COPPER_BLOCK,EXPOSED_COPPER,WEATHERED_COPPER,OXIDIZED_COPPER};
    static final int[][] BULB_TILES = new int[4][4];
    static int planks(int i) { return i == 10 ? OAK_PLANKS : DOOR_PLANKS[i]; }
    static int part(int i,int kind) { return i == 10 ? TYPES[kind] : WOOD + 6*i + kind; }
    static final int[] FLOWERS={0,DANDELION,POPPY,CORNFLOWER,OXEYE_DAISY,BLUE_ORCHID,
            ALLIUM,AZURE_BLUET,RED_TULIP,ORANGE_TULIP,WHITE_TULIP,PINK_TULIP,LILY_OF_THE_VALLEY,
            WITHER_ROSE,TORCHFLOWER,FERN};
    static int potted(int meta){ return FLOWERS[meta&15]; }
    static int flowerIndex(int id){
        for(int i=1;i<FLOWERS.length;i++) if(FLOWERS[i]==id)return i;
        return 0;
    }
    static boolean hanging(int id) { return id >= HANGING && id < BARK; }
    static boolean bark(int id) { return id >= BARK && id < BARK+20; }
    static boolean banner(int id) { return id >= BANNER && id < BANNER+16; }
    static int type(int id) {
        if (id >= WOOD && id < HANGING) return TYPES[(id-WOOD)%6];
        if (hanging(id)) return OAK_SIGN;
        if (id == BUTTON) return STONE_BUTTON;
        if (id == PLATE) return STONE_PRESSURE_PLATE;
        if (id >= COPPER && id < BANNER) {
            switch ((id-COPPER)%9) {
                case 7: return OAK_DOOR;
                case 8: return OAK_TRAPDOOR;
            }
        }
        return id;
    }
    static boolean sensor(int id) { return id==SENSOR || id==SCULK_SENSOR; }
    static boolean bulb(int id) { return id==COPPER_BULB || id>=COPPER && id<BANNER && (id-COPPER)%9==5; }
    static int stage(int id) { return id==COPPER_BULB ? 0 : (id-COPPER)/9%4; }
    static String stem(int base) {
        return key[base].replaceFirst("bricks$", "brick").replaceFirst("tiles$", "tile");
    }
    static void copy(int id,int base,String k,String title,int shape) {
        def(id,title).rend(shape).transparent().h(hardness[base]).tool(tool[base],harvest[base]);
        System.arraycopy(tex[base],0,tex[id],0,6);
        icon[id]=icon[base]; key[id]=k;
    }
    static void init() {
        String[] parts={"Кнопка","Нажимная плита","Забор","Калитка","Люк","Табличка"};
        for(int i=0;i<LOGS.length;i++){
            int p=planks(i);
            String wood=key[p].replace("_planks","");
            String material=name[p];
            for(int j=0;j<6 && i<10;j++){
                int id=part(i,j), base=TYPES[j];
                String k=wood+key[base].substring(3);
                B b=def(id,parts[j]+" ("+material+")").tex(j==4?k:key[p]).rend(render[base])
                        .transparent().h(hardness[base]).tool(T_AXE);
                if(!solid[base]) b.nonSolid();
                facing[id]=facing[base]; key[id]=k;
            }
            int h=HANGING+i;
            def(h,"Подвесная табличка ("+material+")").tex(key[p]).rend(R_SIGN).nonSolid().transparent().h(1).tool(T_AXE);
            key[h]=wood+"_hanging_sign";
            if(i==7) continue;
            for(int stripped=0;stripped<2;stripped++){
                int id=BARK+2*(i>7?i-1:i)+stripped;
                int log=stripped==0?LOGS[i]:stripForLog(LOGS[i]);
                def(id,name[log]+" (кора со всех сторон)").h(2).tool(T_AXE);
                java.util.Arrays.fill(tex[id],tex[log][2]); icon[id]=tex[id][2];
                key[id]=(stripped==1?"stripped_":"")+wood+(i==8||i==9?"_hyphae":"_wood");
            }
        }
        def(CUT_SANDSTONE,"Пиленый песчаник").tex("sandstone_top","sandstone_top","cut_sandstone").tool(T_PICK,0).h(0.8f);
        def(CUT_RED,"Пиленый красный песчаник").tex("red_sandstone_top","red_sandstone_top","cut_red_sandstone").tool(T_PICK,0).h(0.8f);
        copy(BUTTON,POLISHED_BLACKSTONE,"polished_blackstone_button","Кнопка из полированного чернита",R_BUTTON);
        copy(PLATE,POLISHED_BLACKSTONE,"polished_blackstone_pressure_plate","Нажимная плита из полированного чернита",R_PRESSURE_PLATE);
        solid[BUTTON]=solid[PLATE]=false;
        String[] names={"Полированный туф","Резные незерские кирпичи","Резной полированный чернит","Резной кварцевый блок",
                "Резной туф","Резные туфовые кирпичи","Полированный базальт","Кварцевые кирпичи","Резной красный песчаник"};
        String[] keys={"polished_tuff","chiseled_nether_bricks","chiseled_polished_blackstone","chiseled_quartz_block",
                "chiseled_tuff","chiseled_tuff_bricks","polished_basalt","quartz_bricks","chiseled_red_sandstone"};
        for(int i=0;i<keys.length;i++){
            String k=keys[i],side=i==6?k+"_side":k;
            String top=Textures.findAsset("block/"+k+"_top.png")!=null?k+"_top":i==8?"red_sandstone_top":side;
            def(POLISHED_TUFF+i,names[i]).tex(top,top,side).tool(T_PICK,0).h(1.5f); key[POLISHED_TUFF+i]=k;
        }
        for(int i=0;i<WALLS.length;i++){
            int b=WALLS[i]; copy(WALL+i,b,stem(b)+"_wall","Ограда ("+name[b]+")",R_WALL);
        }
        for(int i=0;i<SHAPES.length;i++){
            int b=SHAPES[i];
            copy(SHAPE+i*2,b,stem(b)+"_stairs","Ступеньки ("+name[b]+")",R_STAIRS);
            copy(SHAPE+i*2+1,b,stem(b)+"_slab","Плита ("+name[b]+")",R_SLAB);
        }
        copy(CUT_SANDSTONE_SLAB,CUT_SANDSTONE,"cut_sandstone_slab","Плита из пиленого песчаника",R_SLAB);
        copy(CUT_RED_SLAB,CUT_RED,"cut_red_sandstone_slab","Плита из пиленого красного песчаника",R_SLAB);
        def(SMOOTH_RED_SANDSTONE,"Гладкий красный песчаник").tex("red_sandstone_top").h(2).tool(T_PICK,0);
        key[SMOOTH_RED_SANDSTONE]="smooth_red_sandstone";
        copy(SMOOTH_RED_STAIRS,SMOOTH_RED_SANDSTONE,"smooth_red_sandstone_stairs","Ступеньки из гладкого красного песчаника",R_STAIRS);
        copy(SMOOTH_RED_SLAB,SMOOTH_RED_SANDSTONE,"smooth_red_sandstone_slab","Плита из гладкого красного песчаника",R_SLAB);
        def(PITCHER,"Кувшинница").tex("pitcher_crop_top_stage_4").cross().h(0); key[PITCHER]="pitcher_plant";
        initCopper();
        def(POT,"Цветочный горшок").tex("flower_pot").rend(R_CROSS).nonSolid().cutout().h(0); key[POT]="flower_pot";
        copy(SENSOR,SCULK_SENSOR,"calibrated_sculk_sensor","Калиброванный скалк-сенсор",render[SCULK_SENSOR]);
        tex[SENSOR][1]=Textures.get("block/calibrated_sculk_sensor_top");
        def(CRAFTER,"Сборщик").tex("crafter_top","crafter_bottom","crafter_east").front("crafter_north").h(1.5f).tool(T_PICK,0); key[CRAFTER]="crafter";
        for(int i=0;i<16;i++){
            def(BANNER+i,COLOR_NAMES_MASC[i]+" флаг").tex(COLOR_KEYS[i]+"_wool").rend(R_SIGN).nonSolid().transparent().h(1).tool(T_AXE);
            key[BANNER+i]=COLOR_KEYS[i]+"_banner";
        }
    }

    // Nine shapes per oxidation stage, repeated for waxed blocks. Preserve the existing IDs.
    static int copper(int family,int part) {
        if(family<4 && part==0) return STAGES[family];
        if(family==0){
            if(part==1)return CUT_COPPER;
            if(part==2||part==3){
                for(int i=0;i<MASONRY.length;i++) if(MASONRY[i]==CUT_COPPER)return STONE_STAIRS+2*i+part-2;
                throw new IllegalStateException("Missing cut copper shapes");
            }
            if(part==5)return COPPER_BULB;
            if(part==6)return COPPER_GRATE;
        }
        return COPPER+family*9+part;
    }
    static int treatCopper(int id,boolean wax){
        for(int family=0;family<8;family++)for(int part=0;part<9;part++){
            if(copper(family,part)!=id)continue;
            if(wax)return family<4?copper(family+4,part):id;
            return copper(family>=4?family-4:Math.max(0,family-1),part);
        }
        return id;
    }
    static void initCopper(){
        String[] prefix={"","exposed_","weathered_","oxidized_"};
        String[] suffix={"copper","cut_copper","cut_copper_stairs","cut_copper_slab","chiseled_copper","copper_bulb","copper_grate","copper_door","copper_trapdoor"};
        String[] titles={"Медь","Резная медь","Медные ступеньки","Медная плита","Точёная медь","Медная лампа","Медная решётка","Медная дверь","Медный люк"};
        String[] states={""," (потемневшая)"," (состаренная)"," (окисленная)"};
        for(int family=0;family<8;family++){
            int stage=family%4;
            for(int j=0;j<9;j++){
                int id=copper(family,j);
                if(id<COPPER)continue;
                String k=j==0?key[STAGES[stage]]:prefix[stage]+suffix[j];
                String title=titles[j]+states[stage]+(family>=4?" (воск)":"");
                if(j==2||j==3)copy(id,copper(family,1),k,title,j==2?R_STAIRS:R_SLAB);
                else {
                    B b=def(id,title).tool(T_PICK,1).h(3);
                    if(j==7){
                        b.tex(k+"_top",k+"_bottom",k+"_bottom").front(k+"_top").rend(R_DOOR).transparent();
                        facing[id]=false;
                    }else if(j==8)b.tex(k).rend(R_TRAPDOOR).transparent();
                    else if(j==6)b.tex(k).cutout();
                    else b.tex(k);
                }
                key[id]=(family>=4?"waxed_":"")+k;
            }
            String bulb="block/"+prefix[stage]+"copper_bulb";
            BULB_TILES[stage]=new int[]{Textures.get(bulb),Textures.get(bulb+"_lit"),Textures.get(bulb+"_powered"),Textures.get(bulb+"_lit_powered")};
        }
    }
}
