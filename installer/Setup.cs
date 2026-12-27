using System;
using System.IO;
using System.IO.Compression;
using System.Diagnostics;
using System.Drawing;
using System.Drawing.Imaging;
using System.Reflection;
using System.Net;
using System.Security.Cryptography;
using System.Windows.Forms;
using System.Threading.Tasks;
[assembly:AssemblyTitle("Luma Setup")]
[assembly:AssemblyVersion("2.4.0.0")]
[assembly:AssemblyProduct("Luma JavaCraft")]
class Setup : Form {
 readonly string dest=Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),"Programs","Luma JavaCraft 2.4");
 readonly Label state=new Label{Left=28,Top=165,Width=480,Height=58};
 readonly ProgressBar bar=new ProgressBar{Left=28,Top=230,Width=470,Height=8};
 readonly Button install=new Button{Text="Установить",Left=304,Top=262,Width=194,Height=43,BackColor=Color.FromArgb(110,237,204),ForeColor=Color.FromArgb(18,30,40),FlatStyle=FlatStyle.Flat};
 readonly CheckBox desktop=new CheckBox{Left=28,Top=266,Width=259,Height=35,Text="Ярлык на рабочем столе",Checked=true};
 bool running;
 public Setup(){
  Text="Luma 2.4   /   Установка";Font=new Font("Segoe UI",10);ClientSize=new Size(528,330);
  StartPosition=FormStartPosition.CenterScreen;FormBorderStyle=FormBorderStyle.FixedDialog;MaximizeBox=false;
  BackColor=Color.FromArgb(18,24,36);ForeColor=Color.White;Icon=Icon.ExtractAssociatedIcon(Application.ExecutablePath);
  Controls.Add(new Label{Text="Luma   /   JavaCraft",Font=new Font("Segoe UI",21,FontStyle.Bold),Left=24,Top=20,Width=470,Height=52});
  Controls.Add(new Label{Text="Windows x64   •   Для запуска нужна Java 25 и OpenGL 3.3.\nУстановщик скачает библиотеки (~8 МБ). Сторонние наборы текстур и звуков не входят в комплект.",Left=28,Top=78,Width=480,Height=80,ForeColor=Color.LightSteelBlue});
  Controls.AddRange(new Control[]{state,bar,desktop,install});state.Text=dest;
  FormClosing+=(s,e)=>{if(running)e.Cancel=true;};
  install.Click+=async(s,e)=>{
   string exe=Path.Combine(dest,"Luma.exe");
   if(File.Exists(exe)){Process.Start(new ProcessStartInfo(exe){WorkingDirectory=dest});Close();return;}
   running=true;install.Enabled=desktop.Enabled=false;
   try{
    await Task.Run(()=>Unpack(dest,Download,(v,label)=>Invoke((Action)(()=>{bar.Value=v;state.Text=label;}))));
    state.Text="Установка завершена. Для запуска нужна Java 25.";
    if(desktop.Checked)try{
      dynamic shell=Activator.CreateInstance(Type.GetTypeFromProgID("WScript.Shell"));
      string path=Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.DesktopDirectory),"Luma JavaCraft 2.4.lnk");
      if(!File.Exists(path)){dynamic link=shell.CreateShortcut(path);link.TargetPath=exe;link.WorkingDirectory=dest;link.Save();}
    }catch{state.Text="Готово. Ярлык создать не удалось. Папка игры\n"+dest;}
   }catch(Exception ex){state.Text=ex.GetBaseException().Message;}
   finally{running=false;install.Enabled=true;desktop.Enabled=true;RefreshButton();}
  };
  RefreshButton();
 }
 void RefreshButton(){if(File.Exists(Path.Combine(dest,"Luma.exe"))){install.Text="Открыть Luma";desktop.Visible=false;}}
 static void Download(string url,string path){
  using(var web=new WebClient()){web.Headers["User-Agent"]="Luma-Setup/2.4";web.DownloadFile(url,path);}
 }
 static void FontSheet(string folder,bool ru){
  Directory.CreateDirectory(folder);
  using(var image=new Bitmap(128,128))
  using(var g=Graphics.FromImage(image))
  using(var font=new Font("Arial",8,FontStyle.Regular,GraphicsUnit.Pixel)){
   g.TextRenderingHint=System.Drawing.Text.TextRenderingHint.SingleBitPerPixelGridFit;
   string letters="АБВГДЕЖЗИКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯабвгдежзиклмнопрстуфхцчшщъыьэюя";
   for(int i=0;i<256;i++){
    string c=null;
    if(!ru&&i>=33&&i<=126)c=((char)i).ToString();
    if(ru&&i>=70&&i<70+letters.Length)c=letters[i-70].ToString();
    if(ru&&i>=147&&i<=150)c="←↑→↓"[i-147].ToString();
    if(ru&&i>=138&&i<=139)c="–—"[i-138].ToString();
    if(c==null)continue;
    int x=i%16*8,y=i/16*8;g.SetClip(new Rectangle(x,y,8,8));
    g.DrawString(c,font,Brushes.White,x,y-1,StringFormat.GenericTypographic);
   }
   image.Save(Path.Combine(folder,ru?"nonlatin_european.png":"ascii.png"),ImageFormat.Png);
  }
 }
 public static void Unpack(string dest,Action<string,string> fetch,Action<int,string> progress){
  if(Directory.Exists(dest))throw new IOException("Эта папка уже существует. Выбери другую версию или перемести папку вручную.\n"+dest);
  string temp=dest+"."+Guid.NewGuid().ToString("N");
  Directory.CreateDirectory(temp);
  try{
   var self=typeof(Setup).Assembly;
   using(var zip=new ZipArchive(self.GetManifestResourceStream("payload"),ZipArchiveMode.Read)){
    foreach(var item in zip.Entries){
     string path=Path.GetFullPath(Path.Combine(temp,item.FullName));
     if(!path.StartsWith(temp+Path.DirectorySeparatorChar,StringComparison.OrdinalIgnoreCase))throw new InvalidDataException();
     Directory.CreateDirectory(Path.GetDirectoryName(path));
     if(item.Name.Length>0)item.ExtractToFile(path);
    }
   }
   FontSheet(Path.Combine(temp,"texstures","font"),false);FontSheet(Path.Combine(temp,"texstures","font"),true);
   using(var reader=new StreamReader(self.GetManifestResourceStream("libraries"))){
    string[] lines=reader.ReadToEnd().Split(new[]{'\n','\r'},StringSplitOptions.RemoveEmptyEntries);
    for(int i=0;i<lines.Length;i++){
     var parts=lines[i].Split(' ');string name=Path.GetFileName(parts[2]);
     string file=Path.Combine(temp,parts[1],name);Directory.CreateDirectory(Path.GetDirectoryName(file));
     progress(10+88*i/lines.Length,"Загрузка и проверка   •   "+(i+1)+" / "+lines.Length+"\n"+name);
     fetch(parts[2],file);
     using(var sha=SHA256.Create())using(var stream=File.OpenRead(file))
      if(BitConverter.ToString(sha.ComputeHash(stream)).Replace("-","")!=parts[0])throw new IOException("Ошибка проверки "+name);
    }
   }
   Directory.Move(temp,dest);progress(100,"Готово");
  }finally{if(Directory.Exists(temp))Directory.Delete(temp,true);}
 }
 [STAThread] public static void Main(){
  ServicePointManager.SecurityProtocol=SecurityProtocolType.Tls12;
  Application.EnableVisualStyles();Application.Run(new Setup());
 }
}