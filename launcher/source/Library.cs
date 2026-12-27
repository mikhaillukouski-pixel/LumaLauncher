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

 static string FindJava(){
  foreach(string p in new[]{Path.Combine(root,"runtime","bin","java.exe"),Path.Combine(Environment.GetEnvironmentVariable("JAVA_HOME")??root,"bin","java.exe")})
   if(File.Exists(p))return p;
  return "java.exe";
 }
 readonly string[] ids={"compass","sundial","toolkit","sodium","pulse","vitals","weather","home","breath"};
 readonly string[] titles={"Координаты","Солнечные часы","Прочность","Sodium 0.8.15","Частота кадров","Состояние","Погода","До спавна","Запас воздуха"};
 readonly string[] notes={"Координаты X, Y и Z в углу экрана без отладки.","Время мира в формате часов и минут.","Остаток прочности инструмента в руке.","Частичная поддержка. Сортировка и видимость чанков.","Счётчик FPS поверх игры без экрана отладки.","Здоровье, сытость и очки брони в одной строке.","День мира, осадки и текущее измерение.","Расстояние по горизонтали до спавна мира.","Остаток воздуха в процентах при погружении."};
 readonly string[] icons={"compass_16","clock_00","diamond_pickaxe","redstone","feather","golden_apple","spyglass","map","heart_of_the_sea","knowledge_book","ender_eye"};
 string stock(int i){return Path.Combine(data,"stock",ids[i]+".jar");}
 string target(int i){return Path.Combine(dir,"luma-"+ids[i]+".jar");}
 static bool Off(string path){return path.EndsWith(".disabled",StringComparison.OrdinalIgnoreCase);}
 static string Plain(string path){return Off(path)?path.Substring(0,path.Length-9):path;}
 static bool Jar(string path){return Plain(path).EndsWith(".jar",StringComparison.OrdinalIgnoreCase);}
 string[] Files(){return Directory.GetFiles(dir).Where(p=>Jar(p)||Plain(p).EndsWith(".jcm",StringComparison.OrdinalIgnoreCase)).OrderBy(p=>p).ToArray();}
 static J Manifest(byte[] bytes){
  using(var zip=new ZipArchive(new MemoryStream(bytes),ZipArchiveMode.Read)){
   var e=zip.GetEntry("fabric.mod.json");
   if(e==null||e.Length>262144)throw new Exception("Нет описания Fabric.");
   using(var reader=new StreamReader(e.Open()))return json.Deserialize<J>(reader.ReadToEnd());
  }
 }
 static J Manifest(string path){
  if(new FileInfo(path).Length>100000000)throw new Exception("Файл больше 100 МБ.");
  using(var zip=ZipFile.OpenRead(path)){
   var e=zip.GetEntry("fabric.mod.json");
   if(e==null||e.Length>262144)throw new Exception(Path.GetFileName(path)+" — нет описания Fabric.");
   using(var reader=new StreamReader(e.Open()))return json.Deserialize<J>(reader.ReadToEnd());
  }
 }
 static J Dependencies(J m){return m!=null&&m.ContainsKey("depends")?m["depends"] as J:null;}
 static bool Native(J m){
  var d=Dependencies(m);
  return Regex.IsMatch(S(m,"id"),@"\A[a-z][a-z0-9_-]{1,63}\z")&&d!=null&&d.ContainsKey("javacraft")&&!d.ContainsKey("minecraft")&&S(m,"environment")!="server";
 }
 void CheckMods(J add,string skip){
  var list=Files().Where(p=>p!=skip&&Jar(p)&&!Off(p)).Select(p=>Manifest(p)).ToList();
  if(add!=null)list.Add(add);
  var known=new HashSet<string>{"javacraft","fabricloader","java","mixinextras"};
  foreach(var m in list){
   if(!Native(m))throw new Exception(S(m,"id")+" — нет поддержки JavaCraft. Отключи мод в библиотеке.");
   if(!known.Add(S(m,"id")))throw new Exception("Повторяется мод "+S(m,"id"));
  }
  foreach(var m in list)foreach(var dep in Dependencies(m).Keys)
   if(!known.Contains(dep))throw new Exception(S(m,"id")+" требует "+dep+". Сначала включи зависимость.");
 }
 void Toggle(int i,Action done){
  string path=target(i);
  if(File.Exists(path)){Switch(path);done();return;}
  if(i==3){Run(()=>EnableSodium(null));return;}
  if(File.Exists(path+".disabled"))Switch(path+".disabled");
  else {CheckMods(Manifest(stock(i)),null);File.Copy(stock(i),path);}
  done();
 }
 void Switch(string path){
  if(Jar(path)){
   if(Off(path))CheckMods(Manifest(path),null);
   else {
    string id="";
    try{id=S(Manifest(path),"id");}catch{}
    foreach(string p in Files().Where(p=>p!=path&&Jar(p)&&!Off(p))){
     J other;try{other=Manifest(p);}catch{continue;}
     var deps=Dependencies(other);
     if(deps!=null&&deps.ContainsKey(id))throw new Exception("Сначала отключи "+S(other,"name"));
    }
   }
  }
  File.Move(path,Off(path)?Plain(path):path+".disabled");
 }
 void Import(){
  using(var picker=new OpenFileDialog{Filter="Дополнения JavaCraft|*.jar;*.zip;*.jcm"}){
   if(picker.ShowDialog()==DialogResult.OK)OpenLocal(picker.FileName);
  }
 }
 void OpenLocal(string path){
  Run(async()=>{
   if(new FileInfo(path).Length>100000000)throw new Exception("Файл больше 100 МБ.");
   await Accept(await Task.Run(()=>File.ReadAllBytes(path)),Path.GetFileName(path),"Локальный файл");
  });
 }
 void FromLink(){
  using(var form=new Form{Text="Загрузка по ссылке",ClientSize=new Size(570,165),BackColor=bg,StartPosition=FormStartPosition.CenterParent,FormBorderStyle=FormBorderStyle.FixedDialog,MaximizeBox=false,MinimizeBox=false,Font=Font}){
   L("Страница Modrinth или прямая HTTPS-ссылка на JAR, ZIP, JCM",18,10,530,36,11,Color.White,form);
   var url=Put(new TextBox(),18,54,530,30,form);
   form.AcceptButton=B("Скачать",387,104,161,()=>form.DialogResult=DialogResult.OK,true,form);
   if(form.ShowDialog(this)!=DialogResult.OK)return;
   Uri u;if(!Uri.TryCreate(url.Text.Trim(),UriKind.Absolute,out u)||u.Scheme!="https"||u.UserInfo!="")throw new Exception("Нужна прямая HTTPS-ссылка.");
   Run(async()=>{
    status.Text="Загрузка с "+u.Host+"…";
    var project=Regex.Match(u.AbsolutePath,@"^/(mod|datapack)/([a-zA-Z0-9_-]+)/?$");
    if((u.Host=="modrinth.com"||u.Host=="www.modrinth.com")&&project.Success){
     bool currentMods=fabric;var hit=(J)await Get("project/"+project.Groups[2].Value);
     hit["project_id"]=S(hit,"id");fabric=project.Groups[1].Value=="mod";
     try{await Install(hit,fabric);}finally{fabric=currentMods;}
     return;
    }
    using(var resp=await http.GetAsync(u)){
     if((int)resp.StatusCode>=300&&(int)resp.StatusCode<400)throw new Exception("Ссылка перенаправляет. Укажи прямой адрес файла.");
     resp.EnsureSuccessStatusCode();
     await Accept(await resp.Content.ReadAsByteArrayAsync(),Path.GetFileName(u.LocalPath),u.Host);
    }
   });
  }
 }
 async Task Accept(byte[] bytes,string name,string origin){
  status.Text="Проверяю дополнение…";
  string hash;using(var sha=SHA256.Create())hash=BitConverter.ToString(sha.ComputeHash(bytes)).Replace("-","");
  string key=hash.Substring(0,24);
  if(name.EndsWith(".jcm",StringComparison.OrdinalIgnoreCase)){
   string tmp=Path.Combine(dir,Guid.NewGuid()+".part");
   try{
    File.WriteAllBytes(tmp,bytes);
    int count=0;string summary=await Task.Run(()=>Stats(RunReader("out;libs/*","javacraft.RecipeMods",tmp),out count));
    if(count==0||File.Exists(file(key)+".disabled"))throw new Exception("Нет совместимых данных или пакет уже установлен.");
    File.Move(tmp,file(key));Write(meta(key),json.Serialize(new J{{"title",name},{"description",summary}}));
    Library();status.Text="Пакет установлен";
   }finally{File.Delete(tmp);}
   return;
  }
  J m=null;using(var z=new ZipArchive(new MemoryStream(bytes),ZipArchiveMode.Read)){
   if(z.GetEntry("fabric.mod.json")!=null)m=Manifest(bytes);
  }
  string id=S(m,"id");
  var port=ports.FirstOrDefault(x=>x.Id==id&&x.Sha==Digest(bytes));
  if(port!=null){MakePort(port,bytes);return;}
  if(id=="sodium"&&Authentic(bytes)){
   string tmp=Path.Combine(dir,Guid.NewGuid()+".part");
   try{File.WriteAllBytes(tmp,bytes);await EnableSodium(tmp);}finally{File.Delete(tmp);}return;
  }
  if(!Native(m)){
   await AutoAdapt(bytes,key,S(m,"name")!=""?S(m,"name"):Path.GetFileNameWithoutExtension(name),"");return;
  }
  if(ids.Contains(id.Replace("luma_","")))throw new Exception("Этот мод доступен в каталоге Luma.");
  foreach(string p in Files().Where(Jar)){
   J other;try{other=Manifest(p);}catch{continue;}
   if(S(other,"id")==id)throw new Exception("Мод уже есть в библиотеке.");
  }
  string to=Path.Combine(dir,"custom-"+id+".jar.disabled");
  if(MessageBox.Show(this,"Источник: "+origin+"\n"+S(m,"name")+"  "+S(m,"version")+"  ("+id+")\n"+S(m,"description").Substring(0,Math.Min(400,S(m,"description").Length))+"\n\nПосле включения мод сможет выполнять код на компьютере. Сохранить его выключенным?","Установка мода",MessageBoxButtons.YesNo,MessageBoxIcon.Warning,MessageBoxDefaultButton.Button2)!=DialogResult.Yes){status.Text="Установка отменена";return;}
  using(var output=new FileStream(to,FileMode.CreateNew,FileAccess.Write))output.Write(bytes,0,bytes.Length);
  Library();status.Text="Мод добавлен. Включай только моды из доверенных источников.";
 }
}

