using System;
using System.Drawing;
using System.Drawing.Drawing2D;
class Scene {
 static Color Hex(string s){return ColorTranslator.FromHtml("#"+s);}
 static void Fill(Graphics g,string col,int x,int y,int w,int h){using(var b=new SolidBrush(Hex(col)))g.FillRectangle(b,x,y,w,h);}
 static void Pine(Graphics g,int x,int y,int h,string c){
  Fill(g,c,x-1,y-h,2,h);
  for(int j=0;j<4;j++)for(int k=0;k<5;k++){
   int half=(k+1)*(j+3)*h/180;
   Fill(g,c,x-half,y-h+(j*4+k)*h/20,half*2+1,Math.Max(1,h/18));
  }
 }
 public static Bitmap Cover(){
  var img=new Bitmap(840,270);
  using(var g=Graphics.FromImage(img)){
   g.ScaleTransform(3,3);
   var rng=new Random(31);
   using(var sky=new LinearGradientBrush(new Rectangle(0,0,280,65),Hex("273373"),Hex("ffb580"),90)){
    sky.InterpolationColors=new ColorBlend{Colors=new[]{Hex("23356e"),Hex("8764a5"),Hex("f68a88"),Hex("ffce88")},Positions=new[]{0f,.44f,.79f,1f}};
    g.FillRectangle(sky,0,0,280,65);
   }
   for(int i=0;i<75;i++)Fill(g,"f7dbcf",rng.Next(280),rng.Next(29),1,1);
   Fill(g,"ffe2a5",203,21,21,21);Fill(g,"fff2bc",205,23,17,17);
   for(int i=0;i<28;i++)Fill(g,i%2==0?"ed999e":"f9b399",rng.Next(110,280),rng.Next(33,50),rng.Next(5,26),1);
   for(int layer=0;layer<3;layer++){
    string c=new[]{"975885","514775","273758"}[layer];
    for(int x=0;x<280;x+=2){
     int y=(int)(43+layer*7+Math.Sin(x*.07+layer)*6+Math.Sin(x*.18+layer)*3+Math.Cos(x*.03)*7+rng.Next(3));
     y+=Math.Max(0,14-Math.Abs(x-208)/2);
     Fill(g,c,x,y,2,90-y);
     if(layer>0&&rng.Next(3)==0)Pine(g,x,y+1,rng.Next(4,13),c);
    }
   }
   using(var water=new LinearGradientBrush(new Rectangle(0,61,280,29),Hex("c37b98"),Hex("263561"),90))g.FillRectangle(water,0,61,280,29);
   for(int i=0;i<130;i++){
    int x=rng.Next(280);Fill(g,Math.Abs(x-208)<rng.Next(2,18)?"ffbe8e":"815883",x,rng.Next(61,90),rng.Next(2,13),1);
   }
   for(int x=0;x<280;x+=2){
    int y=66+(int)(Math.Sin(x*.084)*3)+Math.Max(0,30-Math.Abs(x-211)/2);
    Fill(g,"13283d",x,y,2,45);
    if((x<139||x>250)&&rng.Next(3)==0)Pine(g,x,y+1,rng.Next(12,40),"13283d");
   }
   Fill(g,"503345",151,53,24,12);Fill(g,"975447",151,53,14,12);
   Fill(g,"34273b",169,41,3,10);
   for(int i=0;i<9;i++){Fill(g,"30253e",157-i,45+i,11+2*i,1);Fill(g,"ab5747",157-i,45+i,2*i+1,1);}
   for(int i=0;i<3;i++){Fill(g,"ffc566",153+8*i,56,4,5);Fill(g,"ffe68a",153+8*i,56,4,2);}
   Fill(g,"1b2435",151,65,39,2);Pine(g,144,69,34,"172638");Pine(g,181,67,22,"172638");Pine(g,268,88,60,"101f33");
   using(var fade=new LinearGradientBrush(new Rectangle(0,0,184,90),Hex("111c33"),Color.FromArgb(0,17,28,51),0f))g.FillRectangle(fade,0,0,184,90);
  }
  return img;
 }
}
