package javacraft;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL11.*;
import java.nio.ByteBuffer;
public final class MenuMotionTest {
    static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
    static int red(int x, int y){
        ByteBuffer b=org.lwjgl.BufferUtils.createByteBuffer(4);
        glReadPixels(x,Main.height-1-y,1,1,GL_RGBA,GL_UNSIGNED_BYTE,b);
        return b.get(0)&255;
    }
    static void clear(float value){
        glClearColor(value,0,0,1);
        glClear(GL_COLOR_BUFFER_BIT);
    }
    public static void main(String[] args) throws Exception {
        check(glfwInit(),"glfw");
        glfwWindowHint(GLFW_VISIBLE,GLFW_FALSE);
        Main.width=640;Main.height=480;Settings.guiScale=1;
        long win=glfwCreateWindow(640,480,"menu",0,0);
        glfwMakeContextCurrent(win);
        org.lwjgl.opengl.GL.createCapabilities();
        Block.init();Item.init();Recipes.init();Font.init();
        UI ui=new UI();ui.init();Textures.upload();
        for(int fps:new int[]{30,60,144,240}){
            double dt=1.0/fps;
            clear(0);ui.beginPage(UI.SCR_LOADING,dt);ui.endPage(UI.SCR_LOADING);
            int base=0,mid=0,bright=0;
            for(int i=0;i<=fps/3;i++){
                Input.mouseX=i==0?0:80;Input.mouseY=22;
                clear(0);ui.beginPage(UI.SCR_TITLE,dt);
                check(!ui.mcButton("Test",20,20,160,20,false),"hover click");
                ui.endPage(UI.SCR_TITLE);
                if(i==0)base=red(80,20);
                if(i==1)mid=red(80,20);
                bright=red(80,20);
            }
            System.out.printf("fps %d hover %d %d %d%n",fps,base,mid,bright);
            check(base<mid && mid<bright,"hover blend");
            clear(0);ui.beginPage(UI.SCR_TITLE,dt);
            check(ui.mcButton("Test",20,20,160,20,true),"instant click");
            check(!ui.mcButton("Test",20,20,160,20,true,false),"disabled");
            ui.endPage(UI.SCR_OPTIONS);
            int last=-1,frames=0;
            for(int i=0;i<=fps/4;i++){
                clear(1);ui.beginPage(UI.SCR_OPTIONS,dt);ui.endPage(UI.SCR_OPTIONS);
                int r=red(5,5);
                check(r>=last,"fade direction");
                if(r<255)frames++;
                last=r;
            }
            System.out.println("transition ms "+frames*1000/fps);
            check(last==255 && Math.abs(frames*dt-.210)<dt+.005,"timing");
            // Reverse mid-fade without a click event. The first frame must match the last composite.
            for(int i=0;i<=fps/12;i++){
                clear(0);ui.beginPage(UI.SCR_TITLE,dt);ui.endPage(UI.SCR_TITLE);
            }
            int interrupted=red(5,5);
            clear(1);ui.beginPage(UI.SCR_OPTIONS,dt);ui.endPage(UI.SCR_OPTIONS);
            check(interrupted>0 && interrupted<255 && Math.abs(red(5,5)-interrupted)<=1,"reverse");
            Settings.transitionMode=0;
            clear(0);ui.beginPage(UI.SCR_TITLE,dt);ui.endPage(UI.SCR_TITLE);
            check(red(5,5)==0,"transitions off");
            Settings.transitionMode=2;
            for(int i=0;i<8;i++){
                int page=i%2==0?UI.SCR_PLAY:UI.SCR_PAUSE;
                clear(.2f);ui.beginPage(page,dt);ui.endPage(page);
            }
            check(glGetError()==GL_NO_ERROR,"GL");
        }
        ui.beginPage(UI.SCR_LOADING,.02);ui.endPage(UI.SCR_LOADING);
        Settings.guiScale=2;
        for(int frame=0;frame<50;frame++){
            glClearColor(.105f,.077f,.15f,1);
            glClear(GL_COLOR_BUFFER_BIT);
            ui.beginPage(UI.SCR_PLAY,1.0/60);
            ui.drawBossBar("dragon","Дракон Края",6,1,"purple");
            ui.drawBossBar("wither","Иссушитель",25,frame<2?.88f:.66f,"pink");
            ui.drawBossBar("guardian","Древний страж",44,.025f,"blue");
            ui.endPage(UI.SCR_PLAY);
            if(frame==4) {
                check(red(402,74)>160,"damage trail");
                if(args.length!=0) {
                    ByteBuffer buf=org.lwjgl.BufferUtils.createByteBuffer(640*150*4);
                    glReadPixels(0,330,640,150,GL_RGBA,GL_UNSIGNED_BYTE,buf);
                    java.awt.image.BufferedImage image=new java.awt.image.BufferedImage(640,150,1);
                    for(int y=0;y<150;y++)for(int x=0;x<640;x++) {
                        int k=((149-y)*640+x)*4;
                        image.setRGB(x,y,((buf.get(k)&255)<<16)|((buf.get(k+1)&255)<<8)|(buf.get(k+2)&255));
                    }
                    javax.imageio.ImageIO.write(image,"png",new java.io.File(args[0]));
                }
            }
        }
        check(red(402,74)<160,"trail cleared");
        check(glGetError()==GL_NO_ERROR,"boss GL");
        ui.shutdown();Font.shutdown();glfwDestroyWindow(win);glfwTerminate();
    }
}
