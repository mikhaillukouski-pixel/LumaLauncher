using System;
using System.IO;
using System.IO.Compression;
using System.Linq;
using System.Drawing;
using System.Windows.Forms;
using System.Threading.Tasks;
using System.Security.Cryptography;
using System.Text.RegularExpressions;
using J=System.Collections.Generic.Dictionary<string,object>;

partial class Hub {
 static string ShaderValues(ZipArchive zip,out string label){
  var values=new System.Collections.Generic.Dictionary<string,float>();
  var names=new[]{"Насыщенность","Контраст","Экспозиция","Свечение","Виньетка","Резкость"};
  string[][] keys={new[]{"SATURATION","T_SATURATION","TM_SATURATION","COLOR_SATURATION"},new[]{"CONTRAST","TM_CONTRAST","COLOR_CONTRAST"},new[]{"EXPOSURE","TM_EXPOSURE"},new[]{"BLOOM_STRENGTH","BLOOM_AMOUNT","BLOOM_INTENSITY","BLOOM","BLOOM_ENABLED"},new[]{"VIGNETTE_STRENGTH","VIGNETTE_AMOUNT","VIGNETTE","VIGNETTE_R"},new[]{"IMAGE_SHARPENING","SHARPEN_STRENGTH","SHARPENING","SHARPEN"}};
  long budget=8388608;
  var def=new Regex(@"(?m)^[ \t]*#[ \t]*define[ \t]+([A-Z_]+)\b(?:[ \t]+([+-]?[0-9]*\.?[0-9]+)[fF]?)?[ \t]*(?://|/\*|[\r\n]|$)");
  foreach(var entry in zip.Entries.Where(x=>Regex.IsMatch(x.FullName,@"(^|/)shaders/.+\.(glsl|fsh)$")).OrderByDescending(x=>Regex.IsMatch(x.Name,"common|settings|option|config",RegexOptions.IgnoreCase)).Take(800)){
   if(entry.Length>524288||entry.Length>budget)continue;
   budget-=entry.Length;
   using(var reader=new StreamReader(entry.Open())){
    char[] buffer=new char[(int)entry.Length];int used=reader.ReadBlock(buffer,0,buffer.Length);
    foreach(Match m in def.Matches(new string(buffer,0,used))){
     string key=m.Groups[1].Value;if(values.ContainsKey(key))continue;
     float f;if(!float.TryParse(m.Groups[2].Value,System.Globalization.NumberStyles.Float,System.Globalization.CultureInfo.InvariantCulture,out f))f=1;
     values[key]=f;
    }
   }
  }
  var list=new System.Collections.Generic.List<string>();
  float[] result={1,1,1,0,0,0};
  for(int i=0;i<keys.Length;i++){
   string key=keys[i].FirstOrDefault(values.ContainsKey);if(key==null)continue;
   float x=values[key];if(i==3&&values.ContainsKey("BLOOM_ENABLED")&&values["BLOOM_ENABLED"]<=0)x=0;
   if(i<3&&x>=10)x/=100;
   if(i==3)x=Math.Min(.45f,x*(key=="BLOOM"||key=="BLOOM_ENABLED"?.18f:1));
   if(i==4)x=Math.Min(.55f,x*.23f);
   if(i==5)x=Math.Min(.6f,x*.08f);
   result[i]=Math.Max(i==1||i==2?.4f:0,Math.Min(2,x));list.Add(names[i]);
  }
  label=string.Join(" · ",list);
  if(list.Count==0||result.SequenceEqual(new float[]{1,1,1,0,0,0}))return "";
  return string.Join(" ",result.Select(x=>x.ToString(System.Globalization.CultureInfo.InvariantCulture)));
 }
 string ShaderReport(string path,bool apply){
  if(new FileInfo(path).Length>100000000)throw new Exception("Превышен лимит 100 МБ.");
  using(var zip=ZipFile.OpenRead(path)){
   string label;var profile=ShaderValues(zip,out label);
   if(profile==""){
    if(apply)throw new Exception("Настройки не распознаны. Этот набор можно только скачать.");
    return "Только ZIP   •   Нет совместимых настроек";
   }
   if(apply)Write(Path.Combine(data,"visual-"+Path.GetFileName(path)+".txt"),profile);
   return label;
  }
 }
 string PackDir(bool shaders){return Path.Combine(root,shaders?"shaderpacks":"resourcepacks");}
 string PackKey(bool shaders){return shaders?"shaderPack":"resourcePack";}
 string ActivePack(bool shaders){
  string key=PackKey(shaders)+"=";
  var line=File.Exists(options)?File.ReadLines(options).LastOrDefault(x=>x.StartsWith(key)):null;
  return line==null?"default":line.Substring(key.Length);
 }
 void SelectPack(bool shaders,string name){
  if(game!=null&&!game.HasExited)throw new Exception("Сначала закрой игру.");
  if(shaders&&name!="default"&&name!="luma")ShaderReport(Path.Combine(PackDir(true),name),true);
  var lines=File.Exists(options)?File.ReadAllLines(options).ToList():new System.Collections.Generic.List<string>();
  string key=PackKey(shaders)+"=";
  lines.RemoveAll(a=>a.StartsWith(key));lines.Add(key+name);
  Write(options,string.Join(Environment.NewLine,lines)+Environment.NewLine);
  Packs(shaders,true);
  status.Text="Выбор сохранён   •   Изменения вступят в силу при запуске игры";
 }
 static string InspectPack(byte[] bytes,bool shaders){
  using(var zip=new ZipArchive(new MemoryStream(bytes),ZipArchiveMode.Read)){
   if(zip.Entries.Count>50000)throw new Exception("Слишком много файлов в архиве.");
   int count=0;long length=0;
   foreach(var e in zip.Entries){
    if((length+=e.Length)>1073741824)throw new Exception("Распакованный набор больше 1 ГБ.");
    if(Regex.IsMatch(e.FullName,shaders?@"(^|/)shaders/.+\.(fsh|glsl|vsh)$":@"(^|/)assets/minecraft/textures/.+\.png$")) count++;
   }
   if(count==0)throw new Exception(shaders?"В ZIP нет файлов шейдеров.":"Нет PNG-текстур Minecraft. Наборы только с моделями, звуками или шрифтами не поддерживаются.");
   return (shaders?"Файлов GLSL в архиве — ":"PNG в архиве — ")+count;
  }
 }
 void SavePack(bool sh,string name,byte[] bytes,J info){
  string path=Path.Combine(PackDir(sh),name);
  if(File.Exists(path))throw new Exception("Такой набор уже есть в коллекции.");
  info["summary"]=InspectPack(bytes,sh);
  string temp=path+"."+Guid.NewGuid().ToString("N");
  try{File.WriteAllBytes(temp,bytes);File.Move(temp,path);}
  finally{if(File.Exists(temp))File.Delete(temp);}
  if(sh)info["summary"]=ShaderReport(path,false);
  Write(Path.Combine(data,name+".json"),json.Serialize(info));
  Packs(sh,true);status.Text=S(info,"summary").StartsWith("Только ZIP")?S(info,"summary"):"Загружено   •   Нажми «Включить», чтобы применить при запуске";
 }
 void ImportPack(bool sh){
  using(var dlg=new OpenFileDialog{Filter="ZIP (*.zip)|*.zip",Title=sh?"Выбери шейдеры":"Выбери текстуры"}){
   if(dlg.ShowDialog(this)!=DialogResult.OK)return;
   if(new FileInfo(dlg.FileName).Length>100000000)throw new Exception("Лимит ZIP — 100 МБ.");
   byte[] b=File.ReadAllBytes(dlg.FileName);
   using(var hash=SHA256.Create())SavePack(sh,"local-"+BitConverter.ToString(hash.ComputeHash(b),0,10).Replace("-","")+".zip",b,new J{{"title",Path.GetFileNameWithoutExtension(dlg.FileName)},{"author","Локальный ZIP"}});
  }
 }
 async Task DownloadPack(bool sh,J hit){
  string id=ID(S(hit,"project_id"));status.Text="Выбираю выпуск   •   "+S(hit,"title");
  var versions=(object[])await Get("project/"+id+"/version");
  Func<J,bool> zip=f=>S(f,"filename").EndsWith(".zip",StringComparison.OrdinalIgnoreCase);
  var v=versions.Cast<J>().Where(x=>S(x,"project_id")==id&&A(x,"files").Cast<J>().Any(zip))
    .OrderByDescending(x=>A(x,"game_versions").Contains("1.21.1")).ThenByDescending(x=>S(x,"version_type")=="release").FirstOrDefault();
  if(v==null)throw new Exception("Для этого проекта нет ZIP.");
  var fileInfo=A(v,"files").Cast<J>().Where(zip).OrderByDescending(x=>S(x,"primary")=="True").First();
  if(Convert.ToInt64(fileInfo["size"])>100000000)throw new Exception("Лимит ZIP — 100 МБ.");
  status.Text="Скачиваю   •   "+S(fileInfo,"filename");
  var bytes=await Fetch(S(fileInfo,"url"));
  using(var sha=SHA512.Create())if(!string.Equals(BitConverter.ToString(sha.ComputeHash(bytes)).Replace("-",""),S((J)fileInfo["hashes"],"sha512"),StringComparison.OrdinalIgnoreCase))throw new Exception("Ошибка проверки SHA-512.");
  hit["release"]=S(v,"version_number");
  SavePack(sh,"luma-"+id+".zip",bytes,hit);
 }
 void Packs(bool sh,bool local,string q="",int page=0){
  ClearPage(5);
  string folder=PackDir(sh);Directory.CreateDirectory(folder);
  L("Графика",0,0,285,48,21,Color.White,body);
  B("Текстуры",355,5,148,()=>Packs(false,local),!sh,body);
  B("Шейдеры",515,5,148,()=>Packs(true,local),sh,body);
  if(local)L("Мои наборы",688,5,150,40,11,mint,body);
  else B("Мои наборы",675,5,165,()=>Packs(sh,true),false,body);
  L(sh?"Тени и вода работают на движке Luma. Из ZIP импортируются настройки постобработки. Программы Iris и OptiFine не запускаются.":"PNG блоков, предметов, мобов и интерфейса. Блоки и предметы приводятся к сетке 16 × 16.",0,52,835,48,10,muted,body);
  string active=ActivePack(sh);int y=166;
  if(local){
   B("Добавить ZIP",0,108,173,()=>ImportPack(sh),false,body);
   B("Открыть папку",185,108,173,()=>System.Diagnostics.Process.Start("explorer.exe","\""+folder+"\""),false,body);
   B(sh?"Без шейдеров":"Стандартные текстуры",370,108,235,()=>SelectPack(sh,"default"),active=="default",body);
   B("Найти на Modrinth",617,108,223,()=>Packs(sh,false),true,body);
   if(sh){
    PictureBox icon;bool native=active=="luma";
    var item=Row(y,10,"Luma   /   Живая вода","Динамические тени от солнца, отражения, рябь и преломление света. Встроено в JavaCraft.",653,out icon);
    B(native?"✓  Выключить":"Включить",660,35,162,()=>SelectPack(true,native?"default":"luma"),native,item);y+=122;
   }
   foreach(string path in Directory.GetFiles(folder,"*.zip").OrderByDescending(f=>Path.GetFileName(f)==active)){
    string name=Path.GetFileName(path);bool on=name==active;J info=null;
    try{info=json.Deserialize<J>(File.ReadAllText(Path.Combine(data,name+".json")));}catch{}
    PictureBox pic;
    var row=Row(y,sh?10:9,info==null?name:S(info,"title"),info==null?"Локальный ZIP":S(info,"author")+"    "+S(info,"release")+"\n"+S(info,"summary"),653,out pic);
    if(S(info,"project_id")!="")Artwork(pic,S(info,"project_id"),S(info,"icon_url"));
    bool unsupported=!on&&S(info,"summary").StartsWith("Только ZIP");
    B(unsupported?"Только ZIP":on?"✓  Выключить":"Включить",660,35,162,()=>{
     if(!on){if(new FileInfo(path).Length>100000000)throw new Exception("Лимит ZIP — 100 МБ.");InspectPack(File.ReadAllBytes(path),sh);}
     SelectPack(sh,on?"default":name);
    },on,row).Enabled=!unsupported;y+=122;
   }
   if(y==166)L("Здесь появятся твои наборы. Открой Modrinth или добавь ZIP с компьютера.",0,183,839,60,12,muted,body);
   status.Text="Включается один набор каждого типа   •   Перезапусти игру после смены";return;
  }
  var input=Put(new TextBox{Text=q,Font=new Font("Segoe UI",13),BackColor=panel,ForeColor=Color.White},0,113,480,36,body);
  B("Поиск",492,108,210,()=>Packs(sh,false,input.Text),true,body);
  input.KeyDown+=(o,e)=>{if(!busy&&e.KeyCode==Keys.Enter){e.SuppressKeyPress=true;Packs(sh,false,input.Text);}};
  B("‹",715,108,55,()=>Packs(sh,false,q,page-20),false,body).Enabled=page>0;
  var next=B("›",782,108,58,()=>Packs(sh,false,q,page+20),false,body);
  Run(async()=>{
   offline=false;status.Text="Поиск на Modrinth…";
   var hits=await Search(q,page,sh?"shader":"resourcepack");if(next.IsDisposed)return;
   next.Enabled=hits.Length==20;
   foreach(var h in hits){
    var hit=h;string id=ID(S(hit,"project_id"));PictureBox pic;
    var row=Row(y,sh?10:9,S(hit,"title")+"   /   "+S(hit,"author"),S(hit,"description"),665,out pic);y+=122;
    Artwork(pic,id,S(hit,"icon_url"));
    bool have=File.Exists(Path.Combine(folder,"luma-"+id+".zip"));
    B(have?"Мои наборы":"Скачать",669,36,154,()=>{if(have)Packs(sh,true);else Run(()=>DownloadPack(sh,hit));},!have,row);
   }
   status.Text=(offline?"Сохранённый каталог":"Modrinth")+"   •   Страница "+(1+page/20)+(hits.Length==0?"   •   Ничего не найдено":"");
  });
 }
}
