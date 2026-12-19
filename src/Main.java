package com.sync30.extracteurmail;

import android.app.*;
import android.content.*;
import android.database.*;
import android.database.sqlite.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.text.TextUtils;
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
 static final String VERSION="1.1.0";
 final int bg=0xff121820,card=0xff202a36,cyan=0xff36e1e4,white=0xffedf4fa,grey=0xffa4b4c5,muted=0xff293744,green=0xffa7e86c;
 LinearLayout root,body,nav,tools; FrameLayout viewport; WebView web; EditText address; TextView status,tabButton,desktopButton,browserNotice; ProgressBar progress;
 final ArrayList<BrowserTab> tabs=new ArrayList<>(); int selected=0;
 SQLiteDatabase db; SharedPreferences prefs;
 ExecutorService worker=Executors.newSingleThreadExecutor();
 int tab=1,epoch,round,added,dupes,idle; boolean active,paused,ready,loading;
 boolean restoring=false;
 String site="",last="",message=""; Set<String> seen=new HashSet<>();
 class BrowserTab {
  WebView view;
  String url="",title="Nouvel onglet",error="",ua="";
  boolean home=true,busy=false,loaded=false,desktop=false;
  int progress=0;
 }
 BrowserTab current(){return tabs.get(selected);}
 int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
 LinearLayout line(boolean horizontal){LinearLayout l=new LinearLayout(this);l.setOrientation(horizontal?0:1);l.setGravity(horizontal?Gravity.CENTER_VERTICAL:Gravity.TOP);return l;}
 void put(LinearLayout l,View v,int h,float weight){
  boolean hor=l.getOrientation()==0;
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(hor?0:-1,h<0?h:dp(h),weight);
  p.setMargins(dp(4),dp(4),dp(4),dp(4)); l.addView(v,p);
 }
 void style(View v,int c){GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(dp(18));v.setBackground(g);}
 void stroke(View v,int c,int border,int radius){GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(dp(radius));g.setStroke(dp(1),border);v.setBackground(g);}
 TextView label(String t,int size,int color){
  TextView v=new TextView(this);v.setText(t);v.setTextSize(size);v.setTextColor(color);v.setPadding(dp(9),dp(7),dp(9),dp(7));if(size>=18)v.setTypeface(Typeface.DEFAULT_BOLD);return v;
 }
 TextView btn(String t,boolean primary,Runnable action){
  TextView v=label(t,15,primary?bg:white);style(v,primary?cyan:card);v.setGravity(Gravity.CENTER);v.setTypeface(Typeface.DEFAULT_BOLD);v.setMinHeight(dp(44));v.setOnClickListener(x->action.run());return v;
 }
 TextView tiny(String t,String desc,Runnable action){
  TextView v=label(t,21,white);v.setGravity(Gravity.CENTER);v.setPadding(0,0,0,0);v.setContentDescription(desc);v.setOnClickListener(x->action.run());return v;
 }
 void fixed(LinearLayout row,View v,int w,int h){row.addView(v,new LinearLayout.LayoutParams(dp(w),dp(h)));}
 void note(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
 int count(){return (int)DatabaseUtils.queryNumEntries(db,"contacts");}
 void detach(View v){if(v!=null&&v.getParent() instanceof ViewGroup)((ViewGroup)v.getParent()).removeView(v);}
 boolean selected(BrowserTab b){return !tabs.isEmpty()&&current()==b;}

 @Override public void onCreate(Bundle b){
  super.onCreate(b);
  db=openOrCreateDatabase("local.db",0,null);
  db.execSQL("CREATE TABLE IF NOT EXISTS contacts(mail TEXT PRIMARY KEY, source TEXT)");
  db.execSQL("CREATE TABLE IF NOT EXISTS history(url TEXT PRIMARY KEY,title TEXT,visited INTEGER)");
  db.execSQL("CREATE TABLE IF NOT EXISTS favorites(url TEXT PRIMARY KEY,title TEXT,visited INTEGER)");
  prefs=getSharedPreferences("settings",0);
  getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(bg);
  root=line(false);root.setBackgroundColor(bg);
  root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(dp(7)+i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),dp(7)+i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
  setContentView(root);root.requestApplyInsets();
  body=line(false);put(root,body,0,1);nav=line(true);put(root,nav,-2,0);
  restoreTabs();
  setSelected(Math.min(selected,tabs.size()-1));
  show(1);
  // Affiche l'accueil immédiatement. Aucun chargement vide au premier lancement.
  if(prefs.getBoolean("auto",false))check(false);
 }
 BrowserTab newTab(){
  BrowserTab b=new BrowserTab();
  WebView v=new WebView(this);b.view=v;v.setBackgroundColor(0xffffffff);
  WebSettings w=v.getSettings();w.setJavaScriptEnabled(true);w.setDomStorageEnabled(true);w.setDatabaseEnabled(true);
  w.setAllowFileAccess(false);w.setAllowContentAccess(false);w.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
  w.setUseWideViewPort(true);w.setLoadWithOverviewMode(true);w.setBuiltInZoomControls(true);w.setDisplayZoomControls(false);
  w.setSupportMultipleWindows(true);w.setJavaScriptCanOpenWindowsAutomatically(false);w.setCacheMode(WebSettings.LOAD_DEFAULT);
  w.setMediaPlaybackRequiresUserGesture(true);b.ua=w.getUserAgentString();
  android.webkit.CookieManager cm=android.webkit.CookieManager.getInstance();cm.setAcceptCookie(true);cm.setAcceptThirdPartyCookies(v,true);
  v.setWebViewClient(new WebViewClient(){
   @Override public boolean shouldOverrideUrlLoading(WebView x,WebResourceRequest r){
    String u=r.getUrl().toString();
    if(BrowserInput.safeHttps(u))return false;
    if(r.isForMainFrame()&&"http".equalsIgnoreCase(r.getUrl().getScheme())){
     String upgraded=BrowserInput.resolve(u);
     if(!upgraded.isEmpty())x.loadUrl(upgraded);
    }
    return true;
   }
   @Override public void onPageStarted(WebView x,String u,Bitmap bitmap){
    if("about:blank".equals(u)&&b.home)return;
    b.url=u;b.home=false;b.loaded=false;b.busy=true;b.error="";b.progress=1;
    if(selected(b)){if(active)finishScan("Navigation détectée");syncPage(b);refreshBrowser();}
   }
   @Override public void onPageFinished(WebView x,String u){
    if(b.home||"about:blank".equals(u))return;
    b.url=u;b.busy=false;b.progress=100;b.loaded=b.error.isEmpty();
    if(x.getTitle()!=null&&!x.getTitle().isEmpty())b.title=x.getTitle();
    if(b.loaded&&BrowserInput.safeHttps(u)&&!u.contains("demo.invalid")){remember("history",u,b.title);persistTabs();}
    android.webkit.CookieManager.getInstance().flush();
    if(selected(b)){syncPage(b);refreshBrowser();}
   }
   @Override public void doUpdateVisitedHistory(WebView x,String u,boolean reload){
    if(!b.home&&BrowserInput.safeHttps(u)){
     b.url=u;if(selected(b)&&tab==1&&address!=null&&!address.hasFocus())address.setText(u);
    }
   }
   @Override public void onReceivedError(WebView x,WebResourceRequest r,WebResourceError e){
    if(r.isForMainFrame()&&!b.home){b.error=e.getDescription().toString();b.url=r.getUrl().toString();b.loaded=false;b.busy=false;
     if(selected(b)){syncPage(b);refreshBrowser();}}
   }
   @Override public void onReceivedHttpError(WebView x,WebResourceRequest r,WebResourceResponse e){
    if(r.isForMainFrame()&&selected(b)&&tab==1&&browserNotice!=null)browserNotice.setText("Réponse du site : HTTP "+e.getStatusCode());
   }
   // WebView garde la validation TLS normale. Aucun contournement de certificat.
   @Override public boolean onRenderProcessGone(WebView x,RenderProcessGoneDetail d){
    if(selected(b)&&active)finishScan("Navigateur interrompu");
    int n=tabs.indexOf(b);detach(x);x.destroy();
    if(n>=0){BrowserTab replacement=newTab();replacement.home=false;replacement.url=b.url;replacement.title=b.title;replacement.error="Le moteur WebView a été interrompu. Réessaie.";tabs.set(n,replacement);if(selected(replacement)){syncPage(replacement);refreshBrowser();}}
    return true;
   }
  });
  v.setWebChromeClient(new WebChromeClient(){
   @Override public void onProgressChanged(WebView x,int p){b.progress=p;if(selected(b)&&tab==1&&progress!=null){progress.setProgress(p);progress.setVisibility(p<100&&b.busy?View.VISIBLE:View.GONE);}}
   @Override public void onReceivedTitle(WebView x,String t){if(t!=null&&!t.isEmpty())b.title=t;}
   @Override public boolean onCreateWindow(WebView x,boolean dialog,boolean gesture,android.os.Message msg){
    if(!gesture||tabs.size()>=8)return false;
    BrowserTab target=newTab();target.home=false;tabs.add(target);switchTab(tabs.size()-1);
    WebView.WebViewTransport transport=(WebView.WebViewTransport)msg.obj;transport.setWebView(target.view);msg.sendToTarget();return true;
   }
   @Override public void onCloseWindow(WebView x){int n=tabs.indexOf(b);if(n>=0)closeTab(n);}
  });
  v.setDownloadListener((u,agent,content,mime,len)->{
   if(BrowserInput.safeHttps(u))new AlertDialog.Builder(this).setTitle("Téléchargement").setMessage("Ouvrir ce fichier dans le navigateur système ?").setPositiveButton("Ouvrir",(a,k)->external(u)).setNegativeButton("Annuler",null).show();
  });
  return b;
 }
 void remember(String table,String u,String t){
  if(!BrowserInput.safeHttps(u)||u.contains("demo.invalid"))return;
  ContentValues val=new ContentValues();val.put("url",u);val.put("title",t==null||t.isEmpty()?u:t);val.put("visited",System.currentTimeMillis());
  db.insertWithOnConflict(table,null,val,SQLiteDatabase.CONFLICT_REPLACE);
  if(table.equals("history"))db.execSQL("DELETE FROM history WHERE url NOT IN (SELECT url FROM history ORDER BY visited DESC LIMIT 200)");
 }
 void restoreTabs(){
  restoring=true;
  try{
   JSONArray a=new JSONArray(prefs.getString("browser_tabs","[]"));
   for(int i=0;i<Math.min(a.length(),8);i++){
    JSONObject j=a.getJSONObject(i);
    BrowserTab b=newTab();String u=j.optString("url","");
    if(BrowserInput.safeHttps(u)&&!u.contains("demo.invalid")){b.url=u;b.title=j.optString("title",u);b.desktop=j.optBoolean("desktop",false);b.home=j.optBoolean("home",false);}
    tabs.add(b);
   }
  }catch(Exception ignored){}
  if(tabs.isEmpty())tabs.add(newTab());
  selected=Math.max(0,Math.min(prefs.getInt("browser_selected",0),tabs.size()-1));
  restoring=false;
 }
 void persistTabs(){
  if(restoring)return;
  JSONArray arr=new JSONArray();
  for(BrowserTab b:tabs){try{JSONObject j=new JSONObject();j.put("url",b.url);j.put("title",b.title);j.put("home",b.home);j.put("desktop",b.desktop);arr.put(j);}catch(Exception ignored){}}
  prefs.edit().putString("browser_tabs",arr.toString()).putInt("browser_selected",selected).apply();
 }
 void syncPage(BrowserTab b){web=b.view;ready=b.loaded&&!b.home&&b.error.isEmpty();loading=b.busy;}
 void setSelected(int n){selected=n;BrowserTab b=current();syncPage(b);if(!b.home&&b.view.getUrl()==null&&BrowserInput.safeHttps(b.url))loadTab(b,b.url);}
 void switchTab(int n){
  if(n<0||n>=tabs.size())return;
  if(n!=selected&&active)finishScan("Changement d’onglet");
  setSelected(n);show(1);persistTabs();
 }
 void closeTab(int n){
  if(n<0||n>=tabs.size())return;
  if(active)finishScan("Onglet fermé");
  BrowserTab old=tabs.remove(n);detach(old.view);old.view.destroy();if(tabs.isEmpty())tabs.add(newTab());if(n<selected)selected--;
  selected=Math.max(0,Math.min(selected,tabs.size()-1));setSelected(selected);show(1);persistTabs();
 }
 void addTab(){
  if(tabs.size()>=8){note("8 onglets maximum pour préserver la mémoire.");return;}
  tabs.add(newTab());switchTab(tabs.size()-1);
 }
 void tabsDialog(){
  LinearLayout content=line(false);
  ScrollView s=new ScrollView(this);s.addView(content);
  for(int n=0;n<tabs.size();n++){final int i=n;BrowserTab b=tabs.get(i);LinearLayout row=line(true);
   TextView t=btn((i==selected?"●  ":"")+(b.home?"Nouvel onglet":b.title),false,()->{switchTab(i);if(tabDialog!=null)tabDialog.dismiss();});t.setMaxLines(2);t.setEllipsize(TextUtils.TruncateAt.END);put(row,t,-2,1);
   fixed(row,tiny("×","Fermer l’onglet",()->{if(tabDialog!=null)tabDialog.dismiss();closeTab(i);}),44,48);put(content,row,-2,0);
  }
  tabDialog=new AlertDialog.Builder(this).setTitle("Onglets  ·  "+tabs.size()).setView(s).setPositiveButton("+ Nouvel onglet",(d,i)->addTab()).setNegativeButton("Fermer",null).show();
 }
 AlertDialog tabDialog;
 void show(int t){
  if(active&&t!=1)pauseScan();
  if(viewport!=null)viewport.removeAllViews();
  body.removeAllViews();nav.removeAllViews();tab=t;
  String[] names={"Synthèse","Web","Contacts"},icons={"▤","◎","✉"};int[] order={1,0,2};
  for(int n:order){int i=n;TextView v=btn(icons[i]+"\n"+names[i],i==t,()->show(i));v.setTextSize(13);v.setTypeface(Typeface.DEFAULT);v.setPadding(dp(3),dp(6),dp(3),dp(6));put(nav,v,54,1);}
  if(t==1){browser();return;}
  if(t==2){contacts();return;}
  ScrollView scroll=new ScrollView(this);LinearLayout home=line(false);scroll.addView(home);put(body,scroll,0,1);
  put(home,label("Extracteur Mail",26,white),-2,0);
  put(home,label("Synthèse des collectes",15,grey),-2,0);
  LinearLayout stats=line(true);
  for(String s:new String[]{count()+"\nContacts",prefs.getInt("runs",0)+"\nCollectes"}){
   TextView v=label(s,23,cyan);style(v,card);v.setGravity(Gravity.CENTER);put(stats,v,112,1);
  }
  put(home,stats,-2,0);
  put(home,btn(paused?"Reprendre la collecte":"Ouvrir le navigateur",true,()->show(1)),-2,0);
  put(home,btn("Démonstration · 20 contacts fictifs",false,this::demo),-2,0);
  put(home,btn("Réglages",false,this::settings),-2,0);
  put(home,label("Sync 30 Numérique   ·   "+VERSION,13,grey),-2,0);
 }
 EditText searchField(String hint){
  EditText e=new EditText(this);e.setSingleLine(true);e.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);
  e.setTextColor(white);e.setHintTextColor(grey);e.setHint(hint);e.setTextSize(15);
  e.setImeOptions(EditorInfo.IME_ACTION_GO);e.setPadding(dp(14),0,dp(9),0);e.setSelectAllOnFocus(true);style(e,card);
  e.setOnEditorActionListener((v,a,event)->{if(a==EditorInfo.IME_ACTION_GO||a==EditorInfo.IME_ACTION_SEARCH||(event!=null&&event.getKeyCode()==KeyEvent.KEYCODE_ENTER&&event.getAction()==KeyEvent.ACTION_DOWN)){go(v.getText().toString());return true;}return false;});
  return e;
 }
 void hideKeyboard(){View f=getCurrentFocus();if(f!=null){((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(f.getWindowToken(),0);f.clearFocus();}}
 void browser(){
  BrowserTab b=current();syncPage(b);
  LinearLayout top=line(true);
  fixed(top,tiny("⌂","Accueil web",this::homePage),36,48);
  address=searchField("Google ou URL");address.setText(b.home?"":b.url);put(top,address,48,1);
  fixed(top,tiny("➜","Rechercher ou ouvrir",()->go(address.getText().toString())),32,48);
  desktopButton=tiny("PC","Mode ordinateur",this::toggleDesktop);desktopButton.setTextSize(15);desktopButton.setTextColor(b.desktop?cyan:white);fixed(top,desktopButton,34,48);
  tabButton=tiny(""+tabs.size(),"Onglets",this::tabsDialog);tabButton.setTextSize(16);stroke(tabButton,card,grey,10);fixed(top,tabButton,31,34);
  fixed(top,tiny("⋮","Menu du navigateur",this::browserMenu),28,48);put(body,top,-2,0);
  LinearLayout second=line(true);
  fixed(second,tiny("‹","Page précédente",this::backPage),42,38);
  fixed(second,tiny("›","Page suivante",()->{if(!current().home&&web.canGoForward())web.goForward();else note("Aucune page suivante");}),42,38);
  fixed(second,tiny("↻","Actualiser",this::reloadPage),42,38);
  browserNotice=label("Navigateur indépendant",12,grey);browserNotice.setSingleLine();browserNotice.setEllipsize(TextUtils.TruncateAt.END);put(second,browserNotice,38,1);
  fixed(second,tiny("☆","Ajouter aux favoris",this::addFavorite),48,38);
  put(body,second,-2,0);
  progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(100);progress.setProgressTintList(android.content.res.ColorStateList.valueOf(cyan));put(body,progress,3,0);
  viewport=new FrameLayout(this);put(body,viewport,0,1);
  status=label("",12,grey);status.setPadding(dp(9),dp(3),dp(9),dp(3));put(body,status,-2,0);
  tools=line(true);put(body,tools,-2,0);
  refreshBrowser();body.setFocusableInTouchMode(true);body.requestFocus();
 }
 void refreshBrowser(){
  if(tab!=1||viewport==null||tabs.isEmpty())return;
  BrowserTab b=current();
  if(address!=null&&!address.hasFocus()){String u=b.home?"":b.url;if(!address.getText().toString().equals(u))address.setText(u);}
  if(progress!=null){progress.setProgress(b.progress);progress.setVisibility(b.busy&&b.progress<100?View.VISIBLE:View.GONE);}
  if(browserNotice!=null)browserNotice.setText(b.home?"Navigateur indépendant":(!b.error.isEmpty()?"Connexion impossible":b.desktop?"Mode ordinateur":b.busy?"Chargement…":b.title));
  if(tabButton!=null)tabButton.setText(""+tabs.size());
  if(desktopButton!=null)desktopButton.setTextColor(b.desktop?cyan:white);
  // Garde la WebView attachée pendant le chargement pour éviter les écrans blancs.
  if(!b.home&&b.error.isEmpty()){
   if(b.view.getParent()!=viewport){viewport.removeAllViews();detach(b.view);viewport.addView(b.view,new FrameLayout.LayoutParams(-1,-1));}
  }else{
   viewport.removeAllViews();
   viewport.addView(b.home?startPage():errorPage(b),new FrameLayout.LayoutParams(-1,-1));
  }
  controls();
 }
 void homePage(){
  if(active)finishScan("Retour à l’accueil");
  BrowserTab b=current();b.view.stopLoading();b.home=true;b.busy=false;b.error="";b.loaded=false;syncPage(b);hideKeyboard();refreshBrowser();persistTabs();
 }
 void backPage(){
  if(!current().home&&current().view.canGoBack()){current().view.goBack();return;}
  if(!current().home){homePage();return;}show(0);
 }
 void reloadPage(){BrowserTab b=current();if(b.home){refreshBrowser();return;}if(!b.error.isEmpty()&&BrowserInput.safeHttps(b.url)){loadTab(b,b.url);return;}b.view.reload();}
 void useDesktop(BrowserTab b){
  if(b.desktop){
   String ua=b.ua.replaceFirst("\\(Linux; Android[^)]*\\)","(X11; Linux x86_64)").replace(" Mobile","").replace("; wv","");
   b.view.getSettings().setUserAgentString(ua);b.view.getSettings().setLoadWithOverviewMode(true);
  }else b.view.getSettings().setUserAgentString(b.ua);
 }
 void toggleDesktop(){BrowserTab b=current();b.desktop=!b.desktop;useDesktop(b);persistTabs();if(!b.home)reloadPage();refreshBrowser();note(b.desktop?"Mode ordinateur":"Mode mobile");}
 void loadTab(BrowserTab b,String u){
  if(!BrowserInput.safeHttps(u)){note("Cette adresse ne peut pas être ouverte.");return;}
  if(active)finishScan("Nouvelle navigation");
  message="";
  b.home=false;b.url=u;b.error="";b.busy=true;b.loaded=false;b.progress=0;b.title=Uri.parse(u).getHost();useDesktop(b);
  if(selected(b)){syncPage(b);refreshBrowser();}
  b.view.loadUrl(u);persistTabs();
 }
 void go(String u){
  String target=BrowserInput.resolve(u);
  if(target.isEmpty()){note("Saisis une recherche ou une adresse valide.");return;}
  hideKeyboard();if(tab!=1)show(1);loadTab(current(),target);
 }
 void addFavorite(){
  BrowserTab b=current();if(b.home||!BrowserInput.safeHttps(b.url)){showSaved(true);return;}
  remember("favorites",b.url,b.title);note("Favori enregistré");
 }
 void external(String u){
  if(!BrowserInput.safeHttps(u))return;
  try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(u)).addCategory(Intent.CATEGORY_BROWSABLE));}catch(Exception e){note("Aucun navigateur externe disponible");}
 }
 void browserMenu(){
  String[] options={"Nouvel onglet","Historique","Favoris","Ajouter aux favoris","Recherche vocale","Traduire la page","Ouvrir dans le navigateur externe","Réglages","Démonstration"};
  new AlertDialog.Builder(this).setTitle("Navigateur").setItems(options,(a,i)->{
   switch(i){case 0:addTab();break;case 1:showSaved(false);break;case 2:showSaved(true);break;case 3:addFavorite();break;case 4:voiceSearch();break;case 5:translatePage();break;case 6:external(current().url);break;case 7:settings();break;case 8:demo();break;}
  }).show();
 }
 void voiceSearch(){
  Intent i=new Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
  i.putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL,android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
  i.putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE,"fr-FR");
  i.putExtra(android.speech.RecognizerIntent.EXTRA_PROMPT,"Rechercher sur Google");
  try{startActivityForResult(i,23);}catch(ActivityNotFoundException e){note("La reconnaissance vocale Android n’est pas disponible.");}
 }
 void translatePage(){
  BrowserTab b=current();
  if(b.home||!BrowserInput.safeHttps(b.url)){note("Ouvre d’abord une page publique.");return;}
  Uri targetUri=Uri.parse(b.url);
  // Ne transmet pas les paramètres, fragments ou chemins d'une page de connexion.
  if(targetUri.getQuery()!=null||targetUri.getFragment()!=null){note("Utilise une page publique sans paramètres pour la traduction.");return;}
  String u=b.url;
  new AlertDialog.Builder(this).setTitle("Traduire en français").setMessage("Google Traduction recevra l’adresse de cette page publique. Les pages nécessitant une connexion peuvent ne pas être traduites.").setNegativeButton("Annuler",null).setPositiveButton("Traduire",(d,k)->go("https://translate.google.com/translate?sl=auto&tl=fr&u="+Uri.encode(u))).show();
 }
 void showSaved(boolean fav){
  String table=fav?"favorites":"history";ArrayList<String> urls=new ArrayList<>(),labels=new ArrayList<>();
  try(Cursor c=db.rawQuery("SELECT url,title FROM "+table+" ORDER BY visited DESC",null)){
   while(c.moveToNext()){urls.add(c.getString(0));labels.add(c.getString(1)+"\n"+c.getString(0));}
  }
  AlertDialog.Builder d=new AlertDialog.Builder(this).setTitle(fav?"Favoris":"Historique").setNegativeButton("Fermer",null);
  if(labels.isEmpty())d.setMessage("Aucune page enregistrée.");
  else d.setItems(labels.toArray(new String[0]),(a,i)->go(urls.get(i))).setNeutralButton("Effacer",(a,i)->new AlertDialog.Builder(this).setTitle("Effacer "+(fav?"les favoris":"l’historique")+" ?").setPositiveButton("Effacer",(x,y)->{db.delete(table,null,null);if(tab==1&&current().home)refreshBrowser();}).setNegativeButton("Annuler",null).show());
  d.show();
 }
 View startPage(){
  ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);LinearLayout page=line(false);page.setPadding(dp(6),dp(20),dp(6),dp(14));scroll.addView(page);
  LinearLayout brand=line(true);brand.setGravity(Gravity.CENTER);ImageView logo=new ImageView(this);logo.setImageResource(getResources().getIdentifier("logo","drawable",getPackageName()));fixed(brand,logo,58,58);
  TextView word=label("Extracteur Mail",26,white);brand.addView(word);put(page,brand,-2,0);
  TextView subtitle=label("Rechercher sur le Web",14,grey);subtitle.setGravity(Gravity.CENTER);put(page,subtitle,-2,0);
  LinearLayout search=line(true);style(search,card);
  TextView google=label("G",23,0xff65a6ff);fixed(search,google,43,50);
  EditText query=searchField("Rechercher sur Google");query.setInputType(android.text.InputType.TYPE_CLASS_TEXT);query.setBackgroundColor(Color.TRANSPARENT);put(search,query,52,1);
  fixed(search,tiny("➜","Lancer la recherche",()->go(query.getText().toString())),50,52);put(page,search,58,0);
  LinearLayout actions=line(true);put(actions,btn("◷  Historique",false,()->showSaved(false)),50,1);put(actions,btn("☆  Favoris",false,()->showSaved(true)),50,1);put(page,actions,-2,0);
  put(page,label("Accès rapides",19,white),-2,0);
  String[] names={"Google","X","YouTube","TikTok","Instagram","GitHub"};
  String[] urls={"https://www.google.com","https://x.com","https://www.youtube.com","https://www.tiktok.com","https://www.instagram.com","https://github.com"};
  String[] symbols={"G","X","▶","♪","◎","GH"};int[] colors={0xff65a6ff,white,0xffff535c,cyan,0xfff192c0,white};
  for(int j=0;j<2;j++){LinearLayout row=line(true);
   for(int k=0;k<3;k++){final int i=j*3+k;LinearLayout tile=line(false);tile.setGravity(Gravity.CENTER_HORIZONTAL);TextView symbol=label(symbols[i],27,colors[i]);symbol.setGravity(Gravity.CENTER);style(symbol,card);tile.addView(symbol,new LinearLayout.LayoutParams(dp(54),dp(54)));
    TextView title=label(names[i],13,white);title.setGravity(Gravity.CENTER);tile.addView(title,new LinearLayout.LayoutParams(-1,-2));tile.setContentDescription("Ouvrir "+names[i]);tile.setOnClickListener(x->go(urls[i]));put(row,tile,-2,1);
   }put(page,row,-2,0);
  }
  put(page,label("Reprendre la navigation",20,white),-2,0);
  try(Cursor c=db.rawQuery("SELECT url,title FROM history ORDER BY visited DESC LIMIT 4",null)){
   if(c.getCount()==0)put(page,label("Tes pages récentes apparaîtront ici.",13,grey),-2,0);
   while(c.moveToNext()){String u=c.getString(0);LinearLayout tile=line(false);style(tile,card);TextView t=label(c.getString(1),16,white);t.setMaxLines(1);t.setEllipsize(TextUtils.TruncateAt.END);put(tile,t,-2,0);
    TextView host=label(Uri.parse(u).getHost(),12,grey);put(tile,host,-2,0);tile.setOnClickListener(x->go(u));put(page,tile,-2,0);}
  }
  return scroll;
 }
 View errorPage(BrowserTab b){
  LinearLayout l=line(false);l.setGravity(Gravity.CENTER);l.setPadding(dp(18),dp(24),dp(18),dp(24));
  TextView icon=label("◎",46,cyan);icon.setGravity(Gravity.CENTER);put(l,icon,-2,0);
  put(l,label("Impossible de charger la page",21,white),-2,0);
  TextView url=label(b.url,13,grey);url.setMaxLines(3);put(l,url,-2,0);put(l,label(b.error,14,grey),-2,0);
  put(l,btn("Réessayer",true,()->loadTab(b,b.url)),-2,0);
  put(l,btn("Ouvrir dans le navigateur externe",false,()->external(b.url)),-2,0);
  put(l,btn("Accueil",false,this::homePage),-2,0);return l;
 }
 void demo(){
  if(active)finishScan("Nouvelle page");
  show(1);BrowserTab b=current();b.home=false;b.error="";b.loaded=false;b.busy=true;b.url="https://demo.invalid/";syncPage(b);refreshBrowser();
  StringBuilder html=new StringBuilder("<meta name='viewport' content='width=device-width'><body style='background:#101f31;color:white;font:18px sans-serif;padding:16px'><h2>Annuaire fictif</h2>");
  for(int i=1;i<=20;i++)html.append("<p style='padding:14px'>Studio "+i+"<br>studio"+i+"@example.org</p>");
  b.view.loadDataWithBaseURL("https://demo.invalid/",html+"</body>","text/html","UTF-8",null);
 }
 void controls(){
  if(tab!=1||tools==null||status==null)return; tools.removeAllViews();
  if(!active){
   status.setText(message.isEmpty()?(current().home?"Ouvre une page pour lancer la collecte.":loading?"Chargement de la page…":"Page prête · collecte des contacts affichés"):message);
   TextView launch=btn("⌕  Extraire les e-mails",true,this::start);launch.setEnabled(ready&&!loading&&!current().home);launch.setAlpha(launch.isEnabled()?1f:.45f);put(tools,launch,-2,1);
  }else{
   status.setText((paused?"En pause":"En cours")+"  ·  "+round+" lectures  ·  +"+added+" contacts  ·  "+dupes+" doublons");
   put(tools,btn(paused?"Reprendre":"Pause",true,()->{if(paused){paused=false;controls();scan(++epoch);}else pauseScan();}),-2,1);
   put(tools,btn("Arrêter",false,()->finishScan("Arrêt manuel")),-2,1);
  }
 }
 void start(){
  if(!ready||loading||current().home||web.getUrl()==null){note("Attends le chargement de la page.");return;}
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
  put(body,label("Extracteur Mail",21,white),-2,0);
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
  super.onActivityResult(r,result,data);
  if(r==23){if(result==RESULT_OK&&data!=null){ArrayList<String> a=data.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS);if(a!=null&&!a.isEmpty())go(a.get(0));}return;}
  if(result!=RESULT_OK||data==null||data.getData()==null)return;
  worker.submit(()->{try(Writer w=new BufferedWriter(new OutputStreamWriter(getContentResolver().openOutputStream(data.getData(),"wt"),"UTF-8"));Cursor c=db.rawQuery("SELECT mail,source FROM contacts ORDER BY mail",null)){
   if(r==7)w.write("\ufeffEmail;Source\r\n");
   while(c.moveToNext())w.write((r==7?Extract.csv(c.getString(0))+";"+Extract.csv(c.getString(1)):c.getString(0))+"\r\n");
   w.flush();runOnUiThread(()->note("Export enregistré"));
  }catch(Exception e){runOnUiThread(()->note("Échec de l’export"));}});
 }
 void settings(){
  LinearLayout l=line(false);Switch sw=new Switch(this);sw.setText("Vérifier au démarrage");sw.setChecked(prefs.getBoolean("auto",false));sw.setOnCheckedChangeListener((b,v)->prefs.edit().putBoolean("auto",v).apply());put(l,sw,54,0);
  put(l,btn("Vérifier les mises à jour",true,()->check(true)),-2,0);
  put(l,btn("Effacer les sessions web",false,()->new AlertDialog.Builder(this).setTitle("Déconnecter les sites ?").setPositiveButton("Confirmer",(d,i)->{homePage();android.webkit.CookieManager.getInstance().removeAllCookies(null);WebStorage.getInstance().deleteAllData();for(BrowserTab b:tabs)b.view.clearCache(true);}).setNegativeButton("Annuler",null).show()),-2,0);
  new AlertDialog.Builder(this).setTitle("Réglages · "+VERSION).setView(l).setNegativeButton("Fermer",null).show();
 }
 void check(boolean manual){
  worker.submit(()->{try{
   HttpURLConnection h=(HttpURLConnection)new URL("https://api.github.com/repos/Chasmet/Extracteur-mail/releases/latest").openConnection();h.setConnectTimeout(6000);h.setReadTimeout(7000);
   if(h.getResponseCode()==404){if(manual)runOnUiThread(()->note("Aucune version publique disponible"));return;}
   try(Scanner s=new Scanner(h.getInputStream(),"UTF-8").useDelimiter("\\A")){
    JSONObject obj=new JSONObject(s.next());String tag=obj.getString("tag_name").replaceFirst("^v","");String[] parts=tag.split("\\.");
    int[] now={1,1,0};boolean newer=false;for(int i=0;i<3;i++){int n=i<parts.length?Integer.parseInt(parts[i]):0;if(n!=now[i]){newer=n>now[i];break;}}
    if(newer)runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())new AlertDialog.Builder(this).setTitle("Version "+tag+" disponible").setPositiveButton("Voir sur GitHub",(a,k)->startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/Chasmet/Extracteur-mail/releases/latest")))).setNegativeButton("Fermer",null).show();});
    else if(manual)runOnUiThread(()->note("Application à jour"));
   }
  }catch(Exception e){if(manual)runOnUiThread(()->note("Vérification indisponible"));}});
 }
 @Override public void onBackPressed(){if(tab==1&&!current().home){backPage();}else if(tab!=1){show(1);}else super.onBackPressed();}
 @Override protected void onPause(){pauseScan();persistTabs();android.webkit.CookieManager.getInstance().flush();super.onPause();}
 @Override protected void onDestroy(){epoch++;worker.shutdown();for(BrowserTab b:tabs){detach(b.view);b.view.destroy();}super.onDestroy();}
}
