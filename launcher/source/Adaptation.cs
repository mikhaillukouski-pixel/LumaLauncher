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

 sealed class Port{
  public readonly string Project,Version,Id,Entry,Name,Note,Sha;
  public Port(string project,string version,string id,string entry,string name,string note,string sha){
   Project=project;Version=version;Id=id;Entry=entry;Name=name;Note=note;Sha=sha;
  }
 }
 static readonly Port[] ports={
  new Port("8bOImuGU","8T4BLoiy","logical_zoom","Zoom","Logical Zoom","Удерживай C для приближения и плавного движения камеры. Используется код мода.","3914D15F37FC208496A13E8956988FC8CBE4B7673E39B4835748FF3655267F4F3D99E39EE4926880D562663E354966096E4B1ABA65C5C66DED947DD7A28CC1ED"),
  new Port("OhduvhIc","54SOuTss","veinminer","Veins","Veinminer","Адаптация добычи. Крадись с киркой, чтобы добыть до 64 соседних блоков одной руды.","B9D142FA719D4B261E2DB1ECB132017C3DF19874D1F3B5FA7DD5856507F653504C0D2AEA4FD6FA10061285D247866794C2ED9F7993423303A0174DBA38CCFC47"),
  new Port("EsAfCjCV","b5ZiCjAr","appleskin","Food","AppleSkin","Частично. Насыщение, подсказки еды и прогноз пополнения голода на панели.","ACCBB36B863BDEAAEB001F7552534F3BDF0F27556795CF8E813F9B32E7732450EC5133DA5E0EC9B92DC22588C48FFB61577C375F596DC351F15C15CE6A6F4228"),
  new Port("smUP7V3r","hd7faPRH","durabilitytooltip","Wear","Durability Tooltip","Показывает остаток прочности и процент в подсказке предмета.","777B739DB6DEBE3351ED10A7CAB21528CD06409BE5D4F241752632C5E53DDB36DF9169115CF3461054208CA443DBE3241CC06E0074FA045A7375F497AC3789FE"),
  new Port("flHpkyzN","YouE7Rzi","mr_no_creepergrief","Creepers","No Creeper Grief","Взрывы криперов наносят урон, но сохраняют блоки. На динамит не влияет.","AC73F10F5CA75E233D0B0E796BBD5363BF782E09FC486D332E78F8F7D679FDBE03ADBCF402A110D689E9A5F814B36F6649F718B48ED2CCB05098955574FBCC62"),
  new Port("IHmpzGtW","oZF7xGtg","no_nether_portal_overlay","Portal","No Nether Portal Overlay","Убирает фиолетовую пелену портала. Телепортация остаётся включённой.","D1482E1426A5A85F8DDCC46FCAE88F72F6B65C1ED7DE3BFDCEBDE29B449520B61E33DD32EDB502779B80F22E71F36879F8D6DEA3F87BC804AA7F6DBC426C80A3"),
 };
 static Port Profile(string project){return ports.FirstOrDefault(x=>x.Project==project);}
 string AdaptedPath(Port p){return Path.Combine(dir,"adapted-"+p.Project+".jar");}
 bool HasPort(Port p){return File.Exists(AdaptedPath(p))||File.Exists(AdaptedPath(p)+".disabled");}
 static string Digest(byte[] bytes){
  using(var sha=SHA512.Create())return BitConverter.ToString(sha.ComputeHash(bytes)).Replace("-","");
 }
 async Task DownloadPort(Port p){
  if(HasPort(p)){Library(p.Name,0);return;}
  status.Text="Загружаю и проверяю "+p.Name+"…";
  var version=(J)await Get("version/"+p.Version);
  if(S(version,"project_id")!=p.Project || S(version,"id")!=p.Version || !A(version,"game_versions").Contains("1.21.1")||!A(version,"loaders").Contains("fabric"))
   throw new Exception("Изменились сведения о совместимом выпуске.");
  var f=A(version,"files").Cast<J>().FirstOrDefault(x=>S((J)x["hashes"],"sha512").ToUpperInvariant()==p.Sha);
  if(f==null)throw new Exception("Не найден проверенный выпуск "+p.Name);
  var bytes=await Fetch(S(f,"url"));
  MakePort(p,bytes);
 }
 static void PutEntry(ZipArchive output,string name,byte[] bytes){
  using(var stream=output.CreateEntry(name).Open())stream.Write(bytes,0,bytes.Length);
 }
 static byte[] ReadPart(ZipArchive source,string key,int limit){
  var e=source.GetEntry(key);
  if(e==null||e.Length>limit)throw new Exception("Неподдерживаемый файл: "+key);
  using(var input=e.Open())using(var ms=new MemoryStream()){input.CopyTo(ms);return ms.ToArray();}
 }
 void MakePort(Port p,byte[] bytes){
  if(Digest(bytes)!=p.Sha)throw new Exception("Контрольная сумма "+p.Name+" не совпала.");
  if(HasPort(p)){Library(p.Name,0);return;}
  var original=Manifest(bytes);
  if(S(original,"id")!=p.Id)throw new Exception("Идентификатор мода не совпал.");
  if(p.Entry=="Zoom" && MessageBox.Show(this,"Logical Zoom 0.0.26 будет выполнять исходный код зума из проверенного выпуска Modrinth. Подключить его к JavaCraft?","Установка Logical Zoom",MessageBoxButtons.YesNo,MessageBoxIcon.Question)!=DialogResult.Yes){status.Text="Установка отменена";return;}
  Assemble(p,bytes);
  Library(p.Name,0);status.Text=p.Name+" подключён. Изменения вступят в силу при запуске игры.";
 }
 void Assemble(Port p,byte[] bytes){
  if(Digest(bytes)!=p.Sha)throw new Exception("Файл не прошёл проверку.");
  var original=Manifest(bytes);
  string dest=AdaptedPath(p),tmp=Path.Combine(dir,Guid.NewGuid()+".part");
  try{
   using(var source=new ZipArchive(new MemoryStream(bytes),ZipArchiveMode.Read))
   using(var output=ZipFile.Open(tmp,ZipArchiveMode.Create)){
    var m=new J{{"schemaVersion",1},{"id","luma_port_"+p.Entry.ToLowerInvariant()},{"name",p.Name},
     {"description",p.Note},{"version","1.0.0"},{"environment","client"},
     {"entrypoints",new J{{"client",new[]{"luma.adapters."+p.Entry}}}},
     {"depends",new J{{"javacraft","1.x"},{"fabricloader",">=0.19.3"}}},
     {"custom",new J{{"luma:project",p.Project},{"luma:release",p.Version},{"luma:upstream",S(original,"version")},{"luma:sha512",p.Sha}}}};
    string icon=S(original,"icon");
    if(icon!=""&&source.GetEntry(icon)!=null&&source.GetEntry(icon).Length<=2097152){
     PutEntry(output,"preview.png",ReadPart(source,icon,2097152));m["icon"]="preview.png";
    }
    string folder=Path.Combine(data,"adapters");
    string entry="luma/adapters/"+p.Entry+".class";
    PutEntry(output,entry,File.ReadAllBytes(Path.Combine(folder,entry)));
    if(p.Entry=="Zoom"){
     foreach(string path in Directory.GetFiles(Path.Combine(folder,"net"),"*.class",SearchOption.AllDirectories))
      PutEntry(output,path.Substring(folder.Length+1).Replace('\\','/'),File.ReadAllBytes(path));
     foreach(string key in new[]{"com/logicalgeekboy/logical_zoom/LogicalZoom.class","com/logicalgeekboy/logical_zoom/mixin/LogicalZoomMixin.class"})
      PutEntry(output,key,ReadPart(source,key,262144));
    }
    if(p.Entry=="Veins"){
     var groups=(object[])json.DeserializeObject(Encoding.UTF8.GetString(ReadPart(source,"default_groups.json",65536)));
     if(!groups.Cast<J>().Any(g=>A(g,"blocks").Contains("#c:ores")&&A(g,"tools").Contains("#minecraft:pickaxes")))
       throw new Exception("Не найдена группа руд для кирок.");
    }
    PutEntry(output,"fabric.mod.json",Encoding.UTF8.GetBytes(json.Serialize(m)));
   }
   CheckMods(Manifest(tmp),null);
   File.Move(tmp,dest);
  }finally{if(File.Exists(tmp))File.Delete(tmp);}
 }
 void Supported(){
  ClearPage(1);
  L("Проверенные адаптеры",0,0,530,48,21,Color.White,body);
  B("Любой мод Modrinth",620,5,220,()=>Catalog(0,"",true),false,body);
  L("Luma скачает проверенный выпуск и соберёт мод для JavaCraft. В карточке указаны доступные функции.",0,52,838,47,10,muted,body);
  int y=105;
  int[] art={6,2,5,4,3,10};
  foreach(var p in ports){
   PictureBox box;var row=Row(y,art[(y-105)/122],p.Name,p.Note,660,out box);
   bool installed=HasPort(p);
   B(installed?"В библиотеке":"Адаптировать",666,35,158,()=>{if(installed)Library(p.Name,0);else Run(()=>DownloadPort(p));},!installed,row);
   y+=122;
  }
  status.Text="Для других модов используй автоадаптацию с Modrinth или импорт файла.";
 }
}

