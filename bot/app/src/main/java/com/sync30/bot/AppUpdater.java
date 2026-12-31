package com.sync30.bot;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.widget.*;
import android.view.*;
import java.io.*;
import java.net.*;
import java.security.*;
import java.text.DateFormat;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import org.json.*;

final class AppUpdater {
 static final int INSTALL_PERMISSION=54;
 private final MainActivity host;
 private final SharedPreferences prefs;
 private final ExecutorService io=Executors.newSingleThreadExecutor();
 private final Handler handler=new Handler(Looper.getMainLooper());
 private final AtomicBoolean cancel=new AtomicBoolean();
 
 private boolean resumed,closed,checking,downloading,installing,waitingPermission,readyToInstall,offerOnResume,installOnResume;
 private final Runnable periodic=()->{if(resumed&&enabled())check(false);schedule();};
 private static final String UP_TO_DATE="Application à jour";
 private String state="Prêt à vérifier",installed;
 private long installedCode;
 private Release available;
 private TextView panelState,panelDate,panelAction,panelCheck;
 private ImageView panelIcon;
 private ProgressBar panelProgress,downloadProgress;
 private TextView downloadText;
 private AlertDialog downloadingDialog,offerDialog;
 private int percent=0;
 static final class Release {
  String tag,version,name,notes,url,digest; long size;
 }
 AppUpdater(MainActivity host,SharedPreferences prefs){
  this.host=host;this.prefs=prefs;
  installed=BuildConfig.VERSION_NAME;installedCode=BuildConfig.VERSION_CODE;
  try{PackageInfo p=host.getPackageManager().getPackageInfo(host.getPackageName(),0);installed=p.versionName;installedCode=p.versionCode;}catch(Exception ignored){}
 }
 String installedVersion(){return installed;}
 boolean enabled(){return prefs.getBoolean("auto",true);}
 void bind(LinearLayout l){
  host.add(l,host.txt("Mise à jour automatique",18,host.mint),21);
  Switch auto=new Switch(host);auto.setText("Détection automatique");auto.setChecked(enabled());
  auto.setOnCheckedChangeListener((b,v)->{
   prefs.edit().putBoolean("auto",v).apply();schedule();UpdateJob.configure(host,v);if(v)check(false);
  });
  host.add(l,auto,10);
  host.add(l,host.txt("Version installée · "+installed,15,host.white),10);
  panelState=host.txt(state,15,host.white);host.add(l,panelState,5);
  panelDate=host.txt("",13,host.grey);host.add(l,panelDate,4);
  panelProgress=new ProgressBar(host,null,android.R.attr.progressBarStyleHorizontal);
  host.add(l,panelProgress,6);
  panelAction=host.btn("Télécharger et installer",true,()->{if(readyToInstall)install();else if(available!=null)download();});
  host.add(l,panelAction,8);
  panelCheck=host.btn("Vérifier les mises à jour",false,()->check(true));host.add(l,panelCheck,6);
  refreshPanel();
 }
 static File apk(Context c){return new File(new File(c.getFilesDir(),"updates"),"ready.apk");}
 void unbind(){panelState=null;panelDate=null;panelAction=null;panelCheck=null;panelProgress=null;panelIcon=null;}
 private void refreshPanel(){
  if(panelState==null)return;
  boolean action=(readyToInstall||available!=null)&&!checking&&!downloading&&!installing;
  boolean current=UP_TO_DATE.equals(state);
  panelState.setAccessibilityLiveRegion(downloading?View.ACCESSIBILITY_LIVE_REGION_NONE:View.ACCESSIBILITY_LIVE_REGION_POLITE);
  panelState.setText(state);
  long time=prefs.getLong("update_last_check",0);
  panelDate.setVisibility(time>0?View.VISIBLE:View.GONE);
  if(time>0)panelDate.setText("Dernier contrôle le "+DateFormat.getDateTimeInstance(DateFormat.SHORT,DateFormat.SHORT,Locale.FRANCE).format(new Date(time)));
  panelProgress.setVisibility(downloading?View.VISIBLE:View.GONE);panelProgress.setProgress(percent);
  boolean canCheck=!checking&&!downloading&&!installing;
  panelCheck.setEnabled(canCheck);panelCheck.setAlpha(canCheck?1f:.5f);
  panelCheck.setVisibility(downloading||installing?View.GONE:View.VISIBLE);
  panelAction.setVisibility(action?View.VISIBLE:View.GONE);
  panelAction.setEnabled(action);panelAction.setText(readyToInstall?"Installer la mise à jour":"Télécharger et installer");
 }
 void resumed(){
  resumed=true;
  if(closed)return;
  if(waitingPermission){
   waitingPermission=false;
   if(Build.VERSION.SDK_INT<26||host.getPackageManager().canRequestPackageInstalls())install();
   else{state="Autorisation d’installation non accordée. Tu peux réessayer.";refreshPanel();}
   schedule();return;
  }
  if(installOnResume){installOnResume=false;install();}
  else if(offerOnResume){offerOnResume=false;if(available!=null)offer();}
  if(prefs.contains("job_version")){prefs.edit().remove("job_version").apply();check(false);}
  long prev=prefs.getLong("update_last_attempt",0);
  if(enabled()&&Math.abs(System.currentTimeMillis()-prev)>=15*60*1000L&&!readyToInstall)check(false);
  schedule();
 }
 void paused(){resumed=false;handler.removeCallbacks(periodic);}
 void destroy(){closed=true;cancel.set(true);handler.removeCallbacksAndMessages(null);dismissProgress();if(offerDialog!=null&&offerDialog.isShowing())offerDialog.dismiss();io.shutdownNow();}
 private void schedule(){handler.removeCallbacks(periodic);if(resumed&&enabled()&&!closed)handler.postDelayed(periodic,60*60*1000L);}
 private boolean live(){return !closed&&!host.isFinishing()&&!host.isDestroyed();}
 private void changed(String s){state=s;refreshPanel();}
 private void ui(Runnable r){host.runOnUiThread(()->{if(live())r.run();});}
 private void toast(String msg){if(resumed)host.note(msg);}
 void check(boolean manual){
  if(closed||checking||downloading||installing)return;
  if(!manual&&readyToInstall)return;
  checking=true;changed("Vérification en cours…");
  prefs.edit().putLong("update_last_attempt",System.currentTimeMillis()).apply();
  io.submit(()->{
   try{
    Release r=latest(installed);File f=apk(host);
    boolean cached=false;
    if(f.isFile()){
     try{
      PackageInfo p=verify(f);
      if(r!=null&&p.versionName!=null&&p.versionName.equals(r.version)&&f.length()==r.size){
       cached=r.digest.isEmpty()||r.digest.equals(hash(f));
      }
     }catch(Exception ignored){}
     if(!cached)f.delete();
    }
    boolean cachedReady=cached;
    ui(()->{
     checking=false;readyToInstall=cachedReady;available=r;
     prefs.edit().putLong("update_last_check",System.currentTimeMillis()).apply();
     if(r==null){changed(UP_TO_DATE);if(manual)toast(UP_TO_DATE);return;}
     if(readyToInstall){changed("Version "+r.version+" prête à être installée");if(manual)offer();return;}
     changed("Nouvelle version "+r.version+" disponible");
     if(manual||host.mission==null&&!r.tag.equals(prefs.getString("update_last_offer",""))){
      if(resumed)offer();else offerOnResume=true;
     }
    });
   }catch(Exception e){ui(()->{checking=false;changed("Vérification impossible. Réessaie.");if(manual)toast("Impossible de vérifier les mises à jour.");});}
  });
 }
 static Release latest(String installed)throws Exception{
  // The host repository also distributes Extracteur Mail. Its latest release must remain intact.
  JSONObject latest=new JSONObject(get(UpdatePolicy.API,installed));
  if(latest.optString("tag_name").startsWith("bot-v"))return parse(latest,installed);
  JSONArray list=new JSONArray(get(UpdatePolicy.API.replace("/latest","?per_page=30"),installed));
  JSONObject best=null;String v="0.0.0";
  for(int i=0;i<list.length();i++){
    JSONObject j=list.getJSONObject(i);
    String t=j.optString("tag_name");
    if(t.startsWith("bot-v")&&!j.optBoolean("draft")&&!j.optBoolean("prerelease")&&UpdatePolicy.newer(t,v)){
      best=j;v=UpdatePolicy.version(t);
    }
  }
  if(best==null)throw new IOException("Canal du bot introuvable");
  return parse(best,installed);
 }
 static String get(String api,String installed)throws Exception{
  HttpURLConnection h=(HttpURLConnection)new URL(api).openConnection();
  h.setInstanceFollowRedirects(false);h.setConnectTimeout(12000);h.setReadTimeout(15000);
  h.setRequestProperty("Accept","application/vnd.github+json");h.setRequestProperty("User-Agent","CHK-Bot/"+installed);
  try{
   int code=h.getResponseCode();
   if(code!=200)throw new IOException("GitHub HTTP "+code);
   ByteArrayOutputStream out=new ByteArrayOutputStream();
   try(InputStream in=h.getInputStream()){byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1){if(out.size()+n>4*1024*1024)throw new IOException("Métadonnées trop grandes");out.write(buf,0,n);}}
   return out.toString("UTF-8");
  }finally{h.disconnect();}
 }
 static Release parse(JSONObject j,String installed)throws Exception{
   String tag=j.optString("tag_name",""),v=UpdatePolicy.version(tag);
   if(v.isEmpty()||j.optBoolean("draft")||j.optBoolean("prerelease"))throw new IOException("Version invalide");
   if(!UpdatePolicy.newer(v,installed))return null;
   JSONArray assets=j.optJSONArray("assets");if(assets==null)throw new IOException("APK absente");
   for(int i=0;i<assets.length();i++){
    JSONObject a=assets.getJSONObject(i);
    String name=a.optString("name",""),url=a.optString("browser_download_url","");
    long size=a.optLong("size",-1);
    if(!UpdatePolicy.assetAllowed(tag,name,url)||size<=0||size>UpdatePolicy.MAX_APK)continue;
    String digest=UpdatePolicy.requiredDigest(a.isNull("digest")?"":a.optString("digest",""));if(digest==null)throw new IOException("Empreinte invalide");
    Release r=new Release();r.tag=tag;r.version=v;r.name=j.optString("name","CHK Bot "+v);r.notes=j.optString("body","");r.url=url;r.digest=digest;r.size=size;return r;
   }
   throw new IOException("Fichier APK de distribution introuvable");
 }
 void offer(){
  if(!live()||!resumed||available==null||downloading)return;
  if(offerDialog!=null&&offerDialog.isShowing())return;
  Release r=available;prefs.edit().putString("update_last_offer",r.tag).apply();
  String notes=r.notes==null?"":r.notes.trim();if(notes.length()>850)notes=notes.substring(0,850)+"…";
  String description="Version installée : "+installed+"\nVersion disponible : "+r.version+"\nTaille : "+format(r.size)+"\n";
  if(!notes.isEmpty())description+="\n"+notes;
  description+="\n\nTéléchargement dans CHK Bot. Android demandera de confirmer l’installation.";
  offerDialog=new AlertDialog.Builder(host).setTitle(readyToInstall?"Mise à jour téléchargée":"Mise à jour disponible")
    .setMessage(description).setNegativeButton("Plus tard",null)
    .setPositiveButton(readyToInstall?"Installer":"Télécharger et installer",(d,i)->{if(readyToInstall)install();else download();}).show();
 }
 private String format(long bytes){return bytes>=1024L*1024L?String.format(Locale.FRANCE,"%.1f Mo",bytes/1048576d):Math.max(1,bytes/1024)+" Ko";}
 void download(){
  if(!live()||available==null||checking||downloading||installing)return;
  Release r=available;cancel.set(false);downloading=true;readyToInstall=false;percent=0;changed("Téléchargement : 0 %");
  LinearLayout box=host.line(false);box.setPadding(host.dp(18),host.dp(8),host.dp(18),host.dp(8));
  downloadText=host.txt("Téléchargement : 0 %",16,host.white);host.add(box,downloadText,0);
  downloadProgress=new ProgressBar(host,null,android.R.attr.progressBarStyleHorizontal);downloadProgress.setMax(100);downloadProgress.setProgressTintList(android.content.res.ColorStateList.valueOf(host.mint));host.add(box,downloadProgress,10);
  downloadingDialog=new AlertDialog.Builder(host).setTitle("CHK Bot "+r.version).setView(box).setNegativeButton("Annuler",null).setCancelable(false).create();
  downloadingDialog.setOnShowListener(d->downloadingDialog.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener(v->{cancel.set(true);downloadText.setText("Annulation…");v.setEnabled(false);}));
  downloadingDialog.show();
  io.submit(()->{
   File target=apk(host),tmp=new File(target.getParentFile(),"download.part.apk");
   try{
    if(!target.getParentFile().isDirectory()&&!target.getParentFile().mkdirs())throw new IOException("Stockage inaccessible");
    tmp.delete();MessageDigest digest=MessageDigest.getInstance("SHA-256");
    HttpURLConnection conn=connectAsset(r.url);
    long read=0;int lastPct=-1;
    try{
     if(conn.getContentLength()>0&&conn.getContentLength()!=r.size)throw new IOException("Taille inattendue");
     try(InputStream in=new BufferedInputStream(conn.getInputStream());FileOutputStream out=new FileOutputStream(tmp)){
      byte[] buf=new byte[32768];int n;
      while((n=in.read(buf))!=-1){
       if(cancel.get()||Thread.currentThread().isInterrupted())throw new InterruptedIOException("Annulé");
       read+=n;if(read>r.size||read>UpdatePolicy.MAX_APK)throw new IOException("Taille invalide");
       out.write(buf,0,n);digest.update(buf,0,n);
       int pct=(int)Math.min(100,read*100/r.size);
       if(pct!=lastPct){lastPct=pct;final int p=pct;final long got=read;ui(()->progress(p,got,r.size));}
      }
      out.getFD().sync();
     }
    }finally{conn.disconnect();}
    if(cancel.get())throw new InterruptedIOException("Annulé");
    if(read!=r.size||read==0)throw new IOException("Téléchargement incomplet");
    if(!r.digest.isEmpty()&&!r.digest.equals(hex(digest.digest())))throw new SecurityException("Empreinte SHA-256 différente");
    ui(()->{changed("Téléchargement terminé · vérification de la signature");if(downloadText!=null)downloadText.setText(state);});
    PackageInfo archive=verify(tmp);
    if(!r.version.equals(archive.versionName))throw new SecurityException("Version de l’APK inattendue");
    if(cancel.get())throw new InterruptedIOException("Annulé");
    if(target.exists()&&!target.delete())throw new IOException("Impossible de remplacer le fichier");
    if(!tmp.renameTo(target))throw new IOException("Impossible de préparer l’APK");
    ui(()->{
     downloading=false;readyToInstall=true;dismissProgress();changed("Version "+r.version+" prête à être installée");
     if(resumed)install();else installOnResume=true;
    });
   }catch(Exception e){
    tmp.delete();
    ui(()->{
     downloading=false;readyToInstall=false;dismissProgress();
     String msg=cancel.get()?"Téléchargement annulé":e instanceof SecurityException?"Mise à jour refusée : "+e.getMessage():"Téléchargement impossible : "+e.getMessage();
     changed(msg);toast(msg);
    });
   }
  });
 }
 private HttpURLConnection connectAsset(String url)throws Exception{
  for(int n=0;n<6;n++){
   if(!UpdatePolicy.redirectAllowed(url))throw new SecurityException("Source non autorisée");
   HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
   c.setInstanceFollowRedirects(false);c.setConnectTimeout(12000);c.setReadTimeout(15000);
   c.setRequestProperty("User-Agent","CHK-Bot/"+installed);
   int status=c.getResponseCode();
   if(status==200)return c;
   if(status>=300&&status<400){String location=c.getHeaderField("Location");c.disconnect();if(location==null)throw new IOException("Redirection invalide");url=new URL(new URL(url),location).toString();continue;}
   c.disconnect();throw new IOException("GitHub HTTP "+status);
  }
  throw new IOException("Trop de redirections");
 }
 private void progress(int p,long size,long total){
  if(!downloading)return;percent=p;changed("Téléchargement : "+p+" %");
  if(downloadProgress!=null)downloadProgress.setProgress(p);
  if(downloadText!=null)downloadText.setText(p+" % · "+format(size)+" / "+format(total));
 }
 private void dismissProgress(){
  if(downloadingDialog!=null&&downloadingDialog.isShowing())downloadingDialog.dismiss();
  downloadingDialog=null;downloadText=null;downloadProgress=null;
 }
 PackageInfo verify(File file)throws Exception{
  if(!file.isFile()||file.length()==0||file.length()>UpdatePolicy.MAX_APK)throw new SecurityException("APK invalide");
  PackageManager pm=host.getPackageManager();
  PackageInfo archive=pm.getPackageArchiveInfo(file.getAbsolutePath(),Build.VERSION.SDK_INT>=28?PackageManager.GET_SIGNING_CERTIFICATES:PackageManager.GET_SIGNATURES);
  PackageInfo own=pm.getPackageInfo(host.getPackageName(),Build.VERSION.SDK_INT>=28?PackageManager.GET_SIGNING_CERTIFICATES:PackageManager.GET_SIGNATURES);
  if(archive==null||!host.getPackageName().equals(archive.packageName))throw new SecurityException("Identifiant de package invalide");
  if(archive.versionCode<=own.versionCode)throw new SecurityException("Version non supérieure");
  if(Build.VERSION.SDK_INT>=28&&(archive.signingInfo==null||own.signingInfo==null))throw new SecurityException("Certificat absent");
  Set<android.content.pm.Signature> expected=new HashSet<>(Arrays.asList(Build.VERSION.SDK_INT>=28?own.signingInfo.getApkContentsSigners():own.signatures));
  Set<android.content.pm.Signature> actual=new HashSet<>(Arrays.asList(Build.VERSION.SDK_INT>=28?archive.signingInfo.getApkContentsSigners():archive.signatures));
  if(expected.isEmpty()||!expected.equals(actual))throw new SecurityException("Signature différente");
  return archive;
 }
 private static String hash(File f)throws Exception{MessageDigest d=MessageDigest.getInstance("SHA-256");try(InputStream in=new FileInputStream(f)){byte[] b=new byte[32768];int n;while((n=in.read(b))!=-1)d.update(b,0,n);}return hex(d.digest());}
 private static String hex(byte[] b){StringBuilder s=new StringBuilder();for(byte v:b)s.append(String.format(Locale.ROOT,"%02x",v&255));return s.toString();}
 void permissionResult(){
  if(waitingPermission&&resumed){
   waitingPermission=false;if(Build.VERSION.SDK_INT<26||host.getPackageManager().canRequestPackageInstalls())install();
   else changed("Autorisation non accordée. Appuie sur Installer pour réessayer.");
  }
 }
 void install(){
  if(!live()||!readyToInstall||installing)return;
  if(!resumed){installOnResume=true;return;}
  if(Build.VERSION.SDK_INT>=26&&!host.getPackageManager().canRequestPackageInstalls()){
   new AlertDialog.Builder(host).setTitle("Autoriser l’installation").setMessage("Android doit autoriser CHK Bot à installer ses mises à jour. Active « Autoriser cette source », puis reviens ici.").setNegativeButton("Plus tard",null)
    .setPositiveButton("Autoriser",(d,i)->{
     try{waitingPermission=true;host.startActivityForResult(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+host.getPackageName())),INSTALL_PERMISSION);}
     catch(Exception e){waitingPermission=false;changed("Impossible d’ouvrir l’autorisation Android.");}
    }).show();
   return;
  }
  // Contrôle une seconde fois le fichier enregistré, hors du thread d'interface.
  installing=true;readyToInstall=false;changed("Vérification finale de l’APK…");
  io.submit(()->{
   try{
    verify(apk(host));
    ui(()->{
     installing=false;readyToInstall=true;changed("Mise à jour prête à être installée");
     if(!resumed){installOnResume=true;return;}
     Uri uri=androidx.core.content.FileProvider.getUriForFile(host,host.getPackageName()+".update",apk(host));
     Intent i=new Intent(Intent.ACTION_VIEW).setDataAndType(uri,"application/vnd.android.package-archive")
      .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
     i.setClipData(ClipData.newRawUri("APK",uri));
     try{host.startActivity(i);}catch(ActivityNotFoundException e){changed("Installateur Android introuvable.");toast(state);}
     catch(SecurityException e){changed("Android refuse l’installation. Vérifie l’autorisation.");toast(state);}
    });
   }catch(Exception e){ui(()->{installing=false;readyToInstall=false;changed("APK refusée. Vérifie les mises à jour à nouveau.");toast(state);});}
  });
 }
}

