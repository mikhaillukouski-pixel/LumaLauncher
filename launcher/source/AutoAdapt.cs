using System;
using System.IO;
using System.IO.Compression;
using System.Net;
using System.Net.Http;
using System.Linq;
using System.Text;
using System.Text.RegularExpressions;
using System.Security.Cryptography;
using System.Collections.Generic;
using System.Web.Script.Serialization;
using System.Threading.Tasks;
using System.Diagnostics;
using System.Windows.Forms;
using System.Drawing;
using J=System.Collections.Generic.Dictionary<string,object>;

partial class Hub {

 sealed class Plan{
  public string Pack="",Summary="",Details="";
  public int Models,Skipped,Classes,Failed,Mixins,Functions,Nested,Total;
  public readonly Dictionary<string,string> Foods=new Dictionary<string,string>();
  public readonly List<string> Hooks=new List<string>();
  public readonly List<string> Examples=new List<string>();
 }
 static readonly Regex modelPath=new Regex(@"\Aassets/([a-z0-9_.-]{1,64})/models/item/([a-z0-9_./-]{1,128})\.json\z");
 static string RunReader(string cp,string type,string path){
  var pi=new ProcessStartInfo(java,"-Xmx384m -Dfile.encoding=UTF-8 -cp \""+cp+"\" "+type+" \""+path+"\""){
   WorkingDirectory=root,UseShellExecute=false,CreateNoWindow=true,RedirectStandardOutput=true,RedirectStandardError=true};
  using(var p=Process.Start(pi)){
   var stdout=p.StandardOutput.ReadToEndAsync();var stderr=p.StandardError.ReadToEndAsync();
   if(!p.WaitForExit(60000)){p.Kill();throw new Exception("Превышено время анализа мода.");}
   if(p.ExitCode!=0)throw new Exception("Проверка "+type+" завершилась с ошибкой. "+stderr.Result.Substring(0,Math.Min(260,stderr.Result.Length)));
   return stdout.Result;
  }
 }
 static J Data(ZipArchive z,string path,int size=131072){
  var e=z.GetEntry(path);if(e==null||e.Length>size)return null;
  try{return json.Deserialize<J>(Encoding.UTF8.GetString(ReadPart(z,path,size)).TrimStart('\ufeff'));}
  catch(Exception){return null;}
 }
 static string Asset(string value,string folder,string suffix){
  var parts=value.Split(':');if(parts.Length!=2||!Regex.IsMatch(value,@"\A[a-z0-9_.-]+:[a-z0-9_./-]+\z"))return "";
  return "assets/"+parts[0]+"/"+folder+"/"+parts[1]+suffix;
 }
 static string Pixels(ZipArchive z,string key){
  var path=Asset(key,"textures",".png");
  var e=z.GetEntry(path);if(e==null||e.Length>524288)return null;
  var b=ReadPart(z,path,524288);
  if(b.Length<33||b[0]!=137||b[1]!=80||b[2]!=78||b[3]!=71||b[16]!=0||b[17]!=0||b[20]!=0||b[21]!=0)return null;
  int width=b[18]*256+b[19],height=b[22]*256+b[23];if(width<1||width>1024||height<1||height>2048)return null;
  using(var ms=new MemoryStream(b))using(var img=new Bitmap(ms)){
   byte[] px=new byte[1024];int k=0,side=Math.Min(img.Width,img.Height);
   for(int y=0;y<16;y++)for(int x=0;x<16;x++){
    var c=img.GetPixel(x*side/16,y*side/16);
    px[k++]=c.A;px[k++]=c.R;px[k++]=c.G;px[k++]=c.B;
   }
   return Convert.ToBase64String(px);
  }
 }
 static string Translated(Dictionary<string,J> langs,ZipArchive zip,string ns,string id,bool block){
  foreach(string locale in new[]{"ru_ru","en_us"}){
   string path="assets/"+ns+"/lang/"+locale+".json";
   if(!langs.ContainsKey(path))langs[path]=Data(zip,path,1048576);
   string label=S(langs[path],(block?"block.":"item.")+ns+"."+id.Replace('/','.'));
   if(label.Length>0&&label.Length<=120)return label;
  }
  return id.Replace('_',' ').Substring(0,Math.Min(id.Length,100));
 }

 static void OreData(ZipArchive z,List<string> lines){
  int count=0;
  foreach(var entry in z.Entries){
   if(!entry.FullName.Contains("/worldgen/placed_feature/")||!entry.FullName.EndsWith(".json")||++count>512)continue;
   try{
    J placement=Data(z,entry.FullName);
    string key=S(placement,"feature");
    if(!Regex.IsMatch(key,@"\A[a-z0-9_.-]+:[a-z0-9_./-]+\z"))continue;
    J feature=Data(z,"data/"+key.Replace(":","/worldgen/configured_feature/")+".json");
    if(S(feature,"type")!="minecraft:ore")continue;
    J cfg=(J)feature["config"];
    int tries=1,size=Whole(cfg["size"]),lo=0,hi=0,triangle=0;
    int air=cfg.ContainsKey("discard_chance_on_air_exposure")?(int)Math.Round(100*Convert.ToDouble(cfg["discard_chance_on_air_exposure"])):0;
    foreach(J p in A(placement,"placement")){
     switch(S(p,"type")){
      case "minecraft:count":tries=Whole(p["count"]);break;
      case "minecraft:height_range":
       var h=(J)p["height"];
       if(S(h,"type")=="minecraft:trapezoid")triangle=1;
       else if(S(h,"type")!="minecraft:uniform")throw new FormatException();
       lo=Whole(((J)h["min_inclusive"])["absolute"]);hi=Whole(((J)h["max_inclusive"])["absolute"]);break;
      case "minecraft:in_square":case "minecraft:biome":break;
      default:throw new FormatException();
     }
    }
    string stone="",deep="";
    foreach(J t in A(cfg,"targets")){
     string tag=S((J)t["target"],"tag"),id=ingredient(S((J)t["state"],"Name"));
     if(tag=="minecraft:stone_ore_replaceables")stone=id;
     if(tag=="minecraft:deepslate_ore_replaceables")deep=id;
    }
    if(stone==""||deep==""||lo>=hi)continue;
    lines.Add("@ore "+stone+" "+deep+" "+tries+" "+size+" "+lo+" "+hi+" "+triangle+" "+air);
    foreach(var id in new[]{stone,deep}){
     var table=Data(z,"data/"+id.Replace(":","/loot_table/blocks/")+".json");
     if(table==null)continue;
     var pools=A(table,"pools");if(pools.Length!=1)continue;
     var item=A((J)pools[0],"entries").Cast<J>().Single();
     if(S(item,"type")!="minecraft:alternatives")continue;
     var opts=A(item,"children").Cast<J>().ToArray();
     if(opts.Length!=2||S(opts[0],"name")!=id||S(opts[1],"type")!="minecraft:item"||opts[1].ContainsKey("conditions"))continue;
     if(!json.Serialize(opts[0]).Contains("minecraft:silk_touch"))continue;
     string raw=ingredient(S(opts[1],"name"));
     int min=1,max=1,fortune=0;
     foreach(J fn in A(opts[1],"functions")){
      switch(S(fn,"function")){
       case "minecraft:explosion_decay":break;
       case "minecraft:apply_bonus":if(S(fn,"formula")!="minecraft:ore_drops")throw new FormatException();fortune=1;break;
       case "minecraft:set_count":var c=(J)fn["count"];min=Whole(c["min"]);max=Whole(c["max"]);break;
       default:throw new FormatException();
      }
     }
     lines.Add("@mineral "+id+" "+raw+" "+min+" "+max+" "+fortune);
    }
   }catch(Exception){continue;}
  }
 }
 static string CompileContent(byte[] bytes,string path,Plan plan){
  var lines=new List<string>();
  var langs=new Dictionary<string,J>();
  var keys=new HashSet<string>();
  using(var z=new ZipArchive(new MemoryStream(bytes),ZipArchiveMode.Read)){
   if(z.Entries.Count>60000||z.Entries.Sum(e=>e.Length)>600000000)throw new Exception("Слишком большой архив для анализа.");
   plan.Mixins=z.Entries.Count(e=>e.FullName.EndsWith(".mixins.json")||e.FullName.EndsWith("-mixins.json"));
   plan.Functions=z.Entries.Count(e=>e.FullName.EndsWith(".mcfunction"));
   plan.Nested=z.Entries.Count(e=>e.FullName.EndsWith(".jar"));
   if(z.Entries.Any(e=>e.FullName.EndsWith(".class"))){
    File.WriteAllBytes(path,bytes);
    string result=RunReader("launcher/compiler;launcher/loader/*","AnalyzeMod",path);
    foreach(var l in result.Split(new[]{'\n','\r'},StringSplitOptions.RemoveEmptyEntries)){
     var f=l.Split(' ');
     if(f[0]=="F"&&f.Length==4)plan.Foods[f[1]]=f[2]+" "+f[3];
     if(f[0]=="H"&&f.Length==2){lines.Add("@hide "+f[1]);plan.Hooks.Add(f[1]);}
     if(f[0]=="C"&&f.Length==3){plan.Classes=int.Parse(f[1]);plan.Failed=int.Parse(f[2]);}
    }
   }
   OreData(z,lines);
   foreach(var e in z.Entries){
    Match m=modelPath.Match(e.FullName);if(!m.Success||m.Groups[1].Value=="minecraft")continue;
    string ns=m.Groups[1].Value,id=m.Groups[2].Value,name=ns+":"+id;
    if(!keys.Add(name))continue;
    plan.Models++;
    if(plan.Models>3000||lines.Count>=1600||ns=="forge"||ns=="fabric"){plan.Skipped++;continue;}
    try{
     var model=Data(z,e.FullName);
     string parent=S(model,"parent"),kind="item",nutrition="0 0";
     bool cube=parent.Contains(":block/");
     if(cube){
      model=Data(z,Asset(parent,"models",".json"));parent=S(model,"parent").Replace("minecraft:","");
      if(parent!="block/cube_all"){plan.Skipped++;continue;}
      kind="block";
     } else {
      string simple=parent.Replace("minecraft:","");
      if(simple!="item/generated"&&simple!="item/handheld"&&simple!="item/handheld_rod"){plan.Skipped++;continue;}
      var tool=Regex.Match(id,@"(?:^|_)(pickaxe|sword|axe|hoe|shovel|helmet|chestplate|leggings|boots)$");
      if(tool.Success)kind=tool.Groups[1].Value;
      else if(plan.Foods.ContainsKey(id))nutrition=plan.Foods[id];
     }
     var textures=model["textures"] as J;
     string texture=S(textures,cube?"all":"layer0");
     string png=Pixels(z,texture);
     if(png==null||textures.ContainsKey("layer1")){plan.Skipped++;continue;}
     string display=Translated(langs,z,ns,id,cube);
     int mat=id.StartsWith("netherite_")?5:id.StartsWith("diamond_")?4:id.StartsWith("golden_")?3:id.StartsWith("wooden_")?0:id.StartsWith("stone_")?1:2;
     lines.Add("@def "+name+" "+kind+" "+mat+" "+nutrition+" "+Convert.ToBase64String(Encoding.UTF8.GetBytes(display))+" "+png);
     if(plan.Examples.Count<4)plan.Examples.Add(display);
    }catch(Exception){plan.Skipped++;}
   }
  }
  lines.Add(ConvertRecipes(bytes));return string.Join("\n",lines);
 }
 static int CountOf(string output,string key){
  var m=Regex.Match(output,@"\b"+key+@"=(\d+)");return m.Success?int.Parse(m.Groups[1].Value):0;
 }
 static string Stats(string output,out int sum){
  string[] names={"items","blocks","food","tools","recipes","processing","loot","hooks","armor","ores"};
  string[] labels={"Предметы","Блоки","Еда","Инструменты","Крафт","Обработка","Добыча","Правила интерфейса","Броня","Виды руды"};
  var values=new List<string>();sum=0;
  for(int i=0;i<names.Length;i++){int n=CountOf(output,names[i]);if(n!=0){values.Add(labels[i]+" "+n);sum+=n;}}
  return string.Join("   •   ",values);
 }
 static Plan Analyze(byte[] bytes,string tmp){
  var plan=new Plan();
  plan.Pack=CompileContent(bytes,tmp,plan);
  if(Encoding.UTF8.GetByteCount(plan.Pack)>8000000)throw new Exception("Размер адаптера превышает 8 МБ.");
  File.WriteAllText(tmp,plan.Pack,new UTF8Encoding(false));
  string result=RunReader("out;libs/*","javacraft.RecipeMods",tmp);
  plan.Summary=Stats(result,out plan.Total);
  string counts="Классы Java: "+plan.Classes+"    •    Файлы Mixin: "+plan.Mixins+"    •    Вложенные JAR: "+plan.Nested;
  plan.Details=counts+"\nПропущено моделей: "+plan.Skipped+"    •    Не прочитано классов: "+plan.Failed+"    •    Функции .mcfunction: "+plan.Functions+
   "\nИсходный Java-код, скрипты, сложные механизмы и биомы не переносятся.";
  if(CountOf(result,"ores")>0)plan.Details+="\nРуды появятся в новых чанках обычного мира без фильтров биомов.";
  if(CountOf(result,"tools")+CountOf(result,"blocks")+CountOf(result,"armor")>0)plan.Details+="\nДля блоков, брони и инструментов применяются базовые свойства JavaCraft.";
  if(plan.Hooks.Count>0)plan.Details+="\nСкрытие эффектов: "+string.Join(", ",plan.Hooks);
  if(CountOf(result,"skipped")>0)plan.Details+="\nНе удалось связать определений и правил: "+CountOf(result,"skipped");
  return plan;
 }
 bool ReviewPlan(Plan plan,string title){
  using(var dialog=new Form{Text="Luma   /   Автоадаптация",Font=Font,BackColor=bg,ForeColor=Color.White,FormBorderStyle=FormBorderStyle.FixedDialog,ClientSize=new Size(678,472),StartPosition=FormStartPosition.CenterParent,MaximizeBox=false,MinimizeBox=false}){
   L(title,24,16,622,44,18,Color.White,dialog);
   L(plan.Total>0?"Доступна частичная адаптация":"Совместимых функций не найдено",25,65,620,35,13,plan.Total>0?mint:Color.LightSalmon,dialog);
   string detail=plan.Total>0?plan.Summary:"Мод требует отдельных функций Minecraft или другого загрузчика. Пустой адаптер не будет установлен.";
   if(plan.Examples.Count>0&&plan.Total>0)detail+="\n\nПримеры из архива: "+string.Join(", ",plan.Examples);
   var info=Put(new TextBox{ReadOnly=true,Multiline=true,ScrollBars=ScrollBars.Vertical,Text=(detail+"\n\n"+plan.Details).Replace("\n","\r\n"),BorderStyle=BorderStyle.None,ForeColor=Color.White,BackColor=panel,Font=new Font("Segoe UI",11)},26,116,626,265,dialog);
   dialog.Shown+=(o,e)=>{info.SelectionLength=0;};
   var close=B("Закрыть",26,405,146,()=>{},false,dialog);close.DialogResult=DialogResult.Cancel;dialog.CancelButton=close;
   if(plan.Total>0)B("Установить адаптер",422,405,230,()=>{},true,dialog).DialogResult=DialogResult.OK;
   return dialog.ShowDialog(this)==DialogResult.OK;
  }
 }
 async Task AutoAdapt(byte[] bytes,string id,string title,string icon){
  if(File.Exists(file(id))||File.Exists(file(id)+".disabled")){Library(title,0);return;}
  string tmp=Path.Combine(dir,Guid.NewGuid().ToString("N")+".part");
  try{
   status.Text="Анализирую код, модели и данные   /   "+title;
   Plan plan=await Task.Run(()=>Analyze(bytes,tmp));
   if(IsDisposed)return;
   UseWaitCursor=false;
   if(!ReviewPlan(plan,title)){status.Text=plan.Total==0?"Нет совместимых функций. Игра не изменена.":"Установка отменена";return;}
   Write(meta(id),json.Serialize(new J{{"project_id",id},{"title",title},{"description","Автоадаптация   /   "+plan.Summary},{"icon_url",icon},{"report",plan.Details},{"source_hash",Digest(bytes)}}));
   File.Move(tmp,file(id));Library(title,0);status.Text="Адаптер установлен. Перезапусти игру для применения.";
  }finally{if(File.Exists(tmp))File.Delete(tmp);}
 }
}

