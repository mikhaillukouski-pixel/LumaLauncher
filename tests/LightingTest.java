package javacraft;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL33.*;
import java.util.Arrays;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
public class LightingTest {
 static World w;
 static void put(int x,int y,int z,int id){w.getChunk(x>>4,z>>4).set(x&15,y,z&15,id);}
 static void tree(int x,int z){
  for(int y=68;y<=71;y++)for(int i=-2;i<=2;i++)for(int j=-2;j<=2;j++)
   if(i*i+j*j<= (y==71?2:6))put(x+i,y,z+j,Block.OAK_LEAVES);
  for(int y=64;y<=69;y++)put(x,y,z,Block.OAK_LOG);
 }
 static BufferedImage shot(Renderer r, Player p,String name,File dir)throws Exception{
  int width=Main.width,height=Main.height;
  glViewport(0,0,width,height);
  r.renderWorld(w,p,new Entities(),null,1f,.016f,false);
  var b=org.lwjgl.BufferUtils.createByteBuffer(width*height*4);
  glReadPixels(0,0,width,height,GL_RGBA,GL_UNSIGNED_BYTE,b);
  int err=glGetError();if(err!=0)throw new AssertionError("GL "+err);
  var img=new BufferedImage(width,height,BufferedImage.TYPE_INT_RGB);
  for(int y=0;y<height;y++)for(int x=0;x<width;x++){
   int i=((height-y-1)*width+x)*4;
   img.setRGB(x,y,((b.get(i)&255)<<16)|((b.get(i+1)&255)<<8)|(b.get(i+2)&255));
  }
  ImageIO.write(img,"png",new File(dir,name+".png"));return img;
 }
 public static void main(String[] args)throws Exception{
  var dir=new File(args[0]);dir.mkdirs();
  if(!glfwInit())throw new AssertionError();
  glfwWindowHint(GLFW_VISIBLE,GLFW_FALSE);glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR,3);glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR,3);
  glfwWindowHint(GLFW_OPENGL_PROFILE,GLFW_OPENGL_CORE_PROFILE);
  Main.width=960;Main.height=540;
  Main.window=glfwCreateWindow(960,540,"lighting",0,0);glfwMakeContextCurrent(Main.window);org.lwjgl.opengl.GL.createCapabilities();
  Settings.resourcePack="default";Settings.shaderPack="default";Settings.renderDistance=6;Settings.fov=65;Settings.brightness=.65f;
  Block.init();Item.init();Recipes.init();var r=new Renderer();r.init();Textures.upload();
  w=new World("lighting-test",42L,0);w.saveEnabled=false;
  try{
   for(int a=-3;a<=2;a++)for(int b=-4;b<=1;b++){
    var c=new Chunk(a,b);w.chunks.put(World.chunkKey(a,b),c);c.generated=c.lit=true;Arrays.fill(c.light,(byte)240);
    for(int i=0;i<16;i++)for(int j=0;j<16;j++){
     int x=a*16+i,z=b*16+j;
     boolean wet=z>-9&&x>-8+Math.sin(z*.6)*2&&x<10+Math.cos(z*.4)*3&&z<14;
     int top=wet?60:64+(int)Math.max(0,(-z-16)*(.23+.15*Math.sin(x*.31)) +Math.sin(z*.24)*2);
     for(int y=58;y<=top;y++)c.set(i,y,j,y==top?(wet?Block.SAND:Block.GRASS):Block.DIRT);
     if(wet)for(int y=61;y<=63;y++)c.set(i,y,j,Block.WATER);
    }
   }
   for(int x=-37;x<38;x+=5)tree(x,-14-(x*x%5));
   tree(-7,-10);tree(9,-10);tree(-12,1);tree(14,3);tree(12,-5);
   for(int x=-4;x<=4;x++)for(int z=-16;z<=-10;z++){
    for(int y=65;y<=68;y++)put(x,y,z,Math.abs(x)==4?Block.OAK_LOG:(y==67&&Math.abs(x)==2?Block.GLASS:Block.OAK_PLANKS));
    for(int y=69;y<=72-Math.abs(x);y++)put(x,y,z,Block.BRICKS);
   }
   for(int x=-5;x<=5;x++)for(int z=-17;z<=-9;z++)put(x,73-Math.abs(x),z,Block.BRICKS);
   for(int z=-9;z<1;z++)for(int x=4;x<=6;x++)put(x,64,z,Block.OAK_PLANKS);
   for(int z=-8;z<=0;z+=4)for(int x:new int[]{4,6})for(int y=61;y<=65;y++)put(x,y,z,Block.OAK_LOG);
   for(var c:w.chunks.values())w.rebuildSync(c);
   var p=new Player();p.x=p.prevX=0;p.y=p.prevY=66;p.z=p.prevZ=11;p.pitch=-.155f;
   w.time=2700;var before=shot(r,p,"off",dir);Settings.shaderPack="luma";var after=shot(r,p,"on",dir);
   int changed=0;for(int y=0;y<540;y++)for(int x=0;x<960;x++)if(before.getRGB(x,y)!=after.getRGB(x,y))changed++;
   if(changed<5000)throw new AssertionError("No visible change");
   w.time=9600;shot(r,p,"evening",dir);w.time=18000;Main.width=640;Main.height=360;shot(r,p,"night",dir);
   System.out.println("OK lighting, resize, night, changed pixels "+changed);
  }finally{w.close();r.shutdown();VisualPacks.close();glfwDestroyWindow(Main.window);glfwTerminate();}
 }
}
