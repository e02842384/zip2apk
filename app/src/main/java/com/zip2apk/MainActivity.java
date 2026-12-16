package com.zip2apk;
import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.provider.DocumentsContract.Document;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import android.view.*;
import android.widget.*;
import java.io.*;

public class MainActivity extends Activity {
 TextView log; Button zip,folder,install; Uri result;
 int dp(int v){return (int)(v*getResources().getDisplayMetrics().density);}
 GradientDrawable round(int fill){GradientDrawable g=new GradientDrawable();g.setColor(fill);g.setCornerRadius(dp(18));g.setStroke(dp(1),Color.WHITE);return g;}
 TextView text(LinearLayout p,String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setPadding(0,0,0,dp(12));p.addView(t);return t;}
 Button button(LinearLayout p,String s,boolean solid,View.OnClickListener l){
  Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextSize(16);b.setStateListAnimator(null);
  b.setTextColor(solid?Color.BLACK:Color.WHITE);b.setBackground(round(solid?Color.WHITE:Color.BLACK));b.setOnClickListener(l);
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(56));lp.bottomMargin=dp(12);p.addView(b,lp);return b;
 }
 @Override protected void onCreate(Bundle s){
  super.onCreate(s);
  LinearLayout p=new LinearLayout(this);p.setOrientation(1);p.setPadding(dp(24),dp(48),dp(24),dp(24));
  p.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
  text(p,"Zip2APK",34,Color.WHITE).setTypeface(Typeface.DEFAULT_BOLD);
  text(p,"حوّل مشروع أندرويد (Java + XML) إلى APK على موبايلك، من غير إنترنت",15,Color.LTGRAY);
  zip=button(p,"اختيار ملف ZIP",true,v->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),1));
  folder=button(p,"اختيار مجلد المشروع",false,v->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE),2));
  install=button(p,"تثبيت التطبيق",true,v->startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(result,"application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)));
  install.setVisibility(View.GONE);
  log=text(p,"جاهز",13,Color.WHITE);log.setBackground(round(Color.BLACK));log.setPadding(dp(16),dp(16),dp(16),dp(16));log.setTextIsSelectable(true);
  ScrollView sv=new ScrollView(this);sv.setBackgroundColor(Color.BLACK);sv.addView(p);setContentView(sv);
 }
 void say(String s){runOnUiThread(()->log.append("\n"+s));}
 void copyTree(Uri tree,String id,File dir) throws Exception {
  dir.mkdirs();
  try(android.database.Cursor c=getContentResolver().query(DocumentsContract.buildChildDocumentsUriUsingTree(tree,id),
    new String[]{Document.COLUMN_DOCUMENT_ID,Document.COLUMN_DISPLAY_NAME,Document.COLUMN_MIME_TYPE},null,null,null)){
   while(c.moveToNext()){
    String name=c.getString(1); File f=new File(dir,name);
    if(name.contains("/")||name.equals("..")||name.equals("build")||name.startsWith(".")) continue;
    if(Document.MIME_TYPE_DIR.equals(c.getString(2))) copyTree(tree,c.getString(0),f);
    else try(InputStream in=getContentResolver().openInputStream(DocumentsContract.buildDocumentUriUsingTree(tree,c.getString(0)));OutputStream o=new FileOutputStream(f)){Builder.copy(in,o);}
   }
  }
 }
 @Override protected void onActivityResult(int req,int res,Intent data){
  if(res!=RESULT_OK||data==null)return;
  Uri u=data.getData();
  zip.setEnabled(false);folder.setEnabled(false);install.setVisibility(View.GONE);log.setText("بدأ البناء...");
  new Thread(()->{
   File work=new File(getCacheDir(),"work");
   try{
    Builder.delete(work);File project=new File(work,"project");project.mkdirs();
    if(req==1) try(InputStream in=getContentResolver().openInputStream(u)){Builder.unzip(in,project);}
    else copyTree(u,DocumentsContract.getTreeDocumentId(u),project);
    File apk=new Builder(this,this::say).build(project,work);
    ContentValues v=new ContentValues();
    v.put(MediaStore.Downloads.DISPLAY_NAME,"zip2apk-"+System.currentTimeMillis()+".apk");
    v.put(MediaStore.Downloads.MIME_TYPE,"application/vnd.android.package-archive");
    result=getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,v);
    try(OutputStream o=getContentResolver().openOutputStream(result);InputStream in=new FileInputStream(apk)){Builder.copy(in,o);}
    say("✓ تم! الملف في التنزيلات");runOnUiThread(()->install.setVisibility(View.VISIBLE));
   }catch(Throwable e){say("✗ فشل: "+e.getMessage());}
   runOnUiThread(()->{zip.setEnabled(true);folder.setEnabled(true);});
  }).start();
 }
}
