package com.zip2apk;
import android.graphics.Bitmap;
import java.io.*;
import java.nio.file.Files;
import java.util.*;

/** Wraps a website (index.html + files) in a WebView Android project. */
class WebProject {
 static void write(File f,String s) throws IOException { f.getParentFile().mkdirs(); Files.write(f.toPath(),s.getBytes("UTF-8")); }
 static void copyTree(File a,File b) throws IOException {
  if(a.isDirectory()){ b.mkdirs(); for(File k:a.listFiles()) copyTree(k,new File(b,k.getName())); }
  else Files.copy(a.toPath(),b.toPath());
 }
 static File findIndex(File root){
  ArrayDeque<File> q=new ArrayDeque<>(); q.add(root); File any=null; int count=0;
  while(!q.isEmpty()){
   for(File f:q.poll().listFiles()){
    String n=f.getName().toLowerCase(Locale.ROOT);
    if(f.isDirectory()){ if(!n.equals("__macosx")) q.add(f); }
    else if(n.equals("index.html")) return f;
    else if(n.endsWith(".html")||n.endsWith(".htm")){any=f;count++;}
   }
  }
  return count==1?any:null;
 }
 static File make(File src,String name,Bitmap icon,File out) throws Exception {
  File index=findIndex(src);
  if(index==null) throw new Exception("مش لاقي index.html");
  if(name.isEmpty()) name="My App";
  String pkg="com.web.a"+Integer.toHexString(name.hashCode());
  String label=name.replace("\\","\\\\").replace("&","&amp;").replace("<","&lt;").replace("\"","&quot;");
  if(label.startsWith("@")||label.startsWith("?")) label="\\"+label;
  copyTree(index.getParentFile(),new File(out,"assets/www"));
  String iconAttr="";
  if(icon!=null){
   File f=new File(out,"res/drawable/icon.png"); f.getParentFile().mkdirs();
   try(OutputStream o=new FileOutputStream(f)){Bitmap.createScaledBitmap(icon,192,192,true).compress(Bitmap.CompressFormat.PNG,100,o);}
   iconAttr=" android:icon=\"@drawable/icon\"";
  }
  write(new File(out,"AndroidManifest.xml"),"<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\" package=\""+pkg+"\">"
   +"<uses-permission android:name=\"android.permission.INTERNET\"/>"
   +"<application android:label=\""+label+"\""+iconAttr+" android:theme=\"@android:style/Theme.Material.NoActionBar\">"
   +"<activity android:name=\".MainActivity\" android:exported=\"true\" android:configChanges=\"orientation|screenSize|keyboardHidden\">"
   +"<intent-filter><action android:name=\"android.intent.action.MAIN\"/><category android:name=\"android.intent.category.LAUNCHER\"/></intent-filter>"
   +"</activity></application></manifest>");
  String page=android.net.Uri.encode(index.getName());
  write(new File(out,"java/MainActivity.java"),"package "+pkg+";\n"
   +"import android.webkit.*;\n"
   +"public class MainActivity extends android.app.Activity {\n"
   +" WebView w;\n"
   +" protected void onCreate(android.os.Bundle b){ super.onCreate(b); w=new WebView(this);\n"
   +"  w.getSettings().setJavaScriptEnabled(true); w.getSettings().setDomStorageEnabled(true); w.getSettings().setAllowFileAccess(true);\n"
   +"  w.setWebViewClient(new WebViewClient()); w.setWebChromeClient(new WebChromeClient()); setContentView(w);\n"
   +"  w.loadUrl(\"file:///android_asset/www/"+page+"\"); }\n"
   +" public void onBackPressed(){ if(w.canGoBack()) w.goBack(); else super.onBackPressed(); }\n"
   +"}\n");
  return out;
 }
}
