package com.zip2apk;
import android.app.Activity;
import android.content.*;
import android.database.Cursor;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.provider.*;
import android.provider.DocumentsContract.Document;
import android.view.*;
import android.widget.*;
import java.io.*;

public class MainActivity extends Activity {
 static final int BG=0xFF0F1226,CARD=0xFF1A1F3D,LINE=0xFF30376A,VIOLET=0xFF7C5CFF,TEAL=0xFF22D3B6,MUTED=0xFFA6ADD6;
 EditText name; Bitmap icon; Uri source,apkUri,aabUri; int mode; boolean busy; File apk,aab; String stamp;
 TextView fileInfo,iconInfo,status,percent; ImageView preview; ProgressBar bar; Button start; LinearLayout results,projects; ScrollView scroll;

 int dp(int v){return (int)(v*getResources().getDisplayMetrics().density);}
 GradientDrawable shape(int fill,int stroke){GradientDrawable g=new GradientDrawable();g.setColor(fill);g.setCornerRadius(dp(18));if(stroke!=0)g.setStroke(dp(1),stroke);return g;}
 GradientDrawable gradient(){GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{VIOLET,0xFF2F80ED,TEAL});g.setCornerRadius(dp(22));return g;}
 LinearLayout.LayoutParams lp(int w,int h){LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(w,h);l.topMargin=dp(10);return l;}
 LinearLayout card(LinearLayout p,String title){
  LinearLayout c=new LinearLayout(this);c.setOrientation(LinearLayout.VERTICAL);c.setBackground(shape(CARD,LINE));c.setPadding(dp(16),dp(14),dp(16),dp(16));
  text(c,title,17,Color.WHITE).setTypeface(Typeface.DEFAULT_BOLD);p.addView(c,lp(-1,-2));return c;
 }
 TextView text(LinearLayout p,String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);p.addView(t,lp(-1,-2));return t;}
 Button button(LinearLayout p,String s,Drawable bg,View.OnClickListener l){
  Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextSize(15);b.setTextColor(Color.WHITE);b.setStateListAnimator(null);b.setBackground(bg);b.setOnClickListener(l);
  p.addView(b,lp(-1,dp(52)));return b;
 }
 void pick(String type,int req){
  if(busy)return;
  startActivityForResult(req==2?new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE):new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(type),req);
 }

 @Override protected void onCreate(Bundle s){
  super.onCreate(s);
  getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
  LinearLayout p=new LinearLayout(this);p.setOrientation(LinearLayout.VERTICAL);p.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);p.setPadding(dp(18),dp(14),dp(18),dp(28));
  LinearLayout head=new LinearLayout(this);head.setOrientation(LinearLayout.VERTICAL);head.setBackground(gradient());head.setPadding(dp(20),dp(12),dp(20),dp(20));p.addView(head,lp(-1,-2));
  text(head,"Zip2APK",32,Color.WHITE).setTypeface(Typeface.DEFAULT_BOLD);
  text(head,"حوّل مشروعك أو موقعك لتطبيق أندرويد",15,Color.WHITE);

  LinearLayout a=card(p,"١. المشروع");
  fileInfo=text(a,"لسه ما اخترتش مشروع",14,MUTED);
  button(a,"ملف ZIP أو HTML",shape(VIOLET,0),v->pick("*/*",1));
  button(a,"مجلد المشروع",shape(CARD,VIOLET),v->pick(null,2));

  LinearLayout b=card(p,"٢. الاسم والأيقونة (لمواقع HTML)");
  name=new EditText(this);name.setHint("اسم التطبيق");name.setSingleLine();name.setTextColor(Color.WHITE);name.setHintTextColor(MUTED);name.setBackground(shape(BG,LINE));name.setPadding(dp(16),dp(14),dp(16),dp(14));b.addView(name,lp(-1,-2));
  preview=new ImageView(this);preview.setVisibility(View.GONE);b.addView(preview,lp(dp(72),dp(72)));
  iconInfo=text(b,"لسه ما اخترتش صورة",14,MUTED);
  button(b,"اختيار صورة الأيقونة",shape(CARD,VIOLET),v->pick("image/*",3));

  start=button(p,"ابدأ التحويل",gradient(),v->convert());ready(false);
  percent=text(p,"0%",30,TEAL);percent.setGravity(Gravity.CENTER);
  bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);bar.setProgressTintList(android.content.res.ColorStateList.valueOf(TEAL));p.addView(bar,lp(-1,dp(12)));
  status=text(p,"اختار مشروع عشان تبدأ",13,MUTED);status.setTextIsSelectable(true);

  results=new LinearLayout(this);results.setOrientation(LinearLayout.VERTICAL);p.addView(results,lp(-1,-2));
  LinearLayout k=card(results,"ملف APK");
  button(k,"تثبيت",shape(VIOLET,0),v->open(false,0));
  button(k,"تنزيل APK",shape(0xFF0E8F7E,0),v->open(false,1));
  button(k,"مشاركة APK",shape(CARD,TEAL),v->open(false,2));
  LinearLayout m=card(results,"ملف AAB (للنشر على المتجر)");
  button(m,"تنزيل AAB",shape(0xFF0E8F7E,0),v->open(true,1));
  button(m,"مشاركة AAB",shape(CARD,TEAL),v->open(true,2));
  results.setVisibility(View.GONE);

  projects=card(p,"مشاريعي");showProjects();
  scroll=new ScrollView(this);scroll.setBackgroundColor(BG);scroll.addView(p);setContentView(scroll);
 }
 File store(){File d=new File(getFilesDir(),"projects");d.mkdirs();return d;}
 /** Copies a finished build into private storage so it survives restarts and cache cleanup. */
 File keep(File a,File b,String id) throws IOException {
  File d=new File(store(),id);d.mkdirs();
  java.nio.file.Files.copy(a.toPath(),new File(d,"app.apk").toPath());
  java.nio.file.Files.copy(b.toPath(),new File(d,"app.aab").toPath());
  return d;
 }
 void load(File d){
  apk=new File(d,"app.apk");aab=new File(d,"app.aab");stamp=d.getName();apkUri=aabUri=null;
  progress(100);status.setText("✓ جاهز: "+title(d));results.setVisibility(View.VISIBLE);
  results.post(()->scroll.smoothScrollTo(0,results.getTop()));
 }
 String title(File d){return d.getName().replaceFirst("-\\d+$","");}
 void showProjects(){
  while(projects.getChildCount()>1)projects.removeViewAt(1);
  File[] all=store().listFiles();
  if(all==null||all.length==0){text(projects,"لسه ما حفظتش أي مشروع",14,MUTED);return;}
  java.util.Arrays.sort(all,(x,y)->Long.compare(y.lastModified(),x.lastModified()));
  for(File d:all){
   text(projects,title(d)+"  •  "+new java.text.SimpleDateFormat("yyyy/MM/dd HH:mm",java.util.Locale.US).format(d.lastModified()),15,Color.WHITE);
   button(projects,"فتح",shape(VIOLET,0),v->{if(!busy)load(d);});
   button(projects,"حذف",shape(CARD,0xFFE5567A),v->{if(!busy)new android.app.AlertDialog.Builder(this).setMessage("تحذف "+title(d)+"؟")
     .setPositiveButton("حذف",(x,y)->{Builder.delete(d);if(d.getName().equals(stamp))results.setVisibility(View.GONE);showProjects();})
     .setNegativeButton("إلغاء",null).show();});
  }
 }
 void ready(boolean on){start.setEnabled(on);start.setAlpha(on?1f:0.4f);}
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}

 /** action: 0 install, 1 download, 2 share. Each file is copied to Downloads once. */
 void open(boolean bundle,int action){
  try{
   String type=bundle?"application/octet-stream":"application/vnd.android.package-archive";
   Uri u=bundle?aabUri:apkUri;
   if(u==null){u=save(bundle?aab:apk,stamp+(bundle?".aab":".apk"),type);if(bundle)aabUri=u;else apkUri=u;}
   if(action==1)toast("✓ اتحفظ في التنزيلات: "+stamp+(bundle?".aab":".apk"));
   else if(action==0)startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(u,type).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
   else startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType(type).putExtra(Intent.EXTRA_STREAM,u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),"مشاركة"));
  }catch(Exception e){toast("حصل خطأ: "+e.getMessage());}
 }
 Uri save(File f,String file,String mime) throws IOException {
  ContentValues v=new ContentValues();v.put(MediaStore.Downloads.DISPLAY_NAME,file);v.put(MediaStore.Downloads.MIME_TYPE,mime);
  Uri u=getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,v);
  try(OutputStream o=getContentResolver().openOutputStream(u);InputStream in=new FileInputStream(f)){Builder.copy(in,o);}
  return u;
 }
 String displayName(Uri u){
  try(Cursor c=getContentResolver().query(u,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){if(c!=null&&c.moveToFirst())return c.getString(0);}catch(Exception e){}
  return String.valueOf(u.getLastPathSegment());
 }
 @Override protected void onActivityResult(int req,int res,Intent data){
  if(res!=RESULT_OK||data==null)return;
  Uri u=data.getData();
  if(req==3){
   try{
    icon=ImageDecoder.decodeBitmap(ImageDecoder.createSource(getContentResolver(),u),(d,info,src)->{d.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);d.setTargetSize(192,192);});
    preview.setImageBitmap(icon);preview.setVisibility(View.VISIBLE);
    iconInfo.setText("✓ اخترت صورة: "+displayName(u));iconInfo.setTextColor(TEAL);toast("تم اختيار الصورة");
   }catch(IOException e){toast("الصورة دي مش مدعومة");}
   return;
  }
  source=u;mode=req;
  String label=req==1?"✓ اخترت ملف: "+displayName(u):"✓ اخترت مجلد: "+DocumentsContract.getTreeDocumentId(u);
  fileInfo.setText(label);fileInfo.setTextColor(TEAL);toast("تم اختيار المشروع");
  results.setVisibility(View.GONE);progress(0);status.setText("جاهز، دوس ابدأ التحويل");ready(true);
 }
 void progress(int n){bar.setProgress(n,true);percent.setText(n+"%");}
 void say(String s){runOnUiThread(()->{status.setText(s);int i="١٢٣٤".indexOf(s.charAt(0));if(i>=0)progress(new int[]{25,45,65,85}[i]);});}

 void convert(){
  Uri u=source;int req=mode;String appName=name.getText().toString().trim();Bitmap picture=icon;
  busy=true;ready(false);results.setVisibility(View.GONE);progress(5);status.setText("بدأ البناء...");
  new Thread(()->{
   File work=new File(getCacheDir(),"work");
   try{
    Builder.delete(work);File project=new File(work,"project");project.mkdirs();
    if(req==1) try(BufferedInputStream in=new BufferedInputStream(getContentResolver().openInputStream(u))){
     in.mark(4);boolean isZip=in.read()=='P'&&in.read()=='K';in.reset();
     if(isZip)Builder.unzip(in,project);
     else try(OutputStream o=new FileOutputStream(new File(project,"index.html"))){Builder.copy(in,o);}
    }
    else copyTree(u,DocumentsContract.getTreeDocumentId(u),project);
    File root=Builder.findMain(project)!=null?project:WebProject.make(project,appName,picture,new File(work,"web"));
    Builder builder=new Builder(this,this::say);
    File built=builder.build(root,work);
    String id=(appName.isEmpty()?"zip2apk":appName.replaceAll("[^\\p{L}\\p{N} _-]","_"))+"-"+System.currentTimeMillis();
    File saved=keep(built,builder.aab,id);
    Builder.delete(work);
    runOnUiThread(()->{showProjects();load(saved);});
   }catch(Throwable e){runOnUiThread(()->status.setText("✗ فشل: "+e.getMessage()));}
   runOnUiThread(()->{busy=false;ready(true);});
  }).start();
 }
 void copyTree(Uri tree,String id,File dir) throws Exception {
  dir.mkdirs();
  try(Cursor c=getContentResolver().query(DocumentsContract.buildChildDocumentsUriUsingTree(tree,id),
    new String[]{Document.COLUMN_DOCUMENT_ID,Document.COLUMN_DISPLAY_NAME,Document.COLUMN_MIME_TYPE},null,null,null)){
   while(c.moveToNext()){
    String n=c.getString(1);File f=new File(dir,n);
    if(n.contains("/")||n.equals("..")||(n.equals("build")&&(new File(dir,"build.gradle").exists()||new File(dir,"build.gradle.kts").exists()))||n.startsWith("."))continue;
    if(Document.MIME_TYPE_DIR.equals(c.getString(2)))copyTree(tree,c.getString(0),f);
    else try(InputStream in=getContentResolver().openInputStream(DocumentsContract.buildDocumentUriUsingTree(tree,c.getString(0)));OutputStream o=new FileOutputStream(f)){Builder.copy(in,o);}
   }
  }
 }
}
