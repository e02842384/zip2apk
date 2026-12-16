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
 EditText name; Bitmap icon; TextView log; Button zip,folder,install,start,shareApk,shareAab; Uri aabUri; Uri result,source; int mode; ProgressBar bar; TextView percent;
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
  ImageView logo=new ImageView(this);logo.setImageResource(R.drawable.icon);logo.setBackground(round(Color.BLACK));logo.setPadding(dp(3),dp(3),dp(3),dp(3));p.addView(logo,new LinearLayout.LayoutParams(dp(72),dp(72)));
  text(p,"Zip2APK",34,Color.WHITE).setTypeface(Typeface.DEFAULT_BOLD);
  text(p,"حوّل مشروع أندرويد (Java + XML) أو موقع HTML إلى APK و AAB على موبايلك، من غير إنترنت",15,Color.LTGRAY);
  name=new EditText(this);name.setHint("اسم التطبيق (لمواقع HTML)");name.setTextColor(Color.WHITE);name.setHintTextColor(Color.GRAY);name.setSingleLine();
  name.setBackground(round(Color.BLACK));name.setPadding(dp(16),dp(16),dp(16),dp(16));
  LinearLayout.LayoutParams np=new LinearLayout.LayoutParams(-1,-2);np.bottomMargin=dp(12);p.addView(name,np);
  button(p,"اختيار أيقونة (لمواقع HTML)",false,v->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"),3));
  zip=button(p,"اختيار ملف ZIP أو HTML",false,v->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),1));
  folder=button(p,"اختيار مجلد المشروع",false,v->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE),2));
  start=button(p,"ابدأ التحويل",true,v->convert());start.setEnabled(false);start.setAlpha(0.4f);
  percent=text(p,"0%",44,Color.WHITE);percent.setGravity(Gravity.CENTER);percent.setTypeface(Typeface.DEFAULT_BOLD);
  bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
  GradientDrawable fill=new GradientDrawable();fill.setColor(Color.WHITE);fill.setCornerRadius(dp(8));
  GradientDrawable track=new GradientDrawable();track.setColor(0xFF262626);track.setCornerRadius(dp(8));
  android.graphics.drawable.LayerDrawable ld=new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{track,new android.graphics.drawable.ClipDrawable(fill,Gravity.LEFT,1)});
  ld.setId(0,android.R.id.background);ld.setId(1,android.R.id.progress);bar.setProgressDrawable(ld);
  LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,dp(14));bp.bottomMargin=dp(20);p.addView(bar,bp);
  install=button(p,"تثبيت التطبيق",true,v->startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(result,"application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)));
  shareApk=button(p,"مشاركة / حفظ APK",false,v->share(result));
  shareAab=button(p,"مشاركة / حفظ AAB",false,v->share(aabUri));
  results(View.GONE);
  log=text(p,"جاهز",13,Color.WHITE);log.setBackground(round(Color.BLACK));log.setPadding(dp(16),dp(16),dp(16),dp(16));log.setTextIsSelectable(true);
  ScrollView sv=new ScrollView(this);sv.setBackgroundColor(Color.BLACK);sv.addView(p);setContentView(sv);
 }
 void progress(int n){bar.setProgress(n,true);percent.setText(n+"%");}
 void say(String s){runOnUiThread(()->{log.append("\n"+s);
  int i="١٢٣٤✓".indexOf(s.charAt(0));if(i>=0)progress(new int[]{25,45,65,85,100}[i]);});}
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
 void results(int v){install.setVisibility(v);shareApk.setVisibility(v);shareAab.setVisibility(v);}
 void share(Uri u){startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("application/octet-stream").putExtra(Intent.EXTRA_STREAM,u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),"مشاركة"));}
 Uri save(File f,String name,String mime) throws IOException {
  ContentValues v=new ContentValues();v.put(MediaStore.Downloads.DISPLAY_NAME,name);v.put(MediaStore.Downloads.MIME_TYPE,mime);
  Uri u=getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,v);
  try(OutputStream o=getContentResolver().openOutputStream(u);InputStream in=new FileInputStream(f)){Builder.copy(in,o);}
  return u;
 }
 @Override protected void onActivityResult(int req,int res,Intent data){
  if(res!=RESULT_OK||data==null)return;
  if(req==3){
   try(InputStream in=getContentResolver().openInputStream(data.getData())){
    BitmapFactory.Options o=new BitmapFactory.Options();o.inSampleSize=4;
    byte[] b;try(ByteArrayOutputStream bo=new ByteArrayOutputStream()){Builder.copy(in,bo);b=bo.toByteArray();}
    o.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(b,0,b.length,o);
    o.inSampleSize=Math.max(1,Math.min(o.outWidth,o.outHeight)/192);o.inJustDecodeBounds=false;
    icon=BitmapFactory.decodeByteArray(b,0,b.length,o);
    log.setText(icon==null?"الصورة دي مش مدعومة":"تم اختيار الأيقونة");
   }catch(IOException e){log.setText("مقدرتش أقرا الصورة");}
   return;
  }
  source=data.getData();mode=req;progress(0);results(View.GONE);
  start.setEnabled(true);start.setAlpha(1f);
  log.setText("تم اختيار: "+Uri.decode(source.getLastPathSegment())+"\nدوس ابدأ التحويل");
 }
 void convert(){
  Uri u=source;int req=mode;String appName=name.getText().toString().trim();progress(5);start.setEnabled(false);start.setAlpha(0.4f);
  zip.setEnabled(false);folder.setEnabled(false);results(View.GONE);log.setText("بدأ البناء...");
  new Thread(()->{
   File work=new File(getCacheDir(),"work");
   try{
    Builder.delete(work);File project=new File(work,"project");project.mkdirs();
    if(req==1) try(BufferedInputStream in=new BufferedInputStream(getContentResolver().openInputStream(u))){
     in.mark(4);boolean isZip=in.read()=='P'&&in.read()=='K';in.reset();
     if(isZip) Builder.unzip(in,project);
     else try(OutputStream o=new FileOutputStream(new File(project,"index.html"))){Builder.copy(in,o);}
    }
    else copyTree(u,DocumentsContract.getTreeDocumentId(u),project);
    Builder builder=new Builder(this,this::say);
    File root=Builder.findMain(project)!=null?project:WebProject.make(project,appName,icon,new File(work,"web"));
    File apk=builder.build(root,work);
    Builder bd=builder;
    String stamp=(appName.isEmpty()?"zip2apk":appName.replaceAll("[^\\p{L}\\p{N} _-]","_"))+"-"+System.currentTimeMillis();
    result=save(apk,stamp+".apk","application/vnd.android.package-archive");
    aabUri=save(bd.aab,stamp+".aab","application/octet-stream");
    say("✓ تم! الملفين في التنزيلات:\n"+stamp+".apk\n"+stamp+".aab");runOnUiThread(()->results(View.VISIBLE));
   }catch(Throwable e){say("✗ فشل: "+e.getMessage());}
   runOnUiThread(()->{zip.setEnabled(true);folder.setEnabled(true);start.setEnabled(true);start.setAlpha(1f);});
  }).start();
 }
}
