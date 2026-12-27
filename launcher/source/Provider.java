package luma;
import net.fabricmc.loader.impl.game.*;
import net.fabricmc.loader.impl.game.patch.GameTransformer;
import net.fabricmc.loader.impl.launch.FabricLauncher;
import net.fabricmc.loader.impl.metadata.BuiltinModMetadata;
import net.fabricmc.loader.impl.util.Arguments;
import net.fabricmc.loader.impl.FabricLoaderImpl;
import net.fabricmc.api.*;
import java.util.*;
import java.nio.file.*;

public final class Provider implements GameProvider {
 final Path home=Path.of("").toAbsolutePath().normalize(), game=home.resolve("out");
 final Arguments args=new Arguments();
 final GameTransformer transformer=new GameTransformer();
 public String getGameId(){return "javacraft";}
 public String getGameName(){return "JavaCraft";}
 public String getRawGameVersion(){return "1.0.0";}
 public String getNormalizedGameVersion(){return getRawGameVersion();}
 public Collection<BuiltinMod> getBuiltinMods(){return List.of(new BuiltinMod(List.of(game),new BuiltinModMetadata.Builder(getGameId(),getRawGameVersion()).setName(getGameName()).build()));}
 public String getEntrypoint(){return "javacraft.Main";}
 public Path getLaunchDirectory(){return home;}
 public boolean requiresUrlClassLoader(){return false;}
 public Set<BuiltinTransform> getBuiltinTransforms(String name){return Set.of();}
 public boolean isEnabled(){return true;}
 public boolean canOpenErrorGui(){return false;}
 public boolean locateGame(FabricLauncher l,String[] a){args.parse(a);return Files.exists(game.resolve("javacraft/Main.class"));}
 public void initialize(FabricLauncher l){transformer.locateEntrypoints(l,List.of(game));}
 public GameTransformer getEntrypointTransformer(){return transformer;}
 public void unlockClassPath(FabricLauncher l){l.addToClassPath(game);}
 public Arguments getArguments(){return args;}
 public String[] getLaunchArguments(boolean clean){return args.toArray();}
 public void launch(ClassLoader cl){
  try{
   var loader=FabricLoaderImpl.INSTANCE;
   loader.prepareModInit(home,null);
   loader.invokeEntrypoints("main",ModInitializer.class,ModInitializer::onInitialize);
   loader.invokeEntrypoints("client",ClientModInitializer.class,ClientModInitializer::onInitializeClient);
   if(Boolean.getBoolean("luma.check")){
    System.out.println("Luma OK "+cl.loadClass("javacraft.ModHud").getMethod("count").invoke(null));return;
   }
   cl.loadClass(getEntrypoint()).getMethod("main",String[].class).invoke(null,(Object)getLaunchArguments(false));
  }catch(Exception e){throw new RuntimeException(e);}
 }
}

