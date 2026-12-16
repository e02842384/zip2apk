package com.zip2apk;
import android.content.Context;
import android.security.keystore.*;
import com.android.apksig.ApkSigner;
import com.android.tools.r8.*;
import java.io.*;
import java.nio.file.*;
import java.security.*;
import java.security.cert.X509Certificate;
import java.util.*;
import java.util.function.Consumer;
import java.util.regex.*;
import java.util.zip.*;
import org.eclipse.jdt.core.compiler.batch.BatchCompiler;

class Builder {
 File aab;
 final Context c; final Consumer<String> log;
 Builder(Context c, Consumer<String> log){this.c=c;this.log=log;}

 static void copy(InputStream in, OutputStream out) throws IOException {
  byte[] b=new byte[65536]; for(int n;(n=in.read(b))>0;) out.write(b,0,n);
 }
 static void delete(File f){ File[] k=f.listFiles(); if(k!=null) for(File x:k) delete(x); f.delete(); }
 static void unzip(InputStream src, File dir) throws IOException {
  try(ZipInputStream z=new ZipInputStream(src)){
   for(ZipEntry e;(e=z.getNextEntry())!=null;){
    File f=new File(dir,e.getName());
    if(!f.getCanonicalPath().startsWith(dir.getCanonicalPath()+File.separator)) throw new IOException("ملف ZIP غير آمن");
    if(e.isDirectory()){f.mkdirs();continue;}
    f.getParentFile().mkdirs();
    try(OutputStream o=new FileOutputStream(f)){copy(z,o);}
   }
  }
 }
 static File findMain(File d){
  File m=new File(d,"AndroidManifest.xml");
  if(m.exists() && (new File(d,"java").exists()||new File(d,"kotlin").exists()||new File(d,"res").exists())) return d;
  File[] k=d.listFiles();
  if(k!=null) for(File x:k) if(x.isDirectory() && !x.getName().equals("build")){ File r=findMain(x); if(r!=null) return r; }
  return null;
 }
 static void collect(File d,List<String> out){
  File[] k=d.listFiles(); if(k==null) return;
  for(File x:k){ if(x.isDirectory()) collect(x,out); else if(x.getName().endsWith(".java")||x.getName().endsWith(".kt")) out.add(x.getPath()); }
 }
 static String read(File f) throws IOException { return new String(Files.readAllBytes(f.toPath()),"UTF-8"); }

 void aapt(String... args) throws Exception {
  List<String> cmd=new ArrayList<>(); cmd.add(c.getApplicationInfo().nativeLibraryDir+"/libaapt2.so"); cmd.addAll(Arrays.asList(args));
  Process p=new ProcessBuilder(cmd).redirectErrorStream(true).start();
  ByteArrayOutputStream o=new ByteArrayOutputStream(); copy(p.getInputStream(),o);
  if(p.waitFor()!=0) throw new Exception("AAPT2:\n"+o);
 }

 File build(File project, File work) throws Exception {
  File main=findMain(project);
  if(main==null) throw new Exception("مش لاقي AndroidManifest.xml جنبه مجلد java أو res");

  File jar=new File(work,"android.jar");
  try(InputStream in=c.getAssets().open("android.jar"); OutputStream o=new FileOutputStream(jar)){copy(in,o);}

  File stubs=new File(work,"stubs.jar");
  try(InputStream in=c.getAssets().open("stubs.jar"); OutputStream o=new FileOutputStream(stubs)){copy(in,o);}

  String manifest=read(new File(main,"AndroidManifest.xml"));
  if(!Pattern.compile("<manifest[^>]*\\spackage=").matcher(manifest).find()){
   String ns=null;
   File module=main.getParentFile().getParentFile();
   for(String n:new String[]{"build.gradle","build.gradle.kts"}){
    File g=new File(module,n); if(!g.exists()) continue;
    Matcher m=Pattern.compile("(?:namespace|applicationId)\\s*=?\\s*[\"']([\\w.]+)").matcher(read(g));
    if(m.find()){ns=m.group(1);break;}
   }
   if(ns==null) throw new Exception("مش لاقي package أو namespace");
   manifest=manifest.replaceFirst("<manifest","<manifest package=\""+ns+"\"");
  }
  File mf=new File(work,"AndroidManifest.xml");
  Files.write(mf.toPath(),manifest.getBytes("UTF-8"));

  log.accept("١/٤ تجهيز الموارد");
  File apk=new File(work,"base.apk"), gen=new File(work,"gen"), res=new File(main,"res"), assets=new File(main,"assets");
  gen.mkdirs();
  List<String> link=new ArrayList<>(Arrays.asList("link","-o",apk.getPath(),"-I",jar.getPath(),"--manifest",mf.getPath(),"--java",gen.getPath(),"--auto-add-overlay","--min-sdk-version","21","--target-sdk-version","34","--version-code","1","--version-name","1.0"));
  if(assets.exists()){link.add("-A");link.add(assets.getPath());}
  if(res.exists()){
   File compiled=new File(work,"res.zip");
   aapt("compile","--dir",res.getPath(),"-o",compiled.getPath());
   link.add(compiled.getPath());
  }
  aapt(link.toArray(new String[0]));

  log.accept("٢/٤ ترجمة Java");
  File classes=new File(work,"classes"); classes.mkdirs();
  List<String> src=new ArrayList<>();
  collect(new File(main,"java"),src); collect(new File(main,"kotlin"),src); collect(gen,src);
  List<String> java=new ArrayList<>(); boolean kotlin=false;
  for(String f:src){ if(f.endsWith(".java")) java.add(f); else kotlin=true; }
  String cp=jar.getPath()+File.pathSeparator+stubs.getPath();
  File stdlib=new File(work,"stdlib.jar");
  if(kotlin){
   log.accept("ترجمة Kotlin (ممكن تاخد دقيقة)");
   try(InputStream in=c.getAssets().open("stdlib.jar"); OutputStream o=new FileOutputStream(stdlib)){copy(in,o);}
   cp+=File.pathSeparator+stdlib.getPath();
   org.lsposed.hiddenapibypass.HiddenApiBypass.addHiddenApiExemptions("L"); System.setProperty("idea.use.native.fs","false"); System.setProperty("idea.io.use.nio2","false");
   List<String> k=new ArrayList<>(Arrays.asList("-no-jdk","-no-stdlib","-no-reflect","-jvm-target","1.8","-kotlin-home",work.getPath(),"-classpath",cp,"-d",classes.getPath()));
   k.addAll(src);
   ByteArrayOutputStream ko=new ByteArrayOutputStream();
   org.jetbrains.kotlin.cli.common.ExitCode code=new org.jetbrains.kotlin.cli.jvm.K2JVMCompiler().exec(new PrintStream(ko),k.toArray(new String[0]));
   if(code!=org.jetbrains.kotlin.cli.common.ExitCode.OK) throw new Exception("Kotlin:\n"+ko);
  }
  if(!java.isEmpty()){
   List<String> ecj=new ArrayList<>(Arrays.asList("-1.8","-nowarn","-proc:none","-bootclasspath",jar.getPath()+File.pathSeparator+stubs.getPath(),"-classpath",classes.getPath()+File.pathSeparator+cp,"-d",classes.getPath()));
   ecj.addAll(java);
   StringWriter err=new StringWriter(); PrintWriter pw=new PrintWriter(err);
   if(!BatchCompiler.compile(ecj.toArray(new String[0]),pw,pw,null)) throw new Exception("Java:\n"+err);
  }

  log.accept("٣/٤ تحويل إلى DEX");
  File dex=new File(work,"dex"); dex.mkdirs();
  D8Command.Builder d8=D8Command.builder().setMinApiLevel(21).addLibraryFiles(jar.toPath(),stubs.toPath()).setOutput(dex.toPath(),OutputMode.DexIndexed);
  try(java.util.stream.Stream<Path> s=Files.walk(classes.toPath())){
   s.filter(p->p.toString().endsWith(".class")).forEach(d8::addProgramFiles);
  }
  if(kotlin) d8.addProgramFiles(stdlib.toPath());
  D8.run(d8.build());

  log.accept("٤/٤ التجميع والتوقيع");
  File unsigned=new File(work,"unsigned.apk"), signed=new File(work,"app.apk");
  try(ZipFile in=new ZipFile(apk); ZipOutputStream out=new ZipOutputStream(new FileOutputStream(unsigned))){
   // resources.arsc goes first and uncompressed: its data starts at byte 44, which is 4-byte aligned
   ByteArrayOutputStream table=new ByteArrayOutputStream();
   try(InputStream i=in.getInputStream(in.getEntry("resources.arsc"))){copy(i,table);}
   byte[] t=table.toByteArray(); CRC32 crc=new CRC32(); crc.update(t);
   ZipEntry a=new ZipEntry("resources.arsc"); a.setMethod(ZipEntry.STORED); a.setSize(t.length); a.setCrc(crc.getValue());
   out.putNextEntry(a); out.write(t); out.closeEntry();
   for(ZipEntry e:Collections.list(in.entries())){
    if(e.getName().equals("resources.arsc")) continue;
    out.putNextEntry(new ZipEntry(e.getName())); try(InputStream i=in.getInputStream(e)){copy(i,out);} out.closeEntry();
   }
   for(File d:dex.listFiles()){ out.putNextEntry(new ZipEntry(d.getName())); Files.copy(d.toPath(),out); out.closeEntry(); }
  }
  sign(unsigned,signed,true);

  log.accept("إنشاء ملف AAB");
  File proto=new File(work,"proto.apk"), raw=new File(work,"unsigned.aab"); aab=new File(work,"app.aab");
  link.set(link.indexOf("-o")+1,proto.getPath()); link.add(1,"--proto-format");
  aapt(link.toArray(new String[0]));
  try(ZipFile in=new ZipFile(proto); ZipOutputStream out=new ZipOutputStream(new FileOutputStream(raw))){
   out.putNextEntry(new ZipEntry("BundleConfig.pb")); out.write(new byte[]{10,8,18,6,'1','.','1','5','.','6'});
   for(ZipEntry e:Collections.list(in.entries())){
    String n=e.getName();
    out.putNextEntry(new ZipEntry("base/"+(n.equals("AndroidManifest.xml")?"manifest/":"")+n));
    try(InputStream i=in.getInputStream(e)){copy(i,out);}
   }
   for(File d:dex.listFiles()){ out.putNextEntry(new ZipEntry("base/dex/"+d.getName())); Files.copy(d.toPath(),out); }
  }
  sign(raw,aab,false);
  return signed;
 }

 void sign(File in,File out,boolean v2) throws Exception {
  KeyStore ks=KeyStore.getInstance("AndroidKeyStore"); ks.load(null);
  if(!ks.containsAlias("sign")){
   KeyPairGenerator g=KeyPairGenerator.getInstance("RSA","AndroidKeyStore");
   g.initialize(new KeyGenParameterSpec.Builder("sign",KeyProperties.PURPOSE_SIGN)
    .setKeySize(2048).setDigests(KeyProperties.DIGEST_SHA256,KeyProperties.DIGEST_SHA512)
    .setSignaturePaddings(KeyProperties.SIGNATURE_PADDING_RSA_PKCS1).build());
   g.generateKeyPair();
  }
  ApkSigner.SignerConfig s=new ApkSigner.SignerConfig.Builder("CERT",(PrivateKey)ks.getKey("sign",null),
   Collections.singletonList((X509Certificate)ks.getCertificate("sign"))).build();
  new ApkSigner.Builder(Collections.singletonList(s)).setInputApk(in).setOutputApk(out).setMinSdkVersion(21).setV2SigningEnabled(v2).setV3SigningEnabled(false).build().sign();
 }
}
