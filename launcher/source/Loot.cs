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

 // Reject unsupported predicates and functions instead of silently turning them into guaranteed drops.
 static void Only(J j,params string[] keys){
  if(j==null || j.Keys.Any(k=>!keys.Contains(k)))throw new FormatException();
 }
 static int Whole(object x){
  if(!(x is int || x is decimal || x is double || x is long))throw new FormatException();
  int n=Convert.ToInt32(x);if(Convert.ToDecimal(x)!=n)throw new FormatException();return n;
 }
 static string LootLine(J table,Match path){
  Only(table,"type","pools","random_sequence");
  bool block=path.Groups[1].Value=="blocks";
  if(table.ContainsKey("type")&&S(table,"type")!=(block?"minecraft:block":"minecraft:entity"))throw new FormatException();
  var pool=A(table,"pools").Cast<J>().Single();
  Only(pool,"rolls","bonus_rolls","conditions","entries");
  if(Whole(pool["rolls"])!=1 || (pool.ContainsKey("bonus_rolls")&&Whole(pool["bonus_rolls"])!=0))throw new FormatException();
  foreach(J c in A(pool,"conditions")){
   Only(c,"condition");if(!block||S(c,"condition")!="minecraft:survives_explosion")throw new FormatException();
  }
  var entries=A(pool,"entries");
  if(entries.Length==0||entries.Length>64)throw new FormatException();
  var line=new StringBuilder(block?"@block ":"@mob ").Append(path.Groups[2].Value);
  foreach(J e in entries){
   Only(e,"type","name","weight","functions");
   if(S(e,"type")!="minecraft:item")throw new FormatException();
   string id=ingredient(S(e,"name"));int weight=e.ContainsKey("weight")?Whole(e["weight"]):1;
   int min=1,max=1;
   var functions=A(e,"functions");
   if(functions.Length!=0){
    var f=(J)functions.Single();Only(f,"function","count","add");
    if(S(f,"function")!="minecraft:set_count"||(f.ContainsKey("add")&&!object.Equals(f["add"],false)))throw new FormatException();
    var range=f["count"] as J;
    if(range==null)min=max=Whole(f["count"]);
    else{
     Only(range,"type","min","max");
     if(S(range,"type")!="minecraft:uniform")throw new FormatException();
     min=Whole(range["min"]);max=Whole(range["max"]);
    }
   }
   line.Append(" ").Append(id).Append(" ").Append(weight).Append(" ").Append(min).Append(" ").Append(max);
  }
  return line.ToString();
 }
}

