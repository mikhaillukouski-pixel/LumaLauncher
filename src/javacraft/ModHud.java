package javacraft;
import java.util.*;
import java.util.function.Function;

public final class ModHud {
 private record Line(int color, Function<Game,String> value){}
 private static final List<Line> lines=new ArrayList<>();
 public static void add(int rgb,Function<Game,String> fn){lines.add(new Line(0xff000000|rgb,fn));}
 public static int count(){return lines.size();}
 public static void render(Game g){
  if(g.world==null||g.showDebug)return;
  int y=6;
  for(Line l:lines){
   String s=l.value.apply(g);
   if(s==null||s.isEmpty())continue;
   g.ui.rect(6,y,Font.width(s,1)+12,14,0xb0131b28);
   g.ui.rect(6,y,2,14,l.color);
   Font.draw(s,12,y+3,1,0xffffffff,true);
   y+=16;
  }
 }
}
