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
 static final String VERSION="1.3.0";
 AppUpdater updater;
 int bg,card,cyan,white,grey,muted,green,danger,tint;
 boolean light,imeOpen,focusMode;
 ContactsScreen contactsScreen;
 LinearLayout root,body,nav,tools,bar; FrameLayout viewport; WebView web;
 EditText address; TextView status; ProgressBar progress;
 int mode(){return prefs.getInt("theme",0);}
 void applyTheme(){
  light=mode()==1 || (mode()==2&&(getResources().getConfiguration().uiMode&48)==16);
  setTheme(light?android.R.style.Theme_Material_Light_NoActionBar:android.R.style.Theme_Material_NoActionBar);
  bg=light?0xfff4f7fb:0xff0c111a;
  card=light?0xffffffff:0xff19222f;
  muted=light?0xffdce4ec:0xff2a3646;
  white=light?0xff101e30:0xfff5f8ff;
  cyan=light?0xff006f73:0xff54e2d9;
  tint=light?0xffd6f5f2:0xff15383e;
  grey=light?0xff52637a:0xffa5b5c9;
  danger=light?0xffb02845:0xffff8997;
  green=light?0xff256836:0xffaee687;
  Window w=getWindow();
  w.setStatusBarColor(bg);w.setNavigationBarColor(bg);
  if(Build.VERSION.SDK_INT>=30){
   w.setDecorFitsSystemWindows(false);
   WindowInsetsController c=w.getDecorView().getWindowInsetsController();
   int mask=WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
   if(c!=null)c.setSystemBarsAppearance(light?mask:0,mask);
  }else w.getDecorView().setSystemUiVisibility((light?View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR:0)|View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
  if(root!=null){root.setBackgroundColor(bg);root.requestApplyInsets();}
 }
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
 GradientDrawable shape(int color,int r){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(r));return g;}
 void style(View v,int c){v.setBackground(shape(c,16));}
 void stroke(View v,int c,int border,int radius){GradientDrawable g=shape(c,radius);g.setStroke(dp(1),border);v.setBackground(g);}
 void touch(View v,Runnable action){
  v.setForeground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x3490bad0),null,shape(Color.WHITE,16)));
  v.setOnClickListener(x->action.run());v.setFocusable(true);
 }
 TextView text(String t,int size,int color){
  TextView v=new TextView(this);v.setText(t);v.setTextSize(size);v.setTextColor(color);
  if(size>=18)v.setTypeface(Typeface.DEFAULT_BOLD);return v;
 }
 TextView label(String t,int size,int color){
  TextView v=text(t,size,color);v.setPadding(dp(9),dp(6),dp(9),dp(6));return v;
 }
 TextView btn(String t,boolean primary,Runnable action){
  TextView v=label(t,15,primary?(light?Color.WHITE:bg):white);style(v,primary?cyan:card);v.setGravity(Gravity.CENTER);v.setTypeface(Typeface.create("sans-serif-medium",0));v.setMinHeight(dp(48));touch(v,action);return v;
 }
 void withIcon(TextView v,String name,int size,int color){
  Drawable d=Icons.get(name,color);d.setBounds(0,0,dp(size),dp(size));v.setCompoundDrawablesRelative(d,null,null,null);v.setCompoundDrawablePadding(dp(8));
 }
 ImageButton icon(String name,String description,Runnable click){
  ImageButton b=new ImageButton(this);b.setScaleType(ImageView.ScaleType.FIT_CENTER);b.setPadding(dp(13),dp(13),dp(13),dp(13));b.setImageDrawable(Icons.get(name,white));b.setBackground(null);b.setContentDescription(description);touch(b,click);return b;
 }
 ImageView glyph(String name,int color){
  ImageView i=new ImageView(this);i.setScaleType(ImageView.ScaleType.FIT_CENTER);i.setImageDrawable(Icons.get(name,color));i.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);return i;
 }
 void add(LinearLayout l,View child,int margin){
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(margin);l.addView(child,p);
 }
 void flex(LinearLayout l,View v){l.addView(v,new LinearLayout.LayoutParams(0,-2,1));}
 void trim(TextView t){t.setSingleLine(true);t.setEllipsize(TextUtils.TruncateAt.END);}
 void pad(View v,int x,int y){v.setPadding(dp(x),dp(y),dp(x),dp(y));}
 void inset(WindowInsets i){
  int l=i.getSystemWindowInsetLeft(),r=i.getSystemWindowInsetRight(),top=i.getSystemWindowInsetTop(),bottom=i.getSystemWindowInsetBottom();
  if(Build.VERSION.SDK_INT>=30){
   Insets bars=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
   l=bars.left;r=bars.right;top=bars.top;bottom=bars.bottom;imeOpen=i.isVisible(WindowInsets.Type.ime());
  }else imeOpen=bottom>dp(120);
  root.setPadding(l,top,r,bottom);chrome();
 }
 void chrome(){
  boolean full=focusMode&&tab==1&&viewport!=null&&!current().home&&!active;
  nav.setVisibility(imeOpen||full?View.GONE:View.VISIBLE);
  if(tab==1&&viewport!=null){
   boolean compact=imeOpen||current().home||full;
   tools.setVisibility(compact?View.GONE:View.VISIBLE);
   status.setVisibility(compact||status.length()==0?View.GONE:View.VISIBLE);
  }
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
  prefs=getSharedPreferences("settings",0);applyTheme();
  updater=new AppUpdater(this,prefs);contactsScreen=new ContactsScreen(this);
  db.execSQL("CREATE TABLE IF NOT EXISTS runs(site TEXT,added INTEGER,dupes INTEGER,finished INTEGER,reason TEXT)");
  root=line(false);root.setBackgroundColor(bg);body=line(false);nav=line(true);
  root.addView(body,new LinearLayout.LayoutParams(-1,0,1));root.addView(nav,new LinearLayout.LayoutParams(-1,-2));
  body.setFocusableInTouchMode(true);body.setDescendantFocusability(ViewGroup.FOCUS_BEFORE_DESCENDANTS);
  root.setOnApplyWindowInsetsListener((v,i)->{inset(i);return i;});
  setContentView(root);root.requestApplyInsets();
  restoreTabs();setSelected(Math.min(selected,tabs.size()-1));show(1);
 }
 @Override public void onConfigurationChanged(android.content.res.Configuration c){
  super.onConfigurationChanged(c);
  if(mode()==2&&light!=((c.uiMode&48)==16)){applyTheme();show(tab);}
  root.requestApplyInsets();
 }
 BrowserTab newTab(){
  BrowserTab b=new BrowserTab();
  WebView v=new WebView(this);b.view=v;v.setBackgroundColor(0xffffffff);
  WebSettings w=v.getSettings();w.setTextZoom(prefs.getInt("zoom",100));w.setJavaScriptEnabled(true);w.setDomStorageEnabled(true);w.setDatabaseEnabled(true);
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
    if(b.home||"about:blank".equals(u))return;
    b.url=u;b.home=false;b.loaded=false;b.busy=true;b.error="";b.progress=1;
    if(selected(b)){if(address!=null&&address.hasFocus())hideKeyboard();if(active)finishScan("Navigation détectée");message="";syncPage(b);refreshBrowser();}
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
     b.url=u;if(selected(b)&&tab==1&&address!=null&&!address.hasFocus())address.setText(host(u));
    }
   }
   @Override public void onReceivedError(WebView x,WebResourceRequest r,WebResourceError e){
    if(r.isForMainFrame()&&!b.home){b.error=e.getDescription().toString();b.url=r.getUrl().toString();b.loaded=false;b.busy=false;
     if(selected(b)){syncPage(b);refreshBrowser();}}
   }
   @Override public void onReceivedHttpError(WebView x,WebResourceRequest r,WebResourceResponse e){
    if(r.isForMainFrame()&&selected(b)&&tab==1)note("Le site a répondu avec le code HTTP "+e.getStatusCode());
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
  if("history".equals(table)&&!prefs.getBoolean("history",true))return;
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
  if(n!=selected){message="";focusMode=false;}
  setSelected(n);show(1);persistTabs();
 }
 void closeTab(int n){
  if(n<0||n>=tabs.size())return;
  if(active&&n==selected)finishScan("Onglet fermé");
  if(n==selected){message="";focusMode=false;}
  BrowserTab old=tabs.remove(n);detach(old.view);old.view.destroy();if(tabs.isEmpty())tabs.add(newTab());if(n<selected)selected--;
  selected=Math.max(0,Math.min(selected,tabs.size()-1));setSelected(selected);show(1);persistTabs();
 }
 void addTab(){
  if(tabs.size()>=8){note("8 onglets maximum pour préserver la mémoire.");return;}
  tabs.add(newTab());switchTab(tabs.size()-1);
 }
 void show(int t){
  hideKeyboard();
  focusMode=false;
  if(tab==2)contactsScreen.leave();
  if(tab==3)updater.unbind();
  if(active&&t!=1)pauseScan();
  if(viewport!=null)viewport.removeAllViews();
  viewport=null;tools=null;status=null;progress=null;address=null;
  body.removeAllViews();nav.removeAllViews();tab=t;
  pad(body,t==2?12:0,0);
  nav.setBackgroundColor(light?card:0xff111a26);pad(nav,5,7);
  String[] names={"Collectes","Web","Contacts","Réglages"},icons={"scan","globe","users","settings"};
  for(int n:new int[]{1,0,2,3}){
   boolean activeItem=t==n;
   LinearLayout item=line(false);item.setGravity(Gravity.CENTER_HORIZONTAL);item.setSelected(activeItem);
   ImageView iv=glyph(icons[n],activeItem?cyan:grey);if(activeItem)style(iv,tint);
   pad(iv,0,5);fixed(item,iv,60,32);
   TextView title=text(names[n],12,activeItem?cyan:grey);if(activeItem)title.setTypeface(Typeface.DEFAULT_BOLD);
   title.setGravity(Gravity.CENTER);title.setMaxLines(1);title.setPadding(0,dp(2),0,dp(1));
   title.setAutoSizeTextTypeUniformWithConfiguration(10,12,1,android.util.TypedValue.COMPLEX_UNIT_SP);
   item.addView(title,new LinearLayout.LayoutParams(-1,dp(21)));
   item.setContentDescription(names[n]);title.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
   touch(item,()->{if(tab!=n)show(n);});
   flex(nav,item);
  }
  body.requestFocus();
  if(t==1)browser();else if(t==2)contactsScreen.render();else if(t==0)RunsScreen.render(this);else PreferencesScreen.render(this);
  chrome();
 }
 String host(String url){
  String name=Uri.parse(url).getHost();
  if(name==null)return "";
  return name.equals("demo.invalid")?"Démonstration":name.replaceFirst("^www\\.","");
 }
 boolean demoPage(){return "https://demo.invalid/".equals(current().url);}
 EditText searchField(String hint){
  EditText e=new EditText(this);
  e.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
  e.setSingleLine(true);e.setBackground(null);e.setTextColor(white);e.setHintTextColor(grey);e.setHint(hint);e.setTextSize(15);
  e.setImeOptions(EditorInfo.IME_ACTION_GO|EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING|EditorInfo.IME_FLAG_NO_EXTRACT_UI);
  e.setPadding(dp(3),0,dp(3),0);e.setSelectAllOnFocus(true);e.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
  e.setOnEditorActionListener((v,a,event)->{if(a==EditorInfo.IME_ACTION_GO||a==EditorInfo.IME_ACTION_SEARCH||(event!=null&&event.getKeyCode()==KeyEvent.KEYCODE_ENTER&&event.getAction()==KeyEvent.ACTION_DOWN)){go(v.getText().toString());return true;}return false;});
  return e;
 }
 void hideKeyboard(){View f=getCurrentFocus();if(f!=null){((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(f.getWindowToken(),0);f.clearFocus();}if(body!=null)body.requestFocus();}
 void tabCounter(LinearLayout parent){
  FrameLayout target=new FrameLayout(this);
  TextView number=text(""+tabs.size(),14,white);number.setGravity(Gravity.CENTER);number.setTypeface(Typeface.DEFAULT_BOLD);
  GradientDrawable border=shape(Color.TRANSPARENT,7);border.setStroke(dp(2),white);number.setBackground(border);
  target.addView(number,new FrameLayout.LayoutParams(dp(24),dp(24),Gravity.CENTER));target.setContentDescription("Onglets, "+tabs.size());
  touch(target,this::tabsDialog);fixed(parent,target,48,48);
 }
 void browser(){
  BrowserTab b=current();syncPage(b);bar=line(true);pad(bar,2,5);
  fixed(bar,icon("home","Accueil web",this::homePage),48,48);
  LinearLayout field=line(true);style(field,card);field.setPadding(dp(10),0,0,0);
  ImageView lock=glyph(b.desktop?"monitor":"lock",grey);fixed(field,lock,16,16);
  address=searchField("Recherche ou URL");address.setTextSize(14);address.setPadding(dp(8),0,dp(4),0);
  field.addView(address,new LinearLayout.LayoutParams(0,dp(46),1));
  ImageButton open=icon("arrow-right","Ouvrir",()->go(address.getText().toString()));open.setVisibility(View.GONE);
  fixed(field,open,44,46);flex(bar,field);
  address.setOnFocusChangeListener((v,f)->{
   open.setVisibility(f?View.VISIBLE:View.GONE);lock.setVisibility(f?View.GONE:View.VISIBLE);
   address.setText(f?current().url:host(current().url));
   if(f)address.post(()->{if(address!=null&&address.hasFocus())address.selectAll();});
  });
  tabCounter(bar);fixed(bar,icon("more","Menu du navigateur",this::browserMenu),48,48);
  add(body,bar,0);
  progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(100);
  progress.setProgressTintList(android.content.res.ColorStateList.valueOf(cyan));body.addView(progress,new LinearLayout.LayoutParams(-1,dp(3)));
  viewport=new FrameLayout(this);body.addView(viewport,new LinearLayout.LayoutParams(-1,0,1));
  status=label("",13,cyan);status.setGravity(Gravity.CENTER);status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
  add(body,status,0);tools=line(true);pad(tools,6,3);add(body,tools,0);
  refreshBrowser();
 }
 void refreshBrowser(){
  if(tab!=1||viewport==null||tabs.isEmpty())return;
  BrowserTab b=current();if(!b.error.isEmpty())focusMode=false;bar.setVisibility(b.home?View.GONE:View.VISIBLE);
  if(!address.hasFocus())address.setText(host(b.url));
  progress.setProgress(b.progress);progress.setVisibility(!b.home&&b.busy&&b.progress<100?View.VISIBLE:View.GONE);
  if(!b.home&&b.error.isEmpty()){
   if(b.view.getParent()!=viewport){viewport.removeAllViews();detach(b.view);viewport.addView(b.view,new FrameLayout.LayoutParams(-1,-1));}
  }else{
   viewport.removeAllViews();
   viewport.addView(b.home?startPage():errorPage(b),new FrameLayout.LayoutParams(-1,-1));
  }
  controls();
 }
 void homePage(){
  focusMode=false;
  if(active)finishScan("Retour à l’accueil");
  BrowserTab b=current();b.view.stopLoading();b.home=true;b.busy=false;b.error="";b.loaded=false;syncPage(b);hideKeyboard();refreshBrowser();persistTabs();
 }
 void backPage(){
  if(!current().home&&!demoPage()&&current().view.canGoBack()){current().view.goBack();return;}
  if(!current().home){homePage();return;}show(0);
 }
 void reloadPage(){BrowserTab b=current();if(b.home){refreshBrowser();return;}if(!b.error.isEmpty()&&BrowserInput.safeHttps(b.url)){loadTab(b,b.url);return;}b.view.reload();}
 void useDesktop(BrowserTab b){
  if(b.desktop){
   String ua=b.ua.replaceFirst("\\(Linux; Android[^)]*\\)","(X11; Linux x86_64)").replace(" Mobile","").replace("; wv","");
   b.view.getSettings().setUserAgentString(ua);b.view.getSettings().setLoadWithOverviewMode(true);
  }else b.view.getSettings().setUserAgentString(b.ua);
 }
 void toggleDesktop(){BrowserTab b=current();b.desktop=!b.desktop;useDesktop(b);persistTabs();if(!b.home&&!demoPage())reloadPage();show(1);note(b.desktop?"Mode ordinateur":"Mode mobile");}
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
 class Sheet {
  Dialog dialog=new Dialog(Main.this);
  LinearLayout box=line(false);
  Sheet(String title){
   dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);dialog.setCanceledOnTouchOutside(true);
   ScrollView scroll=new ScrollView(Main.this);pad(box,12,12);
   LinearLayout head=line(true);flex(head,label(title,21,white));fixed(head,icon("x","Fermer",dialog::dismiss),48,48);add(box,head,0);
   scroll.addView(box);dialog.setContentView(scroll);
   Window w=dialog.getWindow();w.setBackgroundDrawable(shape(card,24));w.setGravity(Gravity.BOTTOM);w.setDimAmount(.53f);
  }
  void open(){
   dialog.show();Window w=dialog.getWindow();int h=root.getHeight()-root.getPaddingTop()-root.getPaddingBottom();
   w.setLayout(Math.min(root.getWidth()-dp(16),dp(540)),-2);WindowManager.LayoutParams p=w.getAttributes();p.y=dp(8);w.setAttributes(p);
   box.post(()->{if(dialog.isShowing()&&box.getHeight()>h*.86)w.setLayout(w.getAttributes().width,(int)(h*.86));});
  }
  void option(String id,String name,Runnable action){
   LinearLayout row=line(true);pad(row,12,0);row.setMinimumHeight(dp(52));fixed(row,glyph(id,cyan),22,22);
   TextView title=label(name,16,white);title.setPadding(dp(16),dp(7),dp(8),dp(7));flex(row,title);
   touch(row,()->{dialog.dismiss();action.run();});add(box,row,0);
  }
 }
 void tabsDialog(){
  Sheet s=new Sheet("Onglets · "+tabs.size()+"/8");
  for(int i=0;i<tabs.size();i++){
   int index=i;BrowserTab b=tabs.get(i);LinearLayout row=line(true);if(i==selected)style(row,tint);
   LinearLayout link=linkRow(b.home?"Accueil web":b.title,b.home?"Nouvel onglet":host(b.url),b.home?"home":siteGlyph(b.url));
   touch(link,()->{s.dialog.dismiss();switchTab(index);});flex(row,link);
   fixed(row,icon("x","Fermer cet onglet",()->{s.dialog.dismiss();closeTab(index);}),48,48);add(s.box,row,4);
  }
  if(tabs.size()<8)s.option("plus","Nouvel onglet",this::addTab);s.open();
 }
 void browserMenu(){
  Sheet s=new Sheet("Navigateur");BrowserTab b=current();
  if(tabs.size()<8)s.option("plus","Nouvel onglet",this::addTab);
  if(!b.home&&!demoPage()){
   boolean favorite=DatabaseUtils.queryNumEntries(db,"favorites","url=?",new String[]{b.url})>0;
   s.option(favorite?"star-filled":"star",favorite?"Retirer des favoris":"Ajouter aux favoris",()->{
    if(favorite){db.delete("favorites","url=?",new String[]{b.url});note("Favori retiré");}else addFavorite();
   });
  }
  s.option("history","Historique",()->showSaved(false));s.option("star","Favoris",()->showSaved(true));
  if(b.home||!demoPage())s.option(b.desktop?"smartphone":"monitor",b.desktop?"Passer en mode mobile":"Mode ordinateur",this::toggleDesktop);
  if(!b.home&&!demoPage()){
   s.option(focusMode?"minimize":"maximize",focusMode?"Afficher les commandes":"Agrandir la page",()->{focusMode=!focusMode;chrome();});
   s.option("translate","Traduire en français",this::translatePage);
   s.option("copy","Copier l’adresse",()->{((ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("URL",b.url));note("Adresse copiée");});
   s.option("external-link","Ouvrir dans un autre navigateur",()->external(b.url));
  }
  s.option("mic","Recherche vocale",this::voiceSearch);
  s.option("play","Démonstration",this::demo);s.option("settings","Réglages",()->show(3));s.open();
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
 static final String[] NAMES={"Google","X","YouTube","TikTok","Instagram","ChatGPT","GitHub","LinkedIn"};
 static final String[] SITES={"www.google.com","x.com","www.youtube.com","www.tiktok.com","www.instagram.com","chatgpt.com","github.com","www.linkedin.com"};
 String siteGlyph(String url){
  String name=host(url);
  for(int n=0;n<SITES.length;n++)if(SITES[n].equals(name)||SITES[n].equals("www."+name))return "site-"+NAMES[n].toLowerCase(Locale.ROOT);
  return "globe";
 }
 LinearLayout linkRow(String title,String subtitle,String glyphName){
  LinearLayout link=line(true);pad(link,12,11);ImageView i=glyph(glyphName,glyphName.startsWith("site-")?white:cyan);fixed(link,i,23,23);
  LinearLayout labels=line(false);labels.setPadding(dp(13),0,0,0);TextView t=text(title,15,white);t.setTypeface(Typeface.create("sans-serif-medium",0));trim(t);add(labels,t,0);
  TextView sub=text(subtitle,13,grey);trim(sub);add(labels,sub,3);flex(link,labels);return link;
 }
 void showSaved(boolean fav){
  String table=fav?"favorites":"history";Sheet s=new Sheet(fav?"Favoris":"Historique");
  ArrayList<String[]> rows=new ArrayList<>();
  try(Cursor c=db.rawQuery("SELECT url,title FROM "+table+" ORDER BY visited DESC",null)){
   while(c.moveToNext())rows.add(new String[]{c.getString(0),c.getString(1)});
  }
  if(rows.isEmpty()){
   add(s.box,label(fav?"Depuis une page, ouvre le menu puis choisis « Ajouter aux favoris ».":"Les pages consultées apparaîtront ici si l’historique est activé.",15,grey),8);
  }else{
   EditText query=new EditText(this);query.setHint("Rechercher par titre ou site");query.setHintTextColor(grey);query.setTextColor(white);query.setTextSize(15);query.setSingleLine(true);style(query,bg);pad(query,14,12);add(s.box,query,6);
   LinearLayout entries=line(false);add(s.box,entries,8);
   Runnable update=()->{
    String q=query.getText().toString().trim().toLowerCase(Locale.ROOT);entries.removeAllViews();
    for(String[] r:rows){
     String url=r[0];if(!(r[1]+" "+host(url)).toLowerCase(Locale.ROOT).contains(q))continue;
     LinearLayout link=linkRow(r[1],host(url),siteGlyph(url));touch(link,()->{s.dialog.dismiss();go(url);});
     LinearLayout row=line(true);flex(row,link);fixed(row,icon("x","Retirer "+r[1],()->{
      db.delete(table,"url=?",new String[]{url});rows.remove(r);entries.removeView(row);
      if(tab==1&&current().home)refreshBrowser();if(rows.isEmpty())s.dialog.dismiss();
     }),48,48);add(entries,row,0);
    }
    if(entries.getChildCount()==0)add(entries,label("Aucun résultat",15,grey),8);
   };
   update.run();watch(query,update);
   s.option("trash",fav?"Effacer les favoris":"Effacer l’historique",()->new AlertDialog.Builder(this).setTitle(fav?"Effacer tous les favoris ?":"Effacer l’historique ?").setPositiveButton("Effacer",(a,k)->{db.delete(table,null,null);if(tab==1&&current().home)refreshBrowser();}).setNegativeButton("Annuler",null).show());
  }
  s.box.setFocusableInTouchMode(true);s.box.requestFocus();s.open();
 }
 void watch(EditText field,Runnable update){
  field.addTextChangedListener(new android.text.TextWatcher(){
   public void onTextChanged(CharSequence s,int start,int before,int count){}
   public void beforeTextChanged(CharSequence s,int start,int count,int after){}
   public void afterTextChanged(android.text.Editable s){update.run();}
  });
 }
 LinearLayout quick(String name,String title,Runnable action){
  LinearLayout v=line(true);v.setMinimumHeight(dp(50));v.setGravity(Gravity.CENTER);style(v,card);
  fixed(v,glyph(name,cyan),19,19);TextView t=text(title,14,white);t.setPadding(dp(8),0,0,0);v.addView(t);
  touch(v,action);return v;
 }
 View startPage(){
  ScrollView scroll=new ScrollView(this);LinearLayout page=line(false);
  page.setFocusableInTouchMode(true);page.setPadding(dp(18),dp(10),dp(18),dp(22));scroll.addView(page);
  LinearLayout brand=line(true);ImageView logo=new ImageView(this);logo.setImageResource(getResources().getIdentifier("logo","drawable",getPackageName()));
  style(logo,0xff09182c);logo.setClipToOutline(true);fixed(brand,logo,42,42);
  TextView word=label("Extracteur Mail",21,white);word.setMaxLines(1);
  word.setAutoSizeTextTypeUniformWithConfiguration(13,21,1,android.util.TypedValue.COMPLEX_UNIT_SP);
  brand.addView(word,new LinearLayout.LayoutParams(0,dp(48),1));word.setGravity(Gravity.CENTER_VERTICAL);
  if(getResources().getConfiguration().screenWidthDp>=380)fixed(brand,icon("plus","Nouvel onglet",this::addTab),48,48);
  tabCounter(brand);fixed(brand,icon("more","Menu du navigateur",this::browserMenu),44,48);add(page,brand,1);
  LinearLayout search=line(true);stroke(search,card,muted,22);search.setPadding(dp(17),0,dp(5),0);
  fixed(search,glyph("site-google",white),24,24);
  EditText query=searchField("Rechercher ou saisir une URL");query.setPadding(dp(13),0,dp(2),0);query.setTextSize(getResources().getConfiguration().screenWidthDp<370?14:15);
  search.addView(query,new LinearLayout.LayoutParams(0,dp(60),1));
  ImageButton mic=icon("mic","Recherche vocale",()->{if(query.length()==0)voiceSearch();else go(query.getText().toString());});
  watch(query,()->{boolean empty=query.length()==0;mic.setImageDrawable(Icons.get(empty?"mic":"arrow-right",empty?white:cyan));mic.setContentDescription(empty?"Recherche vocale":"Rechercher");});
  query.setOnFocusChangeListener((v,f)->stroke(search,card,f?cyan:muted,22));
  fixed(search,mic,48,48);add(page,search,20);
  LinearLayout shortcuts=line(true);flex(shortcuts,quick("history","Historique",()->showSaved(false)));fixed(shortcuts,new Space(this),10,1);
  flex(shortcuts,quick("star","Favoris",()->showSaved(true)));add(page,shortcuts,12);
  add(page,text("Accès rapides",19,white),26);
  for(int j=0;j<2;j++){
   LinearLayout row=line(true);row.setGravity(Gravity.TOP);
   for(int k=0;k<4;k++){
    int i=j*4+k;LinearLayout tile=line(false);tile.setGravity(Gravity.CENTER_HORIZONTAL);
    ImageView mark=glyph("site-"+NAMES[i].toLowerCase(Locale.ROOT),white);pad(mark,13,13);style(mark,card);fixed(tile,mark,58,58);
    TextView title=text(NAMES[i],13,white);title.setGravity(Gravity.CENTER);title.setMaxLines(1);
    title.setAutoSizeTextTypeUniformWithConfiguration(10,13,1,android.util.TypedValue.COMPLEX_UNIT_SP);
    LinearLayout.LayoutParams cap=new LinearLayout.LayoutParams(-1,dp(21));cap.topMargin=dp(5);tile.addView(title,cap);
    touch(tile,()->go("https://"+SITES[i]));flex(row,tile);
   }add(page,row,16);
  }
  String previous=current().url;boolean recover=BrowserInput.safeHttps(previous)&&!demoPage();
  if(recover||DatabaseUtils.queryNumEntries(db,"history")>0){
   LinearLayout head=line(true);flex(head,text("Reprendre",19,white));TextView all=label("Tout voir",14,cyan);all.setMinHeight(dp(46));all.setGravity(Gravity.CENTER);touch(all,()->showSaved(false));head.addView(all);add(page,head,14);
   if(recover)recent(page,previous,current().title,true);
   try(Cursor c=db.rawQuery("SELECT url,title FROM history WHERE url<>? ORDER BY visited DESC LIMIT "+(recover?2:3),new String[]{previous})){
    while(c.moveToNext())recent(page,c.getString(0),c.getString(1),false);
   }
  }
  LinearLayout demoBlock=line(true);GradientDrawable fill=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff173e4b,0xff14253c});fill.setCornerRadius(dp(20));demoBlock.setBackground(fill);
  pad(demoBlock,16,18);
  ImageView scan=glyph("scan",0xff70ede1);fixed(demoBlock,scan,30,30);
  LinearLayout words=line(false);words.setPadding(dp(15),0,dp(4),0);
  TextView heading=text("Tester la collecte",17,0xfff6fbff);heading.setTypeface(Typeface.DEFAULT_BOLD);add(words,heading,0);
  add(words,text("20 contacts fictifs, sans sauvegarde",13,0xffb8d3df),5);
  flex(demoBlock,words);fixed(demoBlock,glyph("arrow-right",0xff76f0de),22,22);touch(demoBlock,this::demo);add(page,demoBlock,25);
  return scroll;
 }
 void recent(LinearLayout page,String u,String title,boolean resume){
  LinearLayout link=linkRow(title,host(u),siteGlyph(u));style(link,card);fixed(link,glyph("arrow-up-right",grey),20,20);
  touch(link,()->{if(resume&&u.equals(current().view.getUrl())&&current().view.getContentHeight()>0){
   BrowserTab b=current();b.home=false;b.loaded=true;b.busy=false;syncPage(b);refreshBrowser();persistTabs();
  }else go(u);});add(page,link,7);
 }
 View errorPage(BrowserTab b){
  ScrollView scroll=new ScrollView(this);LinearLayout l=line(false);pad(l,22,32);scroll.addView(l);
  fixed(l,glyph("wifi-off",cyan),44,44);add(l,text("Page indisponible",24,white),18);
  add(l,text(host(b.url),16,cyan),6);
  add(l,text("Vérifie l’adresse et ta connexion. Si le site bloque les navigateurs intégrés, essaie un autre navigateur.",15,grey),12);
  TextView err=text(b.error,13,grey);err.setMaxLines(3);add(l,err,10);
  add(l,btn("Réessayer",true,()->loadTab(b,b.url)),24);add(l,btn("Ouvrir dans un autre navigateur",false,()->external(b.url)),8);add(l,btn("Accueil web",false,this::homePage),8);return scroll;
 }
 void demo(){
  focusMode=false;
  if(active)finishScan("Nouvelle page");
  if(tab!=1)show(1);
  if(!demoPage()&&(!current().home||BrowserInput.safeHttps(current().url))){
   if(tabs.size()>=8){note("Ferme un onglet pour lancer la démo.");return;}
   addTab();
  }
  BrowserTab b=current();message="";b.home=false;b.error="";b.loaded=false;b.busy=true;b.url="https://demo.invalid/";b.title="Démonstration";syncPage(b);refreshBrowser();
  StringBuilder html=new StringBuilder("<meta name='viewport' content='width=device-width, initial-scale=1'><title>Démonstration</title><style>body{background:"+(light?"#f4f7fb;color:#142335":"#0c111a;color:#edf4fa")+";font:16px sans-serif;margin:20px}p{border-radius:16px;background:"+(light?"white":"#19222f")+";padding:14px;margin:9px 0;line-height:1.55}small{color:"+(light?"#006f73":"#54e2d9")+";font-size:14px}</style><body><h2>Annuaire fictif</h2>Appuie sur « Extraire » pour faire un essai. Rien ne sera enregistré.");
  for(int i=1;i<=20;i++)html.append("<p>Studio "+i+"<br><small>studio"+i+"@example.org</small></p>");
  b.view.loadDataWithBaseURL(b.url,html+"</body>","text/html","UTF-8",b.url);
 }
 void controls(){
  if(tab!=1||tools==null||status==null)return;tools.removeAllViews();
  if(current().home){status.setText("");chrome();return;}
  if(!active){
   status.setText(message);status.setClickable(false);
   if(!message.isEmpty()&&!demoPage()){status.setOnClickListener(v->show(2));status.setClickable(true);}
   fixed(tools,icon("arrow-left","Page précédente",this::backPage),48,48);
   ImageButton next=icon("arrow-right","Page suivante",()->web.goForward());next.setEnabled(web.canGoForward());next.setAlpha(next.isEnabled()?1f:.38f);fixed(tools,next,48,48);
   fixed(tools,icon("refresh-cw","Actualiser",()->{if(demoPage())demo();else reloadPage();}),48,48);
   TextView launch=btn("Extraire",true,this::start);launch.setContentDescription("Extraire les e-mails");launch.setMinHeight(dp(44));
   if(getResources().getConfiguration().screenWidthDp>=360){
    LinearLayout group=line(true);group.setGravity(Gravity.CENTER);style(group,cyan);
    fixed(group,glyph("scan",light?Color.WHITE:bg),20,20);launch.setBackground(null);launch.setForeground(null);launch.setClickable(false);launch.setFocusable(false);
    launch.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);group.setContentDescription("Extraire les e-mails");group.addView(launch);touch(group,this::start);group.setEnabled(ready&&!loading);group.setAlpha(group.isEnabled()?1f:.44f);put(tools,group,-2,1);
   }else{launch.setEnabled(ready&&!loading);launch.setAlpha(launch.isEnabled()?1f:.45f);put(tools,launch,-2,1);}
  }else{
   status.setClickable(false);status.setText((paused?"En pause":site.equals("demo.invalid")?"Démo":"En cours")+"  ·  "+added+(added==1?" trouvé":" trouvés")+(site.equals("demo.invalid")?"":"  ·  "+dupes+(dupes==1?" doublon":" doublons")));
   TextView resume=btn(paused?"Reprendre":"Pause",true,()->{if(paused){paused=false;controls();scan(++epoch);}else pauseScan();});put(tools,resume,-2,1);
   put(tools,btn("Arrêter",false,()->finishScan("Arrêt manuel")),-2,1);
  }
  chrome();
 }
 void start(){
  if(!ready||loading||current().home||web.getUrl()==null){note("Attends le chargement de la page.");return;}
  String url=web.getUrl();
  boolean demo=demoPage();
  new AlertDialog.Builder(this).setTitle(demo?"Lancer la démonstration ?":"Collecter sur "+host(url)+" ?")
   .setMessage(demo?"Les adresses fictives seront comptées sans être ajoutées aux contacts.":"La page défilera pour relever les adresses affichées et les liens de contact, sans ouvrir les profils individuels. Lance la collecte uniquement si tu y es autorisé.")
   .setNegativeButton("Annuler",null).setPositiveButton("Lancer",(d,i)->{
    if(!url.equals(web.getUrl())||active||tab!=1||!ready)return;
    site=Uri.parse(url).getHost();if(site==null)return;
    seen.clear();round=added=dupes=idle=0;last="";active=true;paused=false;controls();scan(++epoch);
   }).show();
 }
 void pauseScan(){if(active&&!paused){paused=true;epoch++;controls();}}
 void finishScan(String reason){
  if(!active)return;
  active=paused=false;epoch++;
  if(site.equals("demo.invalid")){
   message="Démo · "+added+" sur 20 détectés · aucun ajout";
  }else{
   prefs.edit().putInt("runs",prefs.getInt("runs",0)+1).apply();
   ContentValues row=new ContentValues();row.put("site",site);row.put("added",added);row.put("dupes",dupes);row.put("finished",System.currentTimeMillis());row.put("reason",reason);
   db.insert("runs",null,row);
   db.execSQL("DELETE FROM runs WHERE rowid NOT IN (SELECT rowid FROM runs ORDER BY finished DESC LIMIT 50)");
   message=reason+"  ·  +"+added+(added==1?" contact":" contacts")+"  ·  "+dupes+(dupes==1?" doublon":" doublons");
  }
  controls();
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
         if(source.equals("demo.invalid")){added++;continue;}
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
 @Override protected void onActivityResult(int r,int result,Intent data){
  super.onActivityResult(r,result,data);
  if(r==AppUpdater.INSTALL_PERMISSION){updater.permissionResult();return;}
  if(r==23){if(result==RESULT_OK&&data!=null){ArrayList<String> a=data.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS);if(a!=null&&!a.isEmpty())go(a.get(0));}return;}
  if(r==7||r==8)contactsScreen.onResult(r,result,data);
 }
 void clearSessions(){
  if(active)finishScan("Déconnexion");
  for(BrowserTab b:tabs){b.home=true;b.view.stopLoading();b.view.clearCache(true);b.view.clearHistory();detach(b.view);b.view.destroy();}
  tabs.clear();tabs.add(newTab());setSelected(0);persistTabs();
  WebStorage.getInstance().deleteAllData();
  android.webkit.CookieManager.getInstance().removeAllCookies(removed->{android.webkit.CookieManager.getInstance().flush();if(!isDestroyed())note("Sessions web effacées");});
 }
 @Override protected void onResume(){super.onResume();if(updater!=null)updater.resumed();}
 @Override public void onBackPressed(){
  if(tab==1&&focusMode){focusMode=false;chrome();return;}
  if(tab==2&&contactsScreen.back())return;
  if(tab==1&&address!=null&&address.hasFocus()){hideKeyboard();return;}
  if(tab==1&&!current().home){backPage();}else if(tab!=1){show(1);}else super.onBackPressed();
 }
 @Override protected void onPause(){if(updater!=null)updater.paused();pauseScan();persistTabs();android.webkit.CookieManager.getInstance().flush();super.onPause();}
 @Override protected void onDestroy(){contactsScreen.leave();updater.unbind();updater.destroy();epoch++;worker.shutdown();for(BrowserTab b:tabs){detach(b.view);b.view.destroy();}super.onDestroy();}
}
