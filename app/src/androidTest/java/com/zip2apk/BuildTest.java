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
 @Test public void kotlinApp() throws Exception { run("kt.zip"); }
 void run(String zip) throws Exception {
  android.app.Instrumentation i=InstrumentationRegistry.getInstrumentation();
  File work=new File(i.getTargetContext().getCacheDir(),"t"), project=new File(work,"project");
  Builder.delete(work); project.mkdirs();
  try(InputStream in=i.getContext().getAssets().open(zip)){Builder.unzip(in,project);}
  File apk;
  Builder b=new Builder(i.getTargetContext(),System.out::println); apk=b.build(project,work);
  String dir=InstrumentationRegistry.getArguments().getString("additionalTestOutputDir");
  if(dir!=null) Files.copy(b.aab.toPath(),new File(dir,zip+".aab").toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING);
  ParcelFileDescriptor[] p=i.getUiAutomation().executeShellCommandRw("pm install -S "+apk.length());
  try(OutputStream o=new ParcelFileDescriptor.AutoCloseOutputStream(p[1])){Files.copy(apk.toPath(),o);}
  ByteArrayOutputStream r=new ByteArrayOutputStream();
  try(InputStream in=new ParcelFileDescriptor.AutoCloseInputStream(p[0])){Builder.copy(in,r);}
  Assert.assertTrue(r.toString(),r.toString().contains("Success"));
 }
}
