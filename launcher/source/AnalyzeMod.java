import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import static org.objectweb.asm.Opcodes.*;

/** Static reader only. The supplied archive is never put on the JVM class path. */
public final class AnalyzeMod {
    static final Map<String,String> hooks=Map.ofEntries(
        Map.entry("method_22714","weather"),Map.entry("method_3259","clouds"),
        Map.entry("method_3198","hurt"),Map.entry("method_3171","totem"),
        Map.entry("method_23070","fire"),Map.entry("method_31136","nausea"),
        Map.entry("method_32598","spyglass"),Map.entry("method_1746","portal"),
        Map.entry("method_1749","itemname"),Map.entry("method_1736","crosshair"));
    static final Set<String> printed=new TreeSet<>();
    static Object value(AnnotationNode a,String key){
        if(a.values!=null)for(int i=0;i<a.values.size();i+=2)
            if(a.values.get(i).equals(key))return a.values.get(i+1);
        return null;
    }
    static void injection(MethodNode m){
        if(m.visibleAnnotations==null)return;
        for(var a:m.visibleAnnotations){
            if(!a.desc.equals("Lorg/spongepowered/asm/mixin/injection/Inject;")||
                !Boolean.TRUE.equals(value(a,"cancellable"))||value(a,"slice")!=null)continue;
            if(!(value(a,"at") instanceof List<?> at)||at.size()!=1||
                !"HEAD".equals(value((AnnotationNode)at.get(0),"value")))continue;
            if(!(value(a,"method") instanceof List<?> targets))continue;
            var ops=new ArrayList<AbstractInsnNode>();
            for(var i:m.instructions)if(i.getOpcode()>=0)ops.add(i);
            if(ops.size()!=3||ops.get(0).getOpcode()!=ALOAD||ops.get(2).getOpcode()!=RETURN||
                !(ops.get(1) instanceof MethodInsnNode call)||!call.name.equals("cancel")||
                !call.owner.endsWith("/CallbackInfo"))continue;
            for(var target:targets){
                String method=target.toString().split("\\(",2)[0];
                String hook=hooks.get(method.substring(method.lastIndexOf(';')+1));
                if(hook!=null)printed.add("H "+hook);
            }
        }
    }
    static Number constant(AbstractInsnNode i){
        if(i==null)return null;
        if(i instanceof LdcInsnNode x && x.cst instanceof Number n)return n;
        if(i instanceof IntInsnNode x && (i.getOpcode()==BIPUSH||i.getOpcode()==SIPUSH))return x.operand;
        int op=i.getOpcode();
        if(op>=ICONST_0&&op<=ICONST_5)return op-ICONST_0;
        if(op>=FCONST_0&&op<=FCONST_2)return op-FCONST_0;
        return null;
    }
    static void inspect(byte[] bytes){
        var c=new ClassNode();
        new ClassReader(bytes).accept(c,ClassReader.SKIP_DEBUG|ClassReader.SKIP_FRAMES);
        for(var m:c.methods){
            injection(m);
            if(!m.name.equals("<clinit>"))continue;
            int hunger=0;float sat=-1;
            for(var ins:m.instructions){
                if(ins instanceof TypeInsnNode t && t.getOpcode()==NEW && (t.desc.contains("class_4174$")||t.desc.endsWith("FoodProperties$Builder")||t.desc.endsWith("FoodComponent$Builder"))){hunger=0;sat=-1;}
                if(ins instanceof MethodInsnNode call && (call.owner.equals("net/minecraft/class_4174$class_4175")||call.owner.endsWith("/FoodProperties$Builder")||call.owner.endsWith("/FoodComponent$Builder"))){
                    Number n=constant(ins.getPrevious());
                    if(n!=null)switch(call.name){
                        case "method_19238","nutrition","hunger" -> hunger=n.intValue();
                        case "method_19237","saturationModifier","saturationMod" -> sat=n.floatValue();
                    }
                }
                if(ins instanceof FieldInsnNode f&&f.getOpcode()==PUTSTATIC){
                    if(hunger>0&&hunger<=20&&sat>=0&&sat<=10&&f.name.matches("[a-zA-Z0-9_]{1,100}")&&
                       (f.desc.endsWith("/class_4174;")||f.desc.endsWith("/FoodComponent;")||f.desc.endsWith("/FoodProperties;")))
                        printed.add("F "+f.name.toLowerCase(Locale.ROOT)+" "+hunger+" "+Math.min(2000,Math.round(hunger*sat*200)));
                    hunger=0;sat=-1;
                }
            }
        }
    }
    public static void main(String[] args)throws Exception{
        int errors=0,classes=0;long budget=64L<<20;
        try(var zip=new ZipFile(args[0])){
            for(var it=zip.entries();it.hasMoreElements();){
                var entry=it.nextElement();
                if(!entry.getName().endsWith(".class"))continue;
                if(++classes>12000||entry.getSize()<0||entry.getSize()>1_000_000||(budget-=entry.getSize())<0){errors++;continue;}
                try(var in=zip.getInputStream(entry)){
                    inspect(in.readNBytes((int)entry.getSize()));
                }catch(Exception|StackOverflowError e){errors++;}
            }
        }
        printed.stream().limit(4096).forEach(System.out::println);
        System.out.println("C "+classes+" "+errors);
    }
}
