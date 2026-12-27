package javacraft;

import java.io.*;
import java.util.zip.*;
import java.nio.file.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import static org.lwjgl.opengl.GL33.*;

final class VisualPacks {
    private static ZipFile archive;
    private static Path directory;
    private static String prefix;
    private static boolean initialized;
    private static GL.Shader pass;
    private static int vao, texture, width, height;
    private static final float[] profile=new float[6];

    private static Path pack(String dir,String name){
        if(name==null || name.equals("default") || name.isBlank() || name.contains("/") || name.contains("\\")
            || name.contains(":") || name.equals("..") || name.equals("."))return null;
        return Path.of(dir,name);
    }
    private static void init(){
        initialized=true;
        try{
            Path selected=pack("resourcepacks",Settings.resourcePack);
            if(selected!=null && Files.isDirectory(selected)){
                directory=selected.resolve("assets/minecraft/textures");
            }else if(selected!=null && Files.size(selected)<=100000000){
                archive=new ZipFile(selected.toFile());
                String base="assets/minecraft/textures/";
                prefix=archive.stream().map(ZipEntry::getName)
                    .filter(n->(n.startsWith(base)||n.contains("/"+base))&&n.endsWith(".png"))
                    .map(n->n.substring(0,n.indexOf(base)+base.length()))
                    .min(java.util.Comparator.comparingInt(String::length)).orElse(base);
            }
        }catch(Exception e){System.err.println("Texture pack: "+e);}
    }

    static BufferedImage image(String path){
        if(!initialized)init();
        if(directory==null && archive==null)return null;
        try{
            InputStream source;
            if(directory!=null){
                Path file=directory.resolve(path).normalize();
                if(!file.startsWith(directory)||!Files.isRegularFile(file)||Files.size(file)>16777216)return null;
                source=Files.newInputStream(file);
            }else{
                ZipEntry entry=archive.getEntry(prefix+path);
                if(entry==null||entry.getSize()>16777216)return null;
                source=archive.getInputStream(entry);
            }
            try(InputStream in=source){
                byte[] bytes=in.readNBytes(16777217);
                if(bytes.length<33||bytes.length>16777216)return null;
                java.nio.ByteBuffer b=java.nio.ByteBuffer.wrap(bytes);
                int w=b.getInt(16),h=b.getInt(20);
                if(b.getLong(0)!=0x89504e470d0a1a0aL || w<=0||h<=0||w>4096||h>16384||(long)w*h>8388608)return null;
                BufferedImage img=ImageIO.read(new ByteArrayInputStream(bytes));
                if(img==null)return null;
                // Several atlas composites use exact pixel coordinates from the base artwork.
                File base=Textures.findAsset(path);
                if(base!=null){
                    try(var input=ImageIO.createImageInputStream(base)){
                        var readers=ImageIO.getImageReaders(input);
                        if(readers.hasNext()){
                            var r=readers.next();
                            try{
                                r.setInput(input);
                                int tw=r.getWidth(0),th=r.getHeight(0);
                                if((path.startsWith("item/")||path.startsWith("block/"))&&tw==16&&h%w==0)
                                    th=16*Math.min(64,h/w);
                                if(tw!=w||th!=h){
                                    BufferedImage scaled=new BufferedImage(tw,th,BufferedImage.TYPE_INT_ARGB);
                                    var g=scaled.createGraphics();
                                    try{g.drawImage(img,0,0,tw,th,null);}finally{g.dispose();}
                                    return scaled;
                                }
                            }finally{r.dispose();}
                        }
                    }
                }
                return img;
            }
        }catch(Exception e){return null;}
    }
    static boolean lighting(){
        if(!checked)setup();
        return "luma".equals(Settings.shaderPack)||pass!=null;
    }
    private static boolean checked;
    private static void setup(){
        checked=true;
        try{
            Path zip=pack("shaderpacks",Settings.shaderPack);
            if(zip==null||!Files.isRegularFile(zip))return;
            Path settings=Path.of("launcher","visual-"+Settings.shaderPack+".txt");
            if(!Files.isRegularFile(settings)||Files.size(settings)>256)return;
            String[] parts=Files.readString(settings).trim().split(" ");
            for(int i=0;i<6;i++){
                float value=Float.parseFloat(parts[i]);
                if(!Float.isFinite(value)||value<0||value>2)return;
                profile[i]=value;
            }
            pass=new GL.Shader("""
                #version 330 core
                out vec2 uv;
                void main(){
                    uv=vec2((gl_VertexID<<1)&2,gl_VertexID&2);
                    gl_Position=vec4(uv*2.-1.,0.,1.);
                }
                ""","""
                #version 330 core
                in vec2 uv;
                uniform sampler2D frame;
                uniform vec3 tone,fx;
                out vec4 pixel;
                vec3 crossAvg(vec2 stepSize){
                    vec2 a=vec2(stepSize.x,0.), b=vec2(0.,stepSize.y);
                    return (texture(frame,uv+a).rgb+texture(frame,uv-a).rgb+
                            texture(frame,uv+b).rgb+texture(frame,uv-b).rgb)*.25;
                }
                void main(){
                    vec2 d=1./vec2(textureSize(frame,0));
                    vec3 c=texture(frame,uv).rgb;
                    if(fx.z>0.)c+=(c-crossAvg(d))*fx.z;
                    if(fx.x>0.){
                        vec3 blur=.5*(crossAvg(3.*d)+crossAvg(7.*d));
                        c+=max(blur-.62,vec3(0.))*fx.x;
                    }
                    c=mix(vec3(dot(c,vec3(.2126,.7152,.0722))),c,tone.x);
                    c=(c*tone.z-.5)*tone.y+.5;
                    vec2 p=uv*2.-1.;
                    c*=1.-fx.y*smoothstep(.22,1.9,dot(p,p));
                    pixel=vec4(clamp(c,0.,1.),1.);
                }
                """);
            vao=glGenVertexArrays();texture=glGenTextures();
        }catch(Exception e){System.err.println("Shader profile: "+e);}
    }
    static void render(int w,int h){
        if(!checked)setup();
        if(pass==null||w<1||h<1)return;
        int unit=glGetInteger(GL_ACTIVE_TEXTURE),program=glGetInteger(GL_CURRENT_PROGRAM),array=glGetInteger(GL_VERTEX_ARRAY_BINDING);
        glActiveTexture(GL_TEXTURE0);
        int old=glGetInteger(GL_TEXTURE_BINDING_2D);
        boolean depth=glIsEnabled(GL_DEPTH_TEST),blend=glIsEnabled(GL_BLEND),cull=glIsEnabled(GL_CULL_FACE);
        glDisable(GL_DEPTH_TEST);glDisable(GL_BLEND);glDisable(GL_CULL_FACE);
        glBindTexture(GL_TEXTURE_2D,texture);
        if(w!=width||h!=height){
            glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,w,h,0,GL_RGBA,GL_UNSIGNED_BYTE,0L);
            glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);
            glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);
            glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);
            glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);
            width=w;height=h;
        }
        glCopyTexSubImage2D(GL_TEXTURE_2D,0,0,0,0,0,w,h);
        pass.use();pass.seti("frame",0);
        pass.set("tone",profile[0],profile[1],profile[2]);
        pass.set("fx",profile[3],profile[4],profile[5]);
        glBindVertexArray(vao);glDrawArrays(GL_TRIANGLES,0,3);
        glBindVertexArray(array);glUseProgram(program);glBindTexture(GL_TEXTURE_2D,old);glActiveTexture(unit);
        if(depth)glEnable(GL_DEPTH_TEST);if(blend)glEnable(GL_BLEND);if(cull)glEnable(GL_CULL_FACE);
    }
    static void close(){
        if(archive!=null)try{archive.close();}catch(IOException ignored){}
        if(pass!=null){pass.delete();glDeleteVertexArrays(vao);glDeleteTextures(texture);}
        archive=null;directory=null;initialized=false;pass=null;checked=false;width=height=0;
    }
}
