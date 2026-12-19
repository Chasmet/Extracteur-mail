package com.sync30.extracteurmail;
import android.app.*;
import android.content.*;
import android.database.*;
import android.database.sqlite.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.view.inputmethod.*;
import android.webkit.*;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;
import java.io.*;
import java.net.*;
import org.json.*;

public class Main extends Activity {
 final int bg=0xff07101c,card=0xff152334,cyan=0xff10e5ea,white=0xfff3f8ff,grey=0xffacc0d6;
 LinearLayout root,body,nav,tools; WebView web; EditText address; TextView status;
 SQLiteDatabase db; SharedPreferences prefs;
 ExecutorService worker=Executors.newSingleThreadExecutor();
 int tab,epoch,round,added,dupes,idle; boolean active,paused,ready,loading;
 String site="",last="",message=""; Set<String> seen=new HashSet<>();
 int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
 LinearLayout line(boolean horizontal){LinearLayout l=new LinearLayout(this);l.setOrientation(horizontal?0:1);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 void put(LinearLayout l,View v,int h,float weight){
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(l.getOrientation()==0?0:-1,h<0?h:dp(h),weight);
  p.setMargins(dp(4),dp(4),dp(4),dp(4)); l.addView(v,p);
 }
 void style(View v,int c){GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(dp(15));if(c==card)g.setStroke(dp(1),0xff2a4159);v.setBackground(g);}
 TextView label(String t,int size,int color){
  TextView v=new TextView(this);v.setText(t);v.setTextSize(size);v.setTextColor(color);v.setPadding(dp(9),dp(7),dp(9),dp(7));if(size>=18)v.setTypeface(Typeface.DEFAULT_BOLD);return v;
 }
 TextView btn(String t,boolean primary,Runnable action){
  TextView v=label(t,15,primary?bg:white);style(v,primary?cyan:card);v.setGravity(Gravity.CENTER);v.setTypeface(Typeface.DEFAULT_BOLD);v.setMinHeight(dp(48));v.setOnClickListener(x->action.run());return v;
 }
 void note(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
 int count(){return (int)DatabaseUtils.queryNumEntries(db,"contacts");}
 @Override public void onCreate(Bundle b){
  super.onCreate(b);
  db=openOrCreateDatabase("local.db",0,null);
  db.execSQL("CREATE TABLE IF NOT EXISTS contacts(mail TEXT PRIMARY KEY, source TEXT)");
  prefs=getSharedPreferences("settings",0);
  root=line(false);root.setBackgroundColor(bg);
  root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(dp(8)+i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),dp(8)+i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
  setContentView(root);
  LinearLayout head=line(true);ImageView icon=new ImageView(this);icon.setImageResource(getResources().getIdentifier("logo","drawable",getPackageName()));
  head.addView(icon,dp(46),dp(46));put(head,label("Extracteur Mail",20,white),-2,1);
  TextView settings=btn("⚙",false,this::settings);settings.setContentDescription("Réglages");settings.setTextSize(22);head.addView(settings,dp(50),dp(50));put(root,head,-2,0);
  body=line(false);put(root,body,0,1);nav=line(true);put(root,nav,-2,0);
  web=new WebView(this);web.setBackgroundColor(card);
  WebSettings w=web.getSettings();w.setJavaScriptEnabled(true);w.setDomStorageEnabled(true);w.setAllowFileAccess(false);w.setAllowContentAccess(false);w.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
  web.setWebViewClient(new WebViewClient(){
   public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return !"https".equals(r.getUrl().getScheme());}
   public void onPageStarted(WebView v,String url,Bitmap bitmap){ready=false;loading=true;if(active)finishScan("Navigation détectée");if(address!=null&&!url.contains("start.invalid"))address.setText(url);}
   public void onPageFinished(WebView v,String url){loading=false;ready=true;if(address!=null&&!url.contains("start.invalid"))address.setText(url);android.webkit.CookieManager.getInstance().flush();}
   public void onReceivedError(WebView v,WebResourceRequest r,WebResourceError e){if(r.isForMainFrame())note("Chargement impossible. Vérifie la connexion.");}
  });
  show(0);
  if(prefs.getBoolean("auto",false))check(false);
 }
 void show(int t){
  if(active&&t!=1){pauseScan();note("Collecte en pause");}
  if(web.getParent()!=null)((ViewGroup)web.getParent()).removeView(web);
  tab=t;body.removeAllViews();nav.removeAllViews();String[] labels={"Accueil","Navigateur","Contacts"};
  for(int n=0;n<3;n++){int i=n;TextView v=btn(labels[i],i==t,()->show(i));v.setTextSize(13);put(nav,v,-2,1);}
  if(t==1){browser();return;}
  if(t==2){contacts();return;}
  ScrollView scroll=new ScrollView(this);LinearLayout home=line(false);scroll.addView(home);put(body,scroll,0,1);
  put(home,label("Mes collectes",26,white),-2,0);
  LinearLayout stats=line(true);
  for(String s:new String[]{count()+"\nContacts",prefs.getInt("runs",0)+"\nCollectes"}){
   TextView v=label(s,19,cyan);style(v,card);v.setGravity(17);put(stats,v,108,1);
  }
  put(home,stats,-2,0);
  put(home,btn(paused?"Reprendre la collecte":"+  Nouvelle collecte",true,()->show(1)),-2,0);
  put(home,label("Accès rapides",18,white),-2,0);
  LinearLayout fast=line(true);for(String s:new String[]{"X","TikTok","YouTube"})put(fast,btn(s,false,()->{show(1);go("https://"+s.toLowerCase(Locale.ROOT)+".com");}),-2,1);
  put(home,fast,-2,0);
  put(home,btn("Essayer sur une page de démonstration",false,this::demo),-2,0);
  put(home,label("Les contacts restent sur cet appareil. Analyse uniquement les pages dont tu peux collecter les données.",14,grey),-2,0);
  put(home,label("Sync 30 Numérique   ·   1.0.0",13,grey),-2,0);
 }
 void demo(){
  show(1);StringBuilder html=new StringBuilder("<meta name='viewport' content='width=device-width'><body style='background:#101f31;color:white;font:18px sans-serif;padding:16px'><h2>Annuaire fictif</h2>");
  for(int i=1;i<=20;i++)html.append("<p style='padding:14px'>Studio "+i+"<br>studio"+i+"@example.org</p>");
  web.loadDataWithBaseURL("https://demo.invalid/",html+"</body>","text/html","UTF-8",null);
 }
 void go(String u){
  u=u.trim();if(u.isEmpty())return;
  if(!u.contains("://"))u="https://"+u;
  Uri uri=Uri.parse(u);if(!"https".equals(uri.getScheme())||uri.getHost()==null||uri.getUserInfo()!=null){note("Adresse HTTPS requise");return;}
  ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(address.getWindowToken(),0);
  web.loadUrl(u);
 }
 void browser(){
  LinearLayout row=line(true);address=new EditText(this);address.setTextColor(white);address.setHintTextColor(grey);address.setHint("Adresse du site");address.setSingleLine();address.setTextSize(15);address.setInputType(17);address.setSelectAllOnFocus(true);address.setImeOptions(EditorInfo.IME_ACTION_GO);
  address.setOnEditorActionListener((v,i,e)->{go(v.getText().toString());return true;});
  address.setText(web.getUrl());put(row,address,-2,1);row.addView(btn("Ouvrir",false,()->go(address.getText().toString())),dp(80),dp(48));put(body,row,-2,0);
  put(body,web,0,1);status=label("",13,grey);put(body,status,-2,0);tools=line(true);put(body,tools,-2,0);controls();
 }
 void controls(){
  if(tab!=1)return; tools.removeAllViews();
  if(!active){
   status.setText(message.isEmpty()?"Ouvre une liste ou une page de contact.":message);
   put(tools,btn("Analyser et défiler",true,this::start),-2,1);
  }else{
   status.setText((paused?"En pause":"En cours")+"  ·  "+round+" lectures  ·  +"+added+" contacts  ·  "+dupes+" doublons");
   put(tools,btn(paused?"Reprendre":"Pause",true,()->{if(paused){paused=false;controls();scan(++epoch);}else pauseScan();}),-2,1);
   put(tools,btn("Arrêter",false,()->finishScan("Arrêt manuel")),-2,1);
  }
 }
 void start(){
  if(!ready||loading||web.getUrl()==null){note("Attends le chargement de la page.");return;}
  String url=web.getUrl();
  new AlertDialog.Builder(this).setTitle("Analyser cette liste ?").setMessage("Le navigateur fera défiler la page et enregistrera les e-mails affichés et les liens de contact. Il n’ouvre pas les profils individuels. Vérifie que cette collecte est autorisée sur ce site.").setNegativeButton("Annuler",null).setPositiveButton("Lancer",(d,i)->{
   if(!url.equals(web.getUrl()))return;
   site=Uri.parse(url).getHost();if(site==null)return;
   seen.clear();round=added=dupes=idle=0;last="";active=true;paused=false;controls();scan(++epoch);
  }).show();
 }
 void pauseScan(){if(active){paused=true;epoch++;controls();}}
 void finishScan(String reason){
  active=paused=false;epoch++;prefs.edit().putInt("runs",prefs.getInt("runs",0)+1).apply();
  message=reason+"  ·  "+added+" nouveaux contacts  ·  "+dupes+" doublons";controls();
 }
 void scan(int token){
  if(epoch!=token||!active||paused)return;
  String js="(()=>{let b=document.body;if(!b)return null;let p=document.createElement('pre');p.textContent=b.innerText.slice(0,200000);let a=Array.from(b.querySelectorAll('a[href^=\"mailto:\"]')).filter(x=>x.getClientRects().length).slice(0,3000).map(x=>{let l=document.createElement('a');l.href=x.href;return l.outerHTML}).join('');let el=document.elementFromPoint(innerWidth/2,innerHeight/2);while(el&&el!==b&&!(el.scrollHeight>el.clientHeight+10&&/auto|scroll/.test(getComputedStyle(el).overflowY)))el=el.parentElement;let c=el&&el!==b?el:document.scrollingElement;let n=c.scrollTop;c.scrollBy(0,Math.max(150,c.clientHeight*.8));return [location.hostname,p.outerHTML+a,n,c.scrollHeight]})()";
  web.evaluateJavascript(js,result->{
   if(epoch!=token)return;
   try{
    JSONArray data=new JSONArray(result);if(!site.equalsIgnoreCase(data.getString(0))){finishScan("Page différente");return;}
    String html=data.getString(1),pos=data.getString(2)+"/"+data.getString(3);
    idle=pos.equals(last)?idle+1:0;last=pos;
    String source=site;
    worker.submit(()->{
     try{
      Set<String> found=Extract.parse(html);
      runOnUiThread(()->{
       if(epoch!=token)return;
       db.beginTransaction();
       try{
        for(String e:found)if(seen.add(e)){
         ContentValues v=new ContentValues();v.put("mail",e);v.put("source",source);
         if(db.insertWithOnConflict("contacts",null,v,SQLiteDatabase.CONFLICT_IGNORE)<0)dupes++;else added++;
        }db.setTransactionSuccessful();
       }finally{db.endTransaction();}
       round++;controls();
       if(idle>=3||round>=1000)finishScan(idle>=3?"Fin de liste":"Limite de 1 000 lectures");else web.postDelayed(()->scan(token),1200);
      });
     }catch(Exception e){runOnUiThread(()->{if(epoch==token)finishScan("Erreur de lecture");});}
    });
   }catch(Exception e){finishScan("Page illisible");}
  });
 }
 void contacts(){
  put(body,label("Contacts  ·  "+count(),21,white),-2,0);
  LinearLayout row=line(true);
  for(String ext:new String[]{"CSV","TXT"})put(row,btn("Exporter "+ext,true,()->{
   if(count()==0){note("Aucun contact à exporter");return;}
   Intent f=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(ext.equals("CSV")?"text/csv":"text/plain").putExtra(Intent.EXTRA_TITLE,"Contacts."+ext.toLowerCase(Locale.ROOT));startActivityForResult(f,ext.equals("CSV")?7:8);
  }),-2,1);put(body,row,-2,0);
  Cursor c=db.rawQuery("SELECT rowid AS _id, mail,source FROM contacts ORDER BY rowid DESC",null);
  ListView list=new ListView(this);SimpleCursorAdapter adapter=new SimpleCursorAdapter(this,android.R.layout.simple_list_item_2,c,new String[]{"mail","source"},new int[]{android.R.id.text1,android.R.id.text2},0);
  list.setAdapter(adapter);list.setOnItemClickListener((p,v,i,id)->{
   Cursor item=(Cursor)adapter.getItem(i);String mail=item.getString(1);
   new AlertDialog.Builder(this).setTitle(mail).setPositiveButton("Copier",(a,k)->((ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Contact",mail))).setNegativeButton("Supprimer",(a,k)->{db.delete("contacts","mail=?",new String[]{mail});show(2);}).show();
  });
  list.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){public void onViewAttachedToWindow(View v){}public void onViewDetachedFromWindow(View v){adapter.changeCursor(null);}});
  put(body,list,0,1);
  put(body,btn("Effacer les contacts",false,()->new AlertDialog.Builder(this).setTitle("Supprimer tous les contacts locaux ?").setPositiveButton("Effacer",(a,k)->{db.delete("contacts",null,null);show(2);}).setNegativeButton("Annuler",null).show()),-2,0);
 }
 @Override protected void onActivityResult(int r,int result,Intent data){
  super.onActivityResult(r,result,data);if(result!=RESULT_OK||data==null||data.getData()==null)return;
  worker.submit(()->{try(Writer w=new BufferedWriter(new OutputStreamWriter(getContentResolver().openOutputStream(data.getData(),"wt"),"UTF-8"));Cursor c=db.rawQuery("SELECT mail,source FROM contacts ORDER BY mail",null)){
   if(r==7)w.write("\ufeffEmail;Source\r\n");
   while(c.moveToNext())w.write((r==7?Extract.csv(c.getString(0))+";"+Extract.csv(c.getString(1)):c.getString(0))+"\r\n");
   w.flush();runOnUiThread(()->note("Export enregistré"));
  }catch(Exception e){runOnUiThread(()->note("Échec de l’export"));}});
 }
 void settings(){
  LinearLayout l=line(false);Switch sw=new Switch(this);sw.setText("Vérifier au démarrage");sw.setChecked(prefs.getBoolean("auto",false));sw.setOnCheckedChangeListener((b,v)->prefs.edit().putBoolean("auto",v).apply());put(l,sw,54,0);
  put(l,btn("Vérifier les mises à jour",true,()->check(true)),-2,0);
  put(l,btn("Effacer les sessions web",false,()->new AlertDialog.Builder(this).setTitle("Déconnecter les sites ?").setPositiveButton("Confirmer",(d,i)->{web.loadUrl("about:blank");android.webkit.CookieManager.getInstance().removeAllCookies(null);WebStorage.getInstance().deleteAllData();web.clearCache(true);}).setNegativeButton("Annuler",null).show()),-2,0);
  new AlertDialog.Builder(this).setTitle("Réglages · 1.0.0").setView(l).setNegativeButton("Fermer",null).show();
 }
 void check(boolean manual){
  worker.submit(()->{try{
   HttpURLConnection h=(HttpURLConnection)new URL("https://api.github.com/repos/Chasmet/Extracteur-mail/releases/latest").openConnection();h.setConnectTimeout(6000);h.setReadTimeout(7000);
   if(h.getResponseCode()==404){if(manual)runOnUiThread(()->note("Aucune version publique disponible"));return;}
   try(Scanner s=new Scanner(h.getInputStream(),"UTF-8").useDelimiter("\\A")){
    JSONObject obj=new JSONObject(s.next());String tag=obj.getString("tag_name").replaceFirst("^v","");String[] parts=tag.split("\\.");
    int[] now={1,0,0};boolean newer=false;for(int i=0;i<3;i++){int n=i<parts.length?Integer.parseInt(parts[i]):0;if(n!=now[i]){newer=n>now[i];break;}}
    if(newer)runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())new AlertDialog.Builder(this).setTitle("Version "+tag+" disponible").setPositiveButton("Voir sur GitHub",(a,k)->startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/Chasmet/Extracteur-mail/releases/latest")))).setNegativeButton("Fermer",null).show();});
    else if(manual)runOnUiThread(()->note("Application à jour"));
   }
  }catch(Exception e){if(manual)runOnUiThread(()->note("Vérification indisponible"));}});
 }
 @Override public void onBackPressed(){if(tab==1&&web.canGoBack())web.goBack();else if(tab!=0)show(0);else super.onBackPressed();}
 @Override protected void onPause(){pauseScan();super.onPause();}
 @Override protected void onDestroy(){epoch++;worker.shutdown();if(web.getParent()!=null)((ViewGroup)web.getParent()).removeView(web);web.destroy();super.onDestroy();}
}
