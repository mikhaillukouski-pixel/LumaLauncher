package javacraft;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL33.*;

public final class FlightTest {
    static void check(boolean b,String msg){if(!b)throw new AssertionError(msg);}
    static void flight(boolean crystals) {
        World w=new World("test",42,0);
        w.saveEnabled=false; w.dimension=2;
        Player p=new Player(); p.y=63; p.x=6;
        Entities e=new Entities();e.rand.setSeed(42);
        if(crystals)e.spawnEndCrystalsForEnd();
        Entities.Mob m=e.spawnMob(Entities.MOB_ENDER_DRAGON,w,.5,95,.5);
        int shots=0;
        int phases=0, landed=0, approaches=0;
        double maxRadius=0;
        for(int i=0;i<6500;i++){
            int old=m.dragonPhase;
            float yaw=m.yaw;
            m.ageTicks++;
            if(m.attackCooldown>0)m.attackCooldown--;
            MobAI.tickDragon(e,w,p,m,true,Math.hypot(Math.hypot(m.x-p.x,m.z-p.z),m.y-p.y));
            if(!e.projectiles.isEmpty()){
                var ball=e.projectiles.get(0);
                check(Math.hypot(ball.x-m.x,ball.z-m.z)>7,"mouth");
                shots++;e.projectiles.clear();
            }
            phases |= 1<<m.dragonPhase;
            if(old!=2 && m.dragonPhase==2)approaches++;
            if(old!=3 && m.dragonPhase==3)landed++;
            m.x+=m.vx;m.y+=m.vy;m.z+=m.vz;
            double radius=Math.hypot(m.x-.5,m.z-.5);
            maxRadius=Math.max(radius,maxRadius);
            check(i==0 || Math.abs(yaw-m.yaw)<.081,"turn");
            check(radius<80 && m.y>66 && m.y<110,"bounds");
            if(old==3 && m.dragonPhase==3)check(radius<1,"perch");
        }
        System.out.println("crystals="+crystals+" radius="+maxRadius+" landed="+landed+"/"+approaches+" phases="+phases);
        check(shots>0,"attack");
        check((phases&31)==31 && landed>=3 && approaches-landed<=1,"cycle");
        check(crystals?maxRadius>53:maxRadius<46,"orbit");
    }
    static int frame(UI ui,int page,int fps,int slot){
        glClearColor(0,0,0,1);glClear(GL_COLOR_BUFFER_BIT);
        ui.beginPage(page,1.0/fps);
        float pos=ui.hotbarPosition(slot);
        check(pos>=0 && pos<=8,"slot range");
        if(page!=UI.SCR_PLAY){
            ui.beginPanel();
            check(glCheckFramebufferStatus(GL_DRAW_FRAMEBUFFER)==GL_FRAMEBUFFER_COMPLETE,"fbo");
            ui.rect(240,150,160,160,0xffffffff);
        }
        ui.endPage(page);
        return MenuMotionTest.red(320,210);
    }
    public static void main(String[] args) {
        check(glfwInit(),"glfw");
        glfwWindowHint(GLFW_VISIBLE,GLFW_FALSE);
        Main.width=640;Main.height=480;Settings.guiScale=1;
        long win=glfwCreateWindow(640,480,"flight",0,0);
        glfwMakeContextCurrent(win);
        org.lwjgl.opengl.GL.createCapabilities();
        Block.init();Item.init();Recipes.init();Font.init();
        UI ui=new UI();ui.init();Textures.upload();
        Settings.difficulty=2;flight(false);flight(true);
        for(int fps:new int[]{30,60,144,240}){
            double dt=1.0/fps;
            ui.beginPage(UI.SCR_PLAY,dt);ui.hotbarPosition(0);ui.endPage(UI.SCR_PLAY);
            ui.beginPage(UI.SCR_PLAY,dt);float start=ui.hotbarPosition(8);ui.endPage(UI.SCR_PLAY);
            check(start>0 && start<8,"slot movement");
            for(int i=0;i<fps/5;i++){
                ui.beginPage(UI.SCR_PLAY,dt);start=ui.hotbarPosition(3);ui.endPage(UI.SCR_PLAY);
            }
            check(start==3,"retarget");
            for(int page:new int[]{UI.SCR_INV,UI.SCR_CHEST,UI.SCR_ENDER_CHEST,
                    UI.SCR_CRAFT,UI.SCR_FURNACE,UI.SCR_VILLAGER,UI.SCR_BOOK,UI.SCR_ENCHANT}){
                int last=0;
                for(int i=0;i<fps/4;i++){
                    int v=frame(ui,page,fps,3);
                    check(v>=last && (i!=0 || v<255),"open "+v);last=v;
                }
                check(last==255,"opaque");
                for(int i=0;i<fps/4;i++){
                    int v=frame(ui,UI.SCR_PLAY,fps,3);
                    check(v<=last && (i!=0 || v>0),"close");last=v;
                }
                check(last==0,"closed");
            }
            check(glGetError()==GL_NO_ERROR,"GL error");
            System.out.println(fps+" fps OK");
        }
        glfwDestroyWindow(win);glfwTerminate();
    }
}
