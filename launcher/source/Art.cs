using System;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.IO;
class Art {
 static Color C(string s){return ColorTranslator.FromHtml("#"+s);}
 static void Poly(Graphics g,string color,params int[] pts){
 var p=new Point[pts.Length/2];for(int i=0;i<p.Length;i++)p[i]=new Point(pts[2*i],pts[2*i+1]);
 using(var b=new SolidBrush(C(color)))g.FillPolygon(b,p);
 }
 public static Bitmap Logo(int n){
 var b=new Bitmap(n,n);using(var g=Graphics.FromImage(b)){
 g.SmoothingMode=SmoothingMode.AntiAlias;g.ScaleTransform(n/100f,n/100f);
 Poly(g,"15223B",50,0,96,23,96,76,50,100,4,76,4,23);
 Poly(g,"AAFFEA",50,5,90,25,50,46,10,25);
 Poly(g,"25CCB5",9,30,47,50,47,93,9,73);
 Poly(g,"197384",53,50,91,30,91,73,53,93);
 Poly(g,"12364A",22,37,35,44,35,66,47,72,47,85,22,72);
 Poly(g,"FFF4AC",70,47,74,57,84,58,74,65,70,78,66,67,57,66,66,59);
 }return b;}
 public static Bitmap Hero(){
 var b=new Bitmap(812,202);using(var g=Graphics.FromImage(b)){
 using(var sky=new LinearGradientBrush(new Rectangle(0,0,812,202),C("405790"),C("FFA486"),90f))g.FillRectangle(sky,0,0,812,202);
 var rnd=new Random(14);
 for(int i=0;i<54;i++)g.FillRectangle(Brushes.LightCyan,rnd.Next(812),rnd.Next(90),2,2);
 using(var sun=new SolidBrush(C("FFE7AC")))g.FillRectangle(sun,603,41,57,57);
 for(int i=0;i<15;i++)using(var br=new SolidBrush(Color.FromArgb(95,255,209,187)))g.FillRectangle(br,rnd.Next(800),rnd.Next(46,114),rnd.Next(25,92),4);
 for(int layer=0;layer<3;layer++){
 using(var br=new SolidBrush(C(new[]{"686198","334769","162E43"}[layer]))){
 for(int x=0;x<816;x+=6){
 int y=(int)((109+layer*36+Math.Sin(x*.024+layer)*25+Math.Cos(x*.055)*8+Math.Sin(x*.011)*22)/6)*6;
 if(x>525&&x<681)y+=18;
 g.FillRectangle(br,x,y,6,220);
 if(layer>0&&rnd.Next(6)==0){int h=rnd.Next(3,10);for(int k=0;k<h;k++)g.FillRectangle(br,x-k/2*3,y-(h-k)*5,4+k/2*6,5);}
 }}}
 using(var shade=new LinearGradientBrush(new Rectangle(0,0,812,202),C("17273D"),Color.Transparent,0f))g.FillRectangle(shade,0,0,812,202);
 }return b;}
 public static Bitmap Badge(int k){
 var b=new Bitmap(64,64);using(var g=Graphics.FromImage(b)){
 g.SmoothingMode=SmoothingMode.AntiAlias;g.Clear(C(new[]{"174447","493C33","303955","33404A"}[k]));
 if(k<2){
 using(var pen=new Pen(C(k==0?"67E5CB":"FFD082"),4)){g.DrawEllipse(pen,12,12,40,40);if(k==1)g.DrawLines(pen,new[]{new Point(32,18),new Point(32,32),new Point(42,38)});}
 if(k==0){Poly(g,"FF9374",44,18,37,37,27,27);Poly(g,"EEFFFA",20,46,37,37,27,27);}
 }else if(k==2){
 Poly(g,"E7B47B",12,47,43,16,49,22,18,53);Poly(g,"ABBEFF",19,12,42,12,53,23,53,45,43,32,31,21);
 }else{Poly(g,"FFD18D",14,11,50,11,50,53,14,53);Poly(g,"875E4B",19,17,45,17,45,46,19,46);
 for(int i=0;i<3;i++)for(int j=0;j<3;j++)g.FillRectangle(Brushes.Bisque,21+i*8,20+j*9,6,6);}
 }return b;}
 public static void Main(){
 using(var w=new BinaryWriter(File.Create("Luma.ico"))){
 int[] sizes={16,24,32,48,64,128,256};w.Write((short)0);w.Write((short)1);w.Write((short)sizes.Length);
 int off=6+16*sizes.Length;var blob=new MemoryStream();
 foreach(var n in sizes){using(var b=Logo(n)){int pos=(int)blob.Length;b.Save(blob,System.Drawing.Imaging.ImageFormat.Png);int len=(int)blob.Length-pos;
 w.Write((byte)n);w.Write((byte)n);w.Write((short)0);w.Write((short)1);w.Write((short)32);w.Write(len);w.Write(off+pos);}}
 w.Write(blob.ToArray());}
 }
}