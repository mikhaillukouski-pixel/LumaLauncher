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
 
 Button[] tabs=new Button[6];
 Panel side=new Panel();

 public Hub(){
  Text="Luma 2.4    /    JavaCraft"; Font=new Font("Segoe UI",10); ForeColor=Color.White; BackColor=bg;
  ClientSize=new Size(1110,710);FormBorderStyle=FormBorderStyle.FixedSingle;MaximizeBox=false;StartPosition=FormStartPosition.CenterScreen;
  Icon=Icon.ExtractAssociatedIcon(Application.ExecutablePath);DoubleBuffered=true;
  Directory.CreateDirectory(dir);Directory.CreateDirectory(db);
  Put(side,0,0,211,710);side.BackColor=Color.FromArgb(21,27,40);
  Pic(side,Art.Logo(128),20,26,48);
  L("Luma",79,21,128,50,23,Color.White,side);
  L("J A V A C R A F T",82,64,126,18,8,mint,side);
  L("МЕНЮ",24,119,150,22,9,muted,side);
  string[] names={"Главная","Моды","Библиотека","Рецепты","Настройки","Графика"};
  string[] symbols={"⌂","✦","▤","▦","⚙","◈"};
  for(int i=0;i<6;i++){
   int k=i;tabs[i]=B("  "+symbols[i]+"     "+names[i],12,152+i*53,187,()=>Go(k),false,side);
   tabs[i].TextAlign=ContentAlignment.MiddleLeft;tabs[i].Height=45;tabs[i].Font=new Font("Segoe UI",11);
  }
  B("Архив модов",15,502,181,Archive,false,side);
  B("Журнал игры",15,552,181,Log,false,side);
  L("Luma   2.4",23,621,169,25,11,Color.White,side);
  L("Fabric Loader   0.19.3",23,649,183,25,9,muted,side);
  Put(body,239,24,864,624);body.AutoScroll=true;
  status=L("",240,654,844,42,10,mint);
  Put(prefs,240,26,830,621);
  J conf=new J();try{if(File.Exists(config))conf=json.Deserialize<J>(File.ReadAllText(config))??new J();}catch{}
  L("Настройки",15,0,525,45,21,Color.White,prefs);
  ram=N("Память игры, ГБ",66,conf.ContainsKey("ram")?Convert.ToInt32(conf["ram"]):4,1,16);
  dist=N("Дальность прорисовки",111,Ini("renderDistance",12),2,32);
  fps=N("Ограничение FPS",156,Ini("maxFps",120),0,260);
  fov=N("Поле зрения",201,Ini("fov",80),30,110);
  sync=C("Вертикальная синхронизация",250,Flag("vsync"));full=C("Полный экран",288,Flag("fullscreen"));
  hide=C("Сворачивать лаунчер после запуска игры",326,S(conf,"hide")=="True");
  B("Сохранить",15,390,205,Save,true,prefs);
  B("Запуск без Fabric",235,390,217,()=>Play(true),false,prefs);
  L("Без Fabric игра загружает только пакеты данных.",15,450,746,35,10,muted,prefs);
  AllowDrop=true;
  DragEnter+=(o,e)=>{if(!busy&&e.Data.GetDataPresent(DataFormats.FileDrop))e.Effect=DragDropEffects.Copy;};
  DragDrop+=(o,e)=>{if(!busy){var files=(string[])e.Data.GetData(DataFormats.FileDrop);if(files.Length==1)OpenLocal(files[0]);else status.Text="Перетащи один файл."; }};
  Home();
 }
 void Log(){
  string path=Path.Combine(data,"game.log");
  using(var f=new Form{Text="Luma   /   Журнал игры",Size=new Size(850,520),StartPosition=FormStartPosition.CenterParent}){
   var box=new TextBox{Multiline=true,ReadOnly=true,ScrollBars=ScrollBars.Both,WordWrap=false,Dock=DockStyle.Fill,BackColor=bg,ForeColor=mint,Font=new Font("Consolas",10)};
   f.Controls.Add(box);box.Text=File.Exists(path)?File.ReadAllText(path):"Журнал появится после запуска игры.";
   f.Shown+=(o,e)=>{box.SelectionStart=box.TextLength;box.ScrollToCaret();};f.ShowDialog(this);
  }
 }
 void Go(int page){
  switch(page){case 0:Home();break;case 1:Store();break;case 2:Library();break;case 3:Catalog(0,term==""?"craftable":term);break;case 5:Packs(false,true);break;default:ClearPage(4);break;}
 }
 void ClearPage(int tab){
  body.SuspendLayout();
  while(body.Controls.Count>0)body.Controls[0].Dispose();
  body.AutoScrollPosition=Point.Empty;
  for(int i=0;i<tabs.Length;i++){tabs[i].BackColor=i==tab?Color.FromArgb(30,64,65):side.BackColor;tabs[i].ForeColor=i==tab?mint:muted;}
  prefs.Visible=tab==4;body.Visible=tab!=4;status.Text="";body.ResumeLayout();
 }
 PictureBox Pic(Control parent,Image img,int x,int y,int size){
  var box=Put(new PictureBox{Image=img,SizeMode=PictureBoxSizeMode.Zoom},x,y,size,size,parent);
  box.Disposed+=(o,e)=>{if(box.Image!=null)box.Image.Dispose();};return box;
 }
 Bitmap IconFor(int i){
  string path=Path.Combine(root,"texstures","item",icons[i]+".png");
  if(!File.Exists(path))return Art.Badge(3);
  using(var img=Image.FromFile(path)){
   var b=new Bitmap(64,64);using(var g=Graphics.FromImage(b)){
    g.InterpolationMode=System.Drawing.Drawing2D.InterpolationMode.NearestNeighbor;
    g.PixelOffsetMode=System.Drawing.Drawing2D.PixelOffsetMode.Half;
    g.DrawImage(img,new Rectangle(0,0,64,64),0,0,img.Width,Math.Min(img.Height,img.Width),GraphicsUnit.Pixel);
   }return b;
  }
 }
 void Home(){
  ClearPage(0);
  int active=Files().Count(p=>!Off(p)&&Jar(p)),recipes=Files().Count(p=>!Off(p)&&!Jar(p));
  var hero=Put(new Panel{BackgroundImage=Scene.Cover()},0,0,840,270,body);
  hero.Disposed+=(o,e)=>hero.BackgroundImage.Dispose();
  L("ИГРА    /    1.0.0",32,34,315,26,10,mint,hero).BackColor=Color.Transparent;
  L("JavaCraft",27,59,400,73,36,Color.White,hero).BackColor=Color.Transparent;
  L("Активных модов  "+(active+recipes)+"     •     Адаптеры данных  "+recipes,33,133,440,29,11,Color.White,hero).BackColor=Color.Transparent;
  var launch=B("▶     Играть",33,186,184,()=>Play(false),true,hero);launch.Height=49;launch.Font=new Font("Segoe UI",13,FontStyle.Bold);
  B("Мои моды",230,190,126,Library,false,hero);
  L("Подборка модов",0,284,500,49,17,Color.White,body);
  B("Все моды    →",692,289,148,Store,false,body);
  int[] picks={0,4,5};
  for(int i=0;i<3;i++)Card(picks[i],i*284,346,Home);
  B("＋    Из файла",0,574,166,Import,false,body);
  B("↓    По ссылке",178,574,166,FromLink,false,body);
  L("Можно перетащить JAR, ZIP или JCM прямо в окно.",364,574,480,40,10,muted,body);
  status.Text="Готово к запуску     •     "+ram.Value+" ГБ памяти";
 }
 void Card(int i,int x,int y,Action refresh){
  bool on=File.Exists(target(i));
  var p=Put(new Panel{BackColor=panel},x,y,272,210,body);
  Pic(p,IconFor(i),16,15,48);
  L(titles[i],76,11,194,30,11,Color.White,p).Font=new Font("Segoe UI",11,FontStyle.Bold);
  L(on?"●   Включён":File.Exists(target(i)+".disabled")?"○   Выключен":"JavaCraft",77,39,180,22,9,on?mint:muted,p);
  L(notes[i],17,67,238,69,10,muted,p);
  B(on?"Отключить":File.Exists(target(i)+".disabled")?"Включить":"Установить",16,152,240,()=>{
   int scroll=-body.AutoScrollPosition.Y;
   Toggle(i,()=>{refresh();body.AutoScrollPosition=new Point(0,scroll);});
  },!on,p).BackColor=on?Color.FromArgb(43,54,71):mint;
 }
 void Header(string title){
  L(title,0,0,435,51,21,Color.White,body);
  B("＋   Из файла",496,5,162,Import,false,body);
  B("↓   По ссылке",670,5,170,FromLink,true,body);
 }
 void Store(){
  ClearPage(1);Header("Каталог модов");
  L("9 локальных модов    /    Установка без интернета",0,53,422,38,10,muted,body);
  B("Проверенные",442,53,180,Supported,false,body);
  B("Автоадаптация    →",632,53,208,()=>Catalog(0,"",true),true,body);
  for(int i=0;i<ids.Length;i++)Card(i,i%3*284,104+i/3*222,Store);
  status.Text="Sodium использует адаптер. При отсутствии компонентов Luma скачает их с Modrinth.";
 }

 readonly System.Threading.SemaphoreSlim slots=new System.Threading.SemaphoreSlim(3);
 static Bitmap Decode(Stream s){
  var input=new MemoryStream();
  using(input){
   byte[] buffer=new byte[16384];int n;
   while((n=s.Read(buffer,0,buffer.Length))>0){if(input.Length+n>2097152)return null;input.Write(buffer,0,n);}
   input.Position=0;
   if(input.Length>=12&&Encoding.ASCII.GetString(input.GetBuffer(),8,4)=="WEBP"){
    var source=System.Windows.Media.Imaging.BitmapDecoder.Create(input,System.Windows.Media.Imaging.BitmapCreateOptions.DelayCreation,System.Windows.Media.Imaging.BitmapCacheOption.None).Frames[0];
    if(source.PixelWidth>2048||source.PixelHeight>2048)return null;
    var encoder=new System.Windows.Media.Imaging.PngBitmapEncoder();encoder.Frames.Add(source);
    using(var png=new MemoryStream()){
     encoder.Save(png);png.Position=0;
     using(var image=Image.FromStream(png))return new Bitmap(image,64,64);
    }
   }
   using(var img=Image.FromStream(input)){
   if(img.Width>2048||img.Height>2048)return null;
   return new Bitmap(img,64,64);
   }
  }
 }
 async void Artwork(PictureBox box,string id,string url){
  if(!url.StartsWith("https://cdn.modrinth.com/data/",StringComparison.Ordinal))return;
  string cache=Path.Combine(db,ID(id)+".img");
  await slots.WaitAsync();
  try{
   if(box.IsDisposed)return;
   byte[] bytes;
   if(File.Exists(cache))bytes=File.ReadAllBytes(cache);
   else {
    using(var resp=await http.GetAsync(url,HttpCompletionOption.ResponseHeadersRead)){
     resp.EnsureSuccessStatusCode();
     using(var stream=await resp.Content.ReadAsStreamAsync())
     using(var ms=new MemoryStream()){
      var buf=new byte[16384];int n;
      while((n=await stream.ReadAsync(buf,0,buf.Length))>0){if(ms.Length+n>2097152)return;ms.Write(buf,0,n);}
      bytes=ms.ToArray();
     }
    }
   }
   if(box.IsDisposed)return;
   using(var ms=new MemoryStream(bytes)){
    var image=Decode(ms);if(image==null)return;
    box.Image.Dispose();box.Image=image;
    if(!File.Exists(cache))File.WriteAllBytes(cache,bytes);
   }
  }catch{}finally{slots.Release();}
 }
 Panel Row(int y,int badge,string title,string desc,int stop,out PictureBox pic){
  var p=Put(new Panel{BackColor=panel},0,y,840,112,body);
  pic=Pic(p,IconFor(badge),15,24,64);
  L(title,96,10,stop-108,32,12,Color.White,p).Font=new Font("Segoe UI",12,FontStyle.Bold);
  var label=L(desc,96,42,stop-110,61,10,muted,p);label.TextAlign=ContentAlignment.TopLeft;
  var tip=new ToolTip{AutoPopDelay=20000};tip.SetToolTip(label,desc);p.Disposed+=(o,e)=>tip.Dispose();
  return p;
 }
 
 void Archive(){
  string folder=Path.Combine(data,"archive");
  Directory.CreateDirectory(folder);
  using(var f=new Form{Text="Luma   /   Архив",BackColor=bg,Font=Font,ClientSize=new Size(650,430),StartPosition=FormStartPosition.CenterParent,FormBorderStyle=FormBorderStyle.FixedDialog,MaximizeBox=false,MinimizeBox=false}){
   L("Восстановленные дополнения появятся в библиотеке выключенными.",17,12,620,43,10,muted,f);
   var list=Put(new ListBox{BackColor=panel,ForeColor=Color.White,BorderStyle=BorderStyle.None,IntegralHeight=false},18,66,610,284,f);
   var files=Directory.GetFiles(folder).Where(p=>Regex.IsMatch(Path.GetFileName(p),@"^\d+-.+\.(jar|jcm)$",RegexOptions.IgnoreCase)).OrderByDescending(p=>p).ToArray();
   foreach(string path in files){
    string name=Path.GetFileName(path);name=name.Substring(name.IndexOf('-')+1);
    string title=name;
    try{
     if(Jar(path))title=S(Manifest(path),"name");
     else {string k=Path.GetFileNameWithoutExtension(name).Replace("jc-","");if(Regex.IsMatch(k,@"^[a-zA-Z0-9]{5,32}$"))title=S(read(k),"title");}
    }catch{}
    list.Items.Add(title+"     /     "+name);
   }
   if(files.Length==0)list.Items.Add("Архив пока пуст.");
   else list.SelectedIndex=0;
   var restore=B("Восстановить",425,369,205,()=>{
    if(list.SelectedIndex<0)return;
    string src=files[list.SelectedIndex],name=Path.GetFileName(src);
    string dst=Path.Combine(dir,name.Substring(name.IndexOf('-')+1));
    if(File.Exists(dst)||File.Exists(dst+".disabled")){MessageBox.Show(f,"Уже есть в библиотеке.");return;}
    File.Move(src,dst+".disabled");f.DialogResult=DialogResult.OK;
   },true,f);
   restore.Enabled=files.Length>0;
   if(f.ShowDialog(this)==DialogResult.OK)Library();
  }
 }

 void Library(){Library("",0);}
 void Library(string q,int filter){
  ClearPage(2);Header("Библиотека");
  var search=Put(new TextBox{Text=q,Font=new Font("Segoe UI",13),BackColor=panel,ForeColor=Color.White},0,69,291,36,body);
  B("Найти",303,64,105,()=>Library(search.Text,filter),false,body);
  search.KeyDown+=(o,e)=>{if(e.KeyCode==Keys.Enter){e.SuppressKeyPress=true;Library(search.Text,filter);}};
  string[] names={"Все","Включены","Выключены"};
  for(int j=0;j<3;j++){int f=j;B(names[j],430+j*139,64,132,()=>Library(search.Text,f),filter==j,body);}
  int y=125;
  foreach(string path in Files()){
   bool off=Off(path);if((filter==1&&off)||(filter==2&&!off))continue;
   string p=Plain(path),title=Path.GetFileNameWithoutExtension(p),desc="",id="",url="";
   int i=Array.IndexOf(ids,title.Replace("luma-","")); J m=null;
   try{
    if(i>=0){title=titles[i];desc=notes[i];}
    else if(Jar(p)){
     m=Manifest(path);if(S(m,"name")!="")title=S(m,"name");
     var matched=ports.FirstOrDefault(x=>Path.GetFileName(AdaptedPath(x))==Path.GetFileName(p));
     desc=matched!=null?"Адаптация   /   "+matched.Note:S(m,"version")+"   /   "+(Native(m)?"JavaCraft":"Требуется адаптация")+"   "+S(m,"description");
    }else{
     id=title.Replace("jc-","");
     if(Regex.IsMatch(id,@"\A[a-zA-Z0-9]{5,32}\z")){var md=read(id);if(md!=null){title=S(md,"title");desc=S(md,"description");url=S(md,"icon_url");}}
     if(desc=="")desc="Пакет рецептов";
    }
   }catch{desc="Не удалось прочитать описание. Проверь файл.";}
   if((title+" "+desc+" "+Path.GetFileName(p)).IndexOf(q,StringComparison.OrdinalIgnoreCase)<0)continue;
   PictureBox pic;var row=Row(y,i>=0?i:Jar(p)?10:9,title,desc,553,out pic);y+=122;
   if(url!="")Artwork(pic,id,url);
   if(m!=null&&S(m,"icon")!="")try{
    using(var zip=ZipFile.OpenRead(path)){
     var entry=zip.GetEntry(S(m,"icon"));if(entry!=null&&entry.Length<=2097152)using(var s=entry.Open()){
      var bitmap=Decode(s);if(bitmap!=null){pic.Image.Dispose();pic.Image=bitmap;}
     }
    }
   }catch{}
   L(off?"○   Выключено":"●   Включено",565,10,210,29,9,off?muted:mint,row);
   B(off?"Включить":"Отключить",563,49,135,()=>{
    if(off&&i==3){Run(()=>EnableSodium(null));return;}
    int scroll=-body.AutoScrollPosition.Y;Switch(path);Library(q,filter);body.AutoScrollPosition=new Point(0,scroll);
   },off,row).BackColor=off?mint:Color.FromArgb(43,54,71);
   B("Убрать",708,49,116,()=>{
    if(MessageBox.Show(this,"Переместить «"+title+"» в архив лаунчера?","Библиотека",MessageBoxButtons.YesNo)!=DialogResult.Yes)return;
    string folder=Path.Combine(data,"archive");Directory.CreateDirectory(folder);
    if(!off)Switch(path);
    File.Move(p+".disabled",Path.Combine(folder,DateTime.Now.Ticks+"-"+Path.GetFileName(p)));Library(q,filter);
   },false,row).ForeColor=Color.LightSalmon;
  }
  if(y==125)L("Ничего не найдено. Проверь фильтр или добавь мод из каталога.",0,145,820,55,12,muted,body);
  status.Text="Найдено: "+((y-125)/122)+"    •    Изменения применятся при следующем запуске";
 }
 void Catalog(int page,string q,bool mods=false){
  fabric=mods;
  ClearPage(mods?1:3);if(!mods)term=q;offset=page;
  L(mods?"Автоадаптация с Modrinth":"Рецепты с Modrinth",0,0,760,50,21,Color.White,body);
  L(mods?"Выбери любой мод. Luma проверит архив и покажет, какие функции можно перенести.":"Из пакетов ZIP переносятся совместимые таблицы добычи и рецепты верстака.",0,49,839,40,10,muted,body);
  query=Put(new TextBox{Text=q,Font=new Font("Segoe UI",13),BackColor=panel,ForeColor=Color.White},0,109,410,36,body);
  B("Поиск",421,104,104,()=>Catalog(0,query.Text,mods),true,body);
  B(mods?"Проверенные":"Моды   →",537,104,173,()=>{if(mods)Supported();else Catalog(0,query.Text,true);},false,body);
  B("‹",723,104,52,()=>Catalog(offset-20,q,mods),false,body).Enabled=page>0;
  var next=B("›",787,104,53,()=>Catalog(offset+20,q,mods),false,body);
  query.KeyDown+=(o,e)=>{if(!busy&&e.KeyCode==Keys.Enter){e.SuppressKeyPress=true;Catalog(0,query.Text,mods);}};
  Run(async()=>{
   offline=false;status.Text="Поиск на Modrinth…";
   var hits=await Search(q,page);if(IsDisposed||next.IsDisposed)return;
   next.Enabled=hits.Length==20;int y=166;
   foreach(var hit in hits){
    var id=ID(S(hit,"project_id"));PictureBox pic;
    var row=Row(y,mods?10:9,S(hit,"title")+"   /   "+S(hit,"author"),S(hit,"description"),665,out pic);y+=122;
    Artwork(pic,id,S(hit,"icon_url"));
    if(mods&&id=="AANobbMI")foreach(Control c in row.Controls)if(c is Label&&c.Top==42)c.Text="Адаптер JavaCraft для Sodium 0.8.15. Поддерживаются отдельные функции рендеринга.";
    var port=mods?Profile(id):null;
    if(port!=null)foreach(Control c in row.Controls)if(c is Label&&c.Top==42)c.Text=port.Note;
    bool installed=port!=null?HasPort(port):(mods&&id=="AANobbMI"&&File.Exists(target(3)))||File.Exists(file(id))||File.Exists(file(id)+".disabled");
    B(installed?"В библиотеке":port!=null?"Адаптировать":mods?(id=="AANobbMI"?"Подключить":"Адаптировать"):"Добавить",669,36,154,()=>{if(installed)Library();else Run(()=>Install(hit,mods));},!installed,row);
   }
   status.Text=(offline?"Сохранённый каталог":"Modrinth")+"    •    Страница "+(1+offset/20)+(hits.Length==0?"    •    Ничего не найдено":"");
  });
 }
}

