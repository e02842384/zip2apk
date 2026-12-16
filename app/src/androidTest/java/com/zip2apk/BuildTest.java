package com.zip2apk;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import android.os.ParcelFileDescriptor;
import java.io.*;
import java.nio.file.Files;
import org.junit.*;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class BuildTest {
 @Test public void calculator() throws Exception { run("calc.zip"); }
 @Test public void website() throws Exception { run(null); }
 @Test public void screenshot() throws Exception {
  android.app.Instrumentation i=InstrumentationRegistry.getInstrumentation();
  String dir=InstrumentationRegistry.getArguments().getString("additionalTestOutputDir");
  try(androidx.test.core.app.ActivityScenario<MainActivity> s=androidx.test.core.app.ActivityScenario.launch(MainActivity.class)){
   File f=new File(i.getTargetContext().getCacheDir(),"f"); f.createNewFile();
   s.onActivity(a->{try{File d=a.keep(f,f,"Demo-1");a.showProjects();a.load(d);}catch(IOException e){throw new AssertionError(e);}});
   Thread.sleep(3000);
   s.recreate();
   s.onActivity(a->{Assert.assertTrue(new File(a.store(),"Demo-1/app.apk").exists());a.scroll.post(()->a.scroll.fullScroll(android.view.View.FOCUS_DOWN));});
   Thread.sleep(2000);
   try(OutputStream o=new FileOutputStream(new File(dir,"screen.png"))){i.getUiAutomation().takeScreenshot().compress(android.graphics.Bitmap.CompressFormat.PNG,100,o);}
  }
 }
 void run(String zip) throws Exception {
  android.app.Instrumentation i=InstrumentationRegistry.getInstrumentation();
  File work=new File(i.getTargetContext().getCacheDir(),"t"), project=new File(work,"project");
  Builder.delete(work); project.mkdirs();
  if(zip!=null) try(InputStream in=i.getContext().getAssets().open(zip)){Builder.unzip(in,project);}
  else {
   WebProject.write(new File(project,"site/index.html"),"<h1>ok</h1>");
   project=WebProject.make(project,"تجربة & \"Web\"",android.graphics.Bitmap.createBitmap(64,64,android.graphics.Bitmap.Config.ARGB_8888),new File(work,"web"));
  }
  File apk;
  Builder b=new Builder(i.getTargetContext(),System.out::println); apk=b.build(project,work);
  String dir=InstrumentationRegistry.getArguments().getString("additionalTestOutputDir");
  if(dir!=null) Files.copy(b.aab.toPath(),new File(dir,(zip==null?"web":zip)+".aab").toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING);
  ParcelFileDescriptor[] p=i.getUiAutomation().executeShellCommandRw("pm install -S "+apk.length());
  try(OutputStream o=new ParcelFileDescriptor.AutoCloseOutputStream(p[1])){Files.copy(apk.toPath(),o);}
  ByteArrayOutputStream r=new ByteArrayOutputStream();
  try(InputStream in=new ParcelFileDescriptor.AutoCloseInputStream(p[0])){Builder.copy(in,r);}
  Assert.assertTrue(r.toString(),r.toString().contains("Success"));
 }
}
