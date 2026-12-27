package javacraft;

import org.joml.Matrix4f;
import static org.lwjgl.opengl.GL33.*;

/** Sun depth pass and opaque scene inputs for reflective water, OpenGL 3.3. */
final class WorldLighting {
    private static final int SIZE=2048;
    private final Matrix4f light=new Matrix4f();
    private GL.Shader caster;
    private int fbo,map,color,depth,width,height;
    private boolean failed,enabled;

    static final String FRAGMENT="""
        uniform sampler2D sunMap,sceneColor,sceneDepth;
        uniform mat4 lightVP,viewProj;
        uniform vec3 lightDir,zenith,horizon;
        uniform float clockTime,direct;
        uniform int enhanced;
        float visibility(vec3 n){
            if(direct<=0.0 || vDist>=55.)return 1.;
            vec3 q=(lightVP*vec4(vWorldPos+n*.035,1.)).xyz*.5+.5;
            if(any(lessThan(q,vec3(.002)))||any(greaterThan(q,vec3(.998))))return 1.;
            float bias=.00016+.00042*(1.-abs(dot(n,lightDir)));
            float occlusion=0.;
            for(int y=-1;y<=1;y++)for(int x=-1;x<=1;x++){
                occlusion+=step(texture(sunMap,q.xy+vec2(x,y)/2048.).r,q.z-bias);
            }
            return 1.-occlusion/9.*direct*(1.-smoothstep(42.,55.,vDist));
        }
        // OpenGL perspective depth, matching the world projection near and far planes.
        float distanceZ(float z){return 52./(650.-z*649.92);}
        vec3 reflection(vec3 ray,vec3 sky){
            float travel=.16,prev=0.;
            for(int i=0;i<30;i++){
                vec4 clip=viewProj*vec4(vWorldPos+ray*travel,1.);
                if(clip.w<=0.)break;
                vec2 uv=clip.xy/clip.w*.5+.5;
                vec2 margin=min(uv,1.-uv);
                if(min(margin.x,margin.y)<=0.)break;
                float delta=clip.w-distanceZ(texture(sceneDepth,uv).r);
                if(delta>0.){
                    if(delta>max(.45,travel*.27))break;
                    for(int j=0;j<4;j++){
                        float mid=(prev+travel)*.5;
                        vec4 p=viewProj*vec4(vWorldPos+ray*mid,1.);
                        uv=p.xy/p.w*.5+.5;
                        if(p.w>distanceZ(texture(sceneDepth,uv).r))travel=mid;else prev=mid;
                    }
                    return mix(sky,texture(sceneColor,uv).rgb,smoothstep(.0,.08,min(margin.x,margin.y)));
                }
                prev=travel;travel=travel*1.17+.12;
            }
            return sky;
        }
        vec4 surface(vec3 tint,float sunlight){
            vec2 p=vWorldPos.xz;
            vec2 slope=vec2(.036,.024)*cos(dot(p,vec2(1.7,1.1))+clockTime*1.45)
                      +vec2(-.024,.039)*cos(dot(p,vec2(-2.2,3.6))-clockTime*1.8)
                      +vec2(.015,-.009)*sin(dot(p,vec2(6.7,-4.1))+clockTime*2.7);
            slope*=1.-.85*smoothstep(12.,64.,vDist);
            vec3 normal=normalize(vec3(slope.x,1.,slope.y));
            vec3 incident=normalize(vWorldPos-uCam),ray=reflect(incident,normal);
            float fresnel=.075+.87*pow(1.-clamp(-dot(incident,normal),0.,1.),4.);
            vec2 uv=gl_FragCoord.xy/vec2(textureSize(sceneColor,0));
            float here=1./gl_FragCoord.w;
            float thickness=max(0.,distanceZ(texture(sceneDepth,uv).r)-here);
            vec2 bend=uv+slope*.17*min(thickness,1.);
            if(distanceZ(texture(sceneDepth,bend).r)<here)bend=uv;
            vec3 absorption=exp(-vec3(.46,.19,.105)*thickness);
            vec3 deep=mix(vec3(.015,.205,.26)*uSun,tint,.38);
            vec3 through=mix(deep,texture(sceneColor,bend).rgb,absorption);
            vec3 sky=mix(horizon,zenith,smoothstep(.0,.72,ray.y))*smoothstep(.05,.8,vLight.x);
            vec3 reflected=reflection(ray,sky);
            float sun=pow(max(0.,dot(ray,lightDir)),320.)*sunlight*direct;
            return vec4(mix(through,reflected,fresnel)+vec3(1.,.86,.58)*sun,1.);
        }
        """;
    private static int texture(int format,int w,int h){
        int id=glGenTextures();glBindTexture(GL_TEXTURE_2D,id);
        boolean z=format==GL_DEPTH_COMPONENT24;
        glTexImage2D(GL_TEXTURE_2D,0,format,w,h,0,z?GL_DEPTH_COMPONENT:GL_RGBA,z?GL_UNSIGNED_INT:GL_UNSIGNED_BYTE,0L);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,z?GL_NEAREST:GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,z?GL_NEAREST:GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);
        return id;
    }
    private void init(){
        caster=new GL.Shader("""
            #version 330 core
            layout(location=0) in vec3 pos;
            layout(location=1) in vec2 uv;
            layout(location=2) in vec2 tile;
            uniform mat4 matrix;
            out vec2 localUV;flat out vec2 atlas;
            void main(){gl_Position=matrix*vec4(pos,1.);localUV=uv;atlas=tile;}
            ""","""
            #version 330 core
            uniform sampler2D blocks;
            uniform int cut;
            uniform float tileSize;
            in vec2 localUV;flat in vec2 atlas;
            void main(){
                if(cut==1&&textureLod(blocks,(atlas+fract(localUV))*tileSize,0.).a<.5)discard;
            }
            """);
        fbo=glGenFramebuffers();glBindFramebuffer(GL_FRAMEBUFFER,fbo);
        map=texture(GL_DEPTH_COMPONENT24,SIZE,SIZE);
        glFramebufferTexture2D(GL_FRAMEBUFFER,GL_DEPTH_ATTACHMENT,GL_TEXTURE_2D,map,0);
        glDrawBuffer(GL_NONE);glReadBuffer(GL_NONE);
        if(glCheckFramebufferStatus(GL_FRAMEBUFFER)!=GL_FRAMEBUFFER_COMPLETE)
            throw new IllegalStateException("Shadow framebuffer unavailable");
    }
    void begin(World world,GL.Shader shader,Matrix4f vp,boolean active,float x,float y,float z,float sx,float sy,float time){
        enabled=active&&!failed;
        if(!enabled){shader.use();shader.seti("enhanced",0);return;}
        float sun=Math.min(1f,Math.max(0f,(sy-.03f)*6f))*(1f-world.rainLevel*.85f);
        int target=glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING);
        try{
            glActiveTexture(GL_TEXTURE0);
            if(caster==null)init();
            if(sun>0){
                float scale=150f/(float)Math.sqrt(1.0225f);
                light.identity().ortho(-60,60,-60,60,1,310).lookAt(x+sx*scale,y+sy*scale,z+.15f*scale,x,y,z,0,0,1);
                // Lock the light projection to whole shadow texels as the player walks.
                light.m30(Math.round(light.m30()*1024f)/1024f);
                light.m31(Math.round(light.m31()*1024f)/1024f);
                glBindFramebuffer(GL_FRAMEBUFFER,fbo);glViewport(0,0,SIZE,SIZE);glClear(GL_DEPTH_BUFFER_BIT);
                glDisable(GL_CULL_FACE);glEnable(GL_POLYGON_OFFSET_FILL);glPolygonOffset(1.2f,2f);
                caster.use();caster.set("matrix",light);caster.seti("blocks",0);caster.set("tileSize",Textures.TS);
                glBindTexture(GL_TEXTURE_2D,Textures.glId);
                for(int layer=0;layer<2;layer++){
                    caster.seti("cut",layer);
                    for(Chunk c:world.chunks.values()){
                        float dx=c.cx*16+8-x,dz=c.cz*16+8-z;
                        if(dx*dx+dz*dz>96*96)continue;
                        GL.Mesh mesh=layer==0?c.solidMesh:c.cutoutMesh;
                        if(mesh!=null&&mesh.count>0)mesh.drawQuads();
                    }
                }
            }
        }catch(RuntimeException e){failed=true;enabled=false;System.err.println("World lighting disabled: "+e);}
        finally{
            glDisable(GL_POLYGON_OFFSET_FILL);glEnable(GL_CULL_FACE);
            glBindFramebuffer(GL_FRAMEBUFFER,target);glViewport(0,0,Main.width,Main.height);
        }
        shader.use();shader.seti("enhanced",enabled?1:0);
        shader.set("lightVP",light);shader.set("viewProj",vp);
        shader.set("clockTime",time);shader.set("direct",sun);
        shader.set("lightDir",sx*.98894f,sy*.98894f,.14834f);
        shader.seti("sunMap",1);shader.seti("sceneColor",2);shader.seti("sceneDepth",3);
        glActiveTexture(GL_TEXTURE1);glBindTexture(GL_TEXTURE_2D,map);glActiveTexture(GL_TEXTURE0);
    }
    void capture(){
        if(!enabled)return;
        int w=Main.width,h=Main.height;
        if(w!=width||h!=height){
            glDeleteTextures(color);glDeleteTextures(depth);
            glActiveTexture(GL_TEXTURE2);color=texture(GL_RGBA8,w,h);
            glActiveTexture(GL_TEXTURE3);depth=texture(GL_DEPTH_COMPONENT24,w,h);
            width=w;height=h;
        }
        glActiveTexture(GL_TEXTURE1);glBindTexture(GL_TEXTURE_2D,map);
        glActiveTexture(GL_TEXTURE2);glBindTexture(GL_TEXTURE_2D,color);
        glCopyTexSubImage2D(GL_TEXTURE_2D,0,0,0,0,0,w,h);
        glActiveTexture(GL_TEXTURE3);glBindTexture(GL_TEXTURE_2D,depth);
        glCopyTexSubImage2D(GL_TEXTURE_2D,0,0,0,0,0,w,h);
        glActiveTexture(GL_TEXTURE0);
    }
    void close(){
        if(caster!=null)caster.delete();
        glDeleteTextures(map);glDeleteTextures(color);glDeleteTextures(depth);glDeleteFramebuffers(fbo);
    }
}
