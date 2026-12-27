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

partial class Hub:Form {
 static string root=AppDomain.CurrentDomain.BaseDirectory, data=Path.Combine(root,"launcher"), java=FindJava();
 const string api="https://api.modrinth.com/v2/";
 static JavaScriptSerializer json=new JavaScriptSerializer{MaxJsonLength=12000000,RecursionLimit=48};
 static HttpClient http=new HttpClient(new HttpClientHandler{AllowAutoRedirect=false,AutomaticDecompression=DecompressionMethods.GZip|DecompressionMethods.Deflate}){Timeout=TimeSpan.FromSeconds(35),MaxResponseContentBufferSize=100000000};
 static string S(J j,string k){return j!=null&&j.ContainsKey(k)?Convert.ToString(j[k]):"";}
 static object[] A(J j,string k){return j.ContainsKey(k)&&j[k] is System.Collections.IEnumerable?((System.Collections.IEnumerable)j[k]).Cast<object>().ToArray():new object[0];}
 static string ID(string s){if(!Regex.IsMatch(s,@"\A[a-zA-Z0-9]{5,32}\z"))throw new Exception("Некорректный ID");return s;}
 static void Write(string file,string str){
  string tmp=file+"."+Guid.NewGuid().ToString("N"); File.WriteAllText(tmp,str,new UTF8Encoding(false));
  if(File.Exists(file))File.Replace(tmp,file,null);else File.Move(tmp,file);
 }
 static async Task<byte[]> Fetch(string url){
  if(!url.StartsWith(api)&&!url.StartsWith("https://cdn.modrinth.com/data/"))throw new Exception("Неизвестный источник");
  for(int n=0;;n++){
   try{using(var r=await http.GetAsync(url)){
    if((int)r.StatusCode==429)throw new Exception("Лимит Modrinth. Повтори через минуту.");
    return await r.EnsureSuccessStatusCode().Content.ReadAsByteArrayAsync();
   }}catch(HttpRequestException){if(n==1)throw;}await Task.Delay(750);
  }
 }
 static async Task<object> Get(string path){return json.DeserializeObject(Encoding.UTF8.GetString(await Fetch(api+path)));}
 bool fabric;
 string dir{get{return Path.Combine(root,"mods");}}
 string ext{get{return ".jcm";}}
 string db{get{return Path.Combine(data,"recipes");}}
 string file(string id){return Path.Combine(dir,"jc-"+ID(id)+ext);}
 string meta(string id){return Path.Combine(db,ID(id)+".json");}
 J read(string id){return File.Exists(meta(id))?json.Deserialize<J>(File.ReadAllText(meta(id))):null;}
 string loader{get{return fabric?"fabric":"datapack";}}
 async Task<J[]> Search(string q,int start,string kind=null){
  string facets=kind!=null?json.Serialize(new[]{new[]{"project_type:"+kind}}):fabric?json.Serialize(new[]{new[]{"project_type:mod"}}):json.Serialize(new[]{new[]{"project_type:datapack"},new[]{"versions:1.21.1"},new[]{"categories:datapack"}});
  string path="search?limit=20&offset="+start+"&query="+Uri.EscapeDataString(q)+"&facets="+Uri.EscapeDataString(facets);
  string cache=Path.Combine(db,"search-"+BitConverter.ToString(SHA256.Create().ComputeHash(Encoding.UTF8.GetBytes(path)))+".cache");
  J res;
  try{res=(J)await Get(path);Write(cache,json.Serialize(res));}
  catch{if(!File.Exists(cache))throw new Exception("Каталог недоступен. Проверь интернет или открой локальные моды.");res=json.Deserialize<J>(File.ReadAllText(cache));offline=true;}
  return A(res,"hits").Cast<J>().ToArray();
 }
 static string ingredient(object x){
  string k=x as string;
  J o=x as J;
  if(o!=null)k=o.ContainsKey("tag")?"#"+S(o,"tag"):S(o,"item");
  if(k==null||!Regex.IsMatch(k,@"\A#?([a-z0-9_.-]{1,64}:)?[a-z0-9_./-]{1,128}\z"))throw new FormatException();
  return k;
 }
 static string ConvertRecipes(byte[] zip){
  var lines=new List<string>();long size=0;
  using(var z=new ZipArchive(new MemoryStream(zip),ZipArchiveMode.Read)){
   foreach(var e in z.Entries){
    var loot=Regex.Match(e.FullName,@"\Adata/minecraft/loot_tables?/(blocks|entities)/([a-z0-9_]{1,90})\.json\z");
    if((!loot.Success&&!Regex.IsMatch(e.FullName,@"^data/[\w.-]+/recipes?/.+\.json$"))||e.Length>65536)continue;
    if((size+=e.Length)>8000000||lines.Count>=3000)break;
    try{
     using(var s=new StreamReader(e.Open())){
      var j=(J)json.DeserializeObject(s.ReadToEnd());if(loot.Success){lines.Add(LootLine(j,loot));continue;}var result=j["result"] as J??new J{{"id",j["result"]}};
      if(result.ContainsKey("components"))continue;
      string output=ingredient(result.ContainsKey("id")?result["id"]:result["item"]);
      int count=result.ContainsKey("count")?Convert.ToInt32(result["count"]):1;
      int w=0,h=0;var parts=new List<string>();
      switch(S(j,"type").Replace("minecraft:","")){
       case "smelting":case "blasting":case "smoking":case "stonecutting":
        if(j.ContainsKey("count"))count=Convert.ToInt32(j["count"]);
        lines.Add("@process "+S(j,"type").Replace("minecraft:","")+" "+ingredient(j["ingredient"])+" "+output+" "+count);continue;
       case "crafting_shapeless":parts.AddRange(A(j,"ingredients").Select(ingredient));break;
       case "crafting_shaped":
        var keys=(J)j["key"];var pattern=A(j,"pattern").Cast<string>().ToList();
        while(pattern.Count>0&&pattern[0].Trim()=="")pattern.RemoveAt(0);
        while(pattern.Count>0&&pattern.Last().Trim()=="")pattern.RemoveAt(pattern.Count-1);
        if(pattern.Count==0||pattern.Any(rowText=>rowText.Length!=pattern[0].Length||rowText.Length>3))continue;
        int left=pattern.Min(rowText=>rowText.Length-rowText.TrimStart().Length),right=pattern.Max(rowText=>rowText.TrimEnd().Length);
        foreach(string row in pattern.Select(rowText=>rowText.Substring(left,right-left))){
         if(h++==0)w=row.Length;
         if(row.Length!=w||w<1||w>3||h>3)throw new FormatException();
         foreach(char c in row)parts.Add(c==' '?"_":ingredient(keys[c.ToString()]));
        }break;
       default:continue;
      }
      if(parts.Count>0&&parts.Count<=9)lines.Add(output+" "+count+" "+w+" "+h+" "+string.Join(" ",parts));
     }
    }catch(Exception){continue;}
   }
  }
  return string.Join("\n",lines);
 }
 static int Validate(string path){int loot;return Validate(path,out loot);}
 static int Validate(string path,out int loot){
  var pi=new ProcessStartInfo(java,"--enable-native-access=ALL-UNNAMED -cp \"out;libs\\*\" javacraft.RecipeMods \""+path+"\""){WorkingDirectory=root,UseShellExecute=false,CreateNoWindow=true,RedirectStandardOutput=true};
  using(var p=Process.Start(pi)){
   string output=p.StandardOutput.ReadToEnd(); p.WaitForExit();
   var m=Regex.Match(output,@"recipes=(\d+)");
   if(!m.Success||p.ExitCode!=0)throw new Exception("Не удалось запустить проверку рецептов JavaCraft.");
   var tables=Regex.Match(output,@"loot=(\d+)");loot=tables.Success?int.Parse(tables.Groups[1].Value):0;
   return int.Parse(m.Groups[1].Value);
  }
 }
 static Color bg=Color.FromArgb(15,19,29),panel=Color.FromArgb(28,35,49),mint=Color.FromArgb(107,239,199),muted=Color.FromArgb(173,187,209);
 Label status; TextBox query=new TextBox();Panel prefs=new Panel(),body=new Panel();
 NumericUpDown ram,dist,fps,fov;CheckBox sync,full,hide;
 bool busy,offline;int offset;string term="";
 T Put<T>(T c,int x,int y,int w,int h,Control owner=null) where T:Control{
  c.SetBounds(x,y,w,h);(owner??this).Controls.Add(c);return c;
 }
 Label L(string s,int x,int y,int w,int h,float sz,Color color,Control parent=null){
  return Put(new Label{Text=s,Font=new Font("Segoe UI",sz,sz>=15?FontStyle.Bold:FontStyle.Regular),ForeColor=color,AutoEllipsis=true,TextAlign=ContentAlignment.MiddleLeft},x,y,w,h,parent);
 }
 Button B(string s,int x,int y,int w,Action click,bool green=false,Control parent=null){
  var b=Put(new Button{Text=s,BackColor=green?mint:panel,ForeColor=green?bg:Color.White,FlatStyle=FlatStyle.Flat,Cursor=Cursors.Hand},x,y,w,40,parent);
  b.FlatAppearance.BorderSize=0;b.Click+=(o,e)=>{if(!busy)try{click();}catch(Exception ex){Error(ex);}};return b;
 }
 NumericUpDown N(string s,int y,int val,int min,int max){
  L(s,15,y,300,36,11,Color.White,prefs);
  return Put(new NumericUpDown{Minimum=min,Maximum=max,Value=Math.Max(min,Math.Min(max,val)),BackColor=panel,ForeColor=Color.White},365,y+6,115,35,prefs);
 }
 CheckBox C(string s,int y,bool val){return Put(new CheckBox{Text=s,Checked=val},15,y,550,34,prefs);}
 void Error(Exception ex){status.Text="Ошибка  ·  "+ex.GetBaseException().Message;try{File.WriteAllText(Path.Combine(data,"last-error.log"),ex.ToString());}catch(IOException){}}
 async void Run(Func<Task> fn){
  if(busy)return;busy=true;UseWaitCursor=true;
  try{await fn();}catch(Exception ex){if(!IsDisposed)Error(ex);}finally{busy=false;if(!IsDisposed)UseWaitCursor=false;}
 }
 string options{get{return Path.Combine(root,"options.txt");}}
 string config{get{return Path.Combine(data,"settings.json");}}
 int Ini(string name,int def){
  int value;var m=Regex.Match(File.Exists(options)?File.ReadAllText(options):"","(?m)^"+name+@"=(\d+)");
  return int.TryParse(m.Groups[1].Value,out value)?value:def;
 }
 bool Flag(string name){return File.Exists(options)&&File.ReadAllText(options).Contains(name+"=true");}
 void Save(){
  if(game!=null&&!game.HasExited)throw new Exception("Сначала закрой игру.");
  Write(config,json.Serialize(new J{{"ram",ram.Value},{"hide",hide.Checked}}));
  var lines=File.Exists(options)?File.ReadAllLines(options).ToList():new List<string>();
  foreach(var pair in new J{{"renderDistance",dist.Value},{"maxFps",fps.Value},{"fov",fov.Value},{"fullscreen",full.Checked},{"vsync",sync.Checked}}){
   lines.RemoveAll(a=>a.StartsWith(pair.Key+"="));lines.Add(pair.Key+"="+pair.Value.ToString().ToLowerInvariant());
  }
  Write(options,string.Join(Environment.NewLine,lines)+Environment.NewLine);
  status.Text="Настройки сохранены";
 }

 const string sodiumHash="76C151DEFAFCEE9AEDCDFAEE142BC9CA426BD2B2CCCD15994E10C5A4ED8D7E0C3E2B38466CD3B4810D125908A091576F6E5E9908BE016DC62FB6C23843E4F8A0";
 static bool Authentic(byte[] bytes){
   using(var sha=SHA512.Create())return BitConverter.ToString(sha.ComputeHash(bytes)).Replace("-","")==sodiumHash;
 }
 async Task EnableSodium(string local){
  string folder=Path.Combine(data,"compat"),dest=Path.Combine(folder,"sodium.jar");
  Directory.CreateDirectory(folder);
  byte[] bytes=null;
  if(local!=null){
   if(new FileInfo(local).Length>32000000)throw new Exception("Не подходит версия файла.");
   bytes=File.ReadAllBytes(local);
  }else if(!File.Exists(dest)||!Authentic(File.ReadAllBytes(dest))){
   status.Text="Загружаю Sodium 0.8.15 с Modrinth…";
   var version=(J)await Get("version/P6SEPTir");
   var mod=A(version,"files").Cast<J>().First(m=>S((J)m["hashes"],"sha512").ToUpperInvariant()==sodiumHash);
   bytes=await Fetch(S(mod,"url"));
  }
  if(bytes!=null){
   if(!Authentic(bytes))throw new Exception("Нужен Sodium 0.8.15 для Fabric 1.21.1, выпуск P6SEPTir.");
   if(!File.Exists(dest)||!Authentic(File.ReadAllBytes(dest))){
    string part=dest+".tmp";
    File.WriteAllBytes(part,bytes);
    if(File.Exists(dest))File.Replace(part,dest,null);else File.Move(part,dest);
   }
  }
  if(!File.Exists(target(3))){
   CheckMods(Manifest(File.Exists(target(3)+".disabled")?target(3)+".disabled":stock(3)),null);
   if(File.Exists(target(3)+".disabled"))File.Move(target(3)+".disabled",target(3));
   else File.Copy(stock(3),target(3));
  }
  Library();status.Text="Sodium 0.8.15   /   Компоненты подключены";
 }
 async Task Install(J hit,bool checkMod=false){
  var id=ID(S(hit,"project_id"));var title=S(hit,"title");
  if(checkMod&&Profile(id)!=null){await DownloadPort(Profile(id));return;}
  if(checkMod&&id=="AANobbMI"){await EnableSodium(null);return;}
  status.Text="Проверяю  •  "+title;
  var versions=(object[])await Get("project/"+id+"/version"+(checkMod?"":"?loaders=%5B%22datapack%22%5D&game_versions=%5B%221.21.1%22%5D"));
  var v=versions.Cast<J>().Where(x=>S(x,"project_id")==id&&A(x,"files").Cast<J>().Any(f0=>S(f0,"filename").EndsWith(checkMod?".jar":".zip",StringComparison.OrdinalIgnoreCase)))
   .OrderByDescending(x=>A(x,"game_versions").Contains("1.21.1")).ThenByDescending(x=>A(x,"loaders").Contains(loader)).ThenByDescending(x=>S(x,"version_type")=="release").FirstOrDefault();
  if(v==null)throw new Exception("Нет выпуска с подходящим архивом для "+title);
  var f=A(v,"files").Cast<J>().Where(o=>S(o,"filename").EndsWith(fabric?".jar":".zip",StringComparison.OrdinalIgnoreCase)).OrderByDescending(o=>S(o,"primary")=="True").FirstOrDefault();
  if(f==null)throw new Exception("Нет подходящего файла для "+title);
   status.Text="Загрузка   /   "+title+"   /   "+S(v,"version_number");
   var bytes=await Fetch(S(f,"url"));
  string hash=BitConverter.ToString(SHA512.Create().ComputeHash(bytes)).Replace("-","").ToLowerInvariant();
  if(hash!=S((J)f["hashes"],"sha512"))throw new Exception("Не совпала контрольная сумма.");

  if(checkMod){
   J mod=null;
   using(var z=new ZipArchive(new MemoryStream(bytes),ZipArchiveMode.Read)){
    if(z.GetEntry("fabric.mod.json")!=null)mod=Manifest(bytes);
   }
   if(Native(mod)){await Accept(bytes,S(f,"filename"),"Modrinth / "+title);return;}
  }
  await AutoAdapt(bytes,id,title,S(hit,"icon_url"));
 }
 Process game;
 void Play(bool safe){
  if(game!=null&&!game.HasExited){status.Text="Игра уже запущена.";return;}
  if(!safe)CheckMods(null,null);
  string cp=safe?"out;libs/*":"launcher/loader/*;libs/*";
  var pi=new ProcessStartInfo(java,"-Xmx"+ram.Value+"G --enable-native-access=ALL-UNNAMED -cp \""+cp+"\" "+(safe?"javacraft.Main":"net.fabricmc.loader.impl.launch.knot.KnotClient")){WorkingDirectory=root,UseShellExecute=false,CreateNoWindow=true,RedirectStandardOutput=true,RedirectStandardError=true};
  string log=Path.Combine(data,"game.log");Write(log,"");
  game=new Process{StartInfo=pi,EnableRaisingEvents=true};
  DataReceivedEventHandler write=(o,e)=>{if(e.Data!=null)lock(pi){try{File.AppendAllText(log,e.Data+"\r\n");}catch(IOException){}}};
  game.OutputDataReceived+=write;game.ErrorDataReceived+=write;
  game.Exited+=(o,e)=>{if(!IsDisposed&&IsHandleCreated)BeginInvoke((Action)(()=>{status.Text=game.ExitCode==0?"Игра закрыта":"Не удалось запустить игру. Проверь моды и launcher/game.log.";if(game.ExitCode!=0)WindowState=FormWindowState.Normal;}));};
  game.Start();game.BeginErrorReadLine();game.BeginOutputReadLine();status.Text=safe?"Запуск без Fabric…":"Запуск JavaCraft с Fabric Loader…";
  if(hide.Checked)WindowState=FormWindowState.Minimized;
 }
 [STAThread] static void Main(string[] args){
  ServicePointManager.SecurityProtocol=SecurityProtocolType.Tls12;
  http.DefaultRequestHeaders.UserAgent.ParseAdd("Luma-JavaCraft/2.4 (Windows; personal desktop)");
  Application.EnableVisualStyles();
  try{
   Application.Run(new Hub());
  }catch(Exception e){MessageBox.Show(e.Message);}
 }
}




