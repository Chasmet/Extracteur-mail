package com.sync30.bot;

import android.app.*;
import android.content.*;
import android.content.ClipboardManager;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.text.*;
import android.view.*;
import android.view.inputmethod.*;
import android.webkit.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.text.DateFormat;

public final class MainActivity extends Activity {
    static final int ink=0xff0C111C,white=0xffF3F7FC,grey=0xffACBACF,mint=0xff6FE1CE,panel=0xff182537;
    private ScrollView home;
    private LinearLayout dock,status;
    private EditText address;
    private TextView summary,action,settings,detail;
    private ProgressBar loading;
    private SharedPreferences prefs;
    private AppUpdater updater;
    WebView web;
    History history;
    Mission mission;
    boolean foreground;
    String script;
    private boolean atHome=true;
    private boolean demoPending;

    int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
    void note(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    LinearLayout line(boolean horizontal){
        LinearLayout l=new LinearLayout(this);l.setOrientation(horizontal?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);return l;
    }
    LinearLayout column(){LinearLayout b=line(false);b.setPadding(dp(20),dp(10),dp(20),dp(14));return b;}
    void add(LinearLayout l,View child,int margin){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(margin);l.addView(child,lp);
    }
    void flex(LinearLayout l,View child,float weight){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,weight);lp.setMargins(dp(3),0,dp(3),0);l.addView(child,lp);
    }
    TextView txt(String s,int size,int color){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setLineSpacing(dp(2),1);return t;
    }
    void shape(View v,int c,int radius){
        GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(dp(radius));v.setBackground(g);
    }
    TextView btn(String text,boolean primary,Runnable work){
        TextView t=txt(text,14,primary?ink:white);t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        t.setGravity(Gravity.CENTER);t.setMinHeight(dp(48));t.setPadding(dp(6),dp(8),dp(6),dp(8));shape(t,primary?mint:panel,14);
        t.setFocusable(true);t.setOnClickListener(v->work.run());return t;
    }
    EditText field(String hint,String value,int lines,int max){
        EditText e=new EditText(this);e.setTextSize(15);e.setHint(hint);e.setContentDescription(hint);
        e.setHintTextColor(grey);e.setTextColor(white);e.setMinHeight(dp(48));e.setPadding(dp(12),dp(11),dp(12),dp(11));
        e.setInputType(InputType.TYPE_CLASS_TEXT|(lines>1?InputType.TYPE_TEXT_FLAG_MULTI_LINE:InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS));
        if(lines==1)e.setSingleLine(true);else {e.setMinLines(lines);e.setMaxLines(6);e.setGravity(Gravity.TOP);}
        e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});e.setText(value);shape(e,ink,12);
        if(Build.VERSION.SDK_INT>=26)e.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        return e;
    }
    AlertDialog.Builder dialog(String title,LinearLayout content){
        ScrollView s=new ScrollView(this);s.addView(content);content.setFocusableInTouchMode(true);content.requestFocus();
        return new AlertDialog.Builder(this).setTitle(title).setView(s);
    }
    private String asset(String name){
        try(InputStream in=getAssets().open(name);ByteArrayOutputStream o=new ByteArrayOutputStream()){
            byte[] buf=new byte[4096];int n;while((n=in.read(buf))>0)o.write(buf,0,n);return o.toString("UTF-8");
        }catch(IOException e){throw new IllegalStateException(e);}
    }
    @Override public void onCreate(Bundle b){
        super.onCreate(b);setContentView(R.layout.activity_main);
        prefs=getSharedPreferences("bot",MODE_PRIVATE);history=new History(this);
        web=(WebView)findViewById(R.id.web);home=(ScrollView)findViewById(R.id.home);
        dock=(LinearLayout)findViewById(R.id.dock);status=(LinearLayout)findViewById(R.id.status);
        loading=(ProgressBar)findViewById(R.id.loading);script=asset("navigator.js").trim();
        updater=new AppUpdater(this,prefs);UpdateJob.configure(this,updater.enabled());
        configureBrowser();buildHome();
        Intent incoming=getIntent();
        if(Intent.ACTION_SEND.equals(incoming.getAction())&&"text/plain".equals(incoming.getType())){
            CharSequence shared=incoming.getCharSequenceExtra(Intent.EXTRA_TEXT);
            if(shared!=null)receive(shared.toString());
        }
    }
    private void buildHome(){
        LinearLayout bar=(LinearLayout)findViewById(R.id.bar);
        ImageView logo=new ImageView(this);logo.setImageResource(R.drawable.ic_bot);logo.setPadding(dp(4),dp(4),dp(4),dp(4));
        logo.setOnClickListener(v->goHome());logo.setContentDescription("Accueil");bar.addView(logo,dp(48),dp(48));
        address=field("Adresse du site","",1,8192);shape(address,panel,16);
        address.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);
        address.setImeOptions(EditorInfo.IME_ACTION_GO);getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN|WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);address.setSelectAllOnFocus(true);
        address.setOnEditorActionListener((v,i,e)->{if(i==EditorInfo.IME_ACTION_GO||e!=null&&e.getKeyCode()==KeyEvent.KEYCODE_ENTER&&e.getAction()==KeyEvent.ACTION_DOWN){go();return true;}return false;});
        flex(bar,address,1);bar.addView(btn("Aller",true,this::go),dp(58),dp(48));
        LinearLayout l=(LinearLayout)findViewById(R.id.welcome);
        TextView title=txt("CHK Bot",32,white);title.setTypeface(Typeface.DEFAULT_BOLD);add(l,title,8);
        add(l,txt("Ouvre un site, connecte-toi puis lance ta mission.",16,grey),4);
        LinearLayout card=column();shape(card,0xff133237,22);add(l,card,22);
        add(card,txt("Atelier hors ligne",20,mint),6);
        add(card,txt("Cinq messages, trois auteurs. Observe le bot répondre une seule fois à chacun.",15,white),6);
        add(card,btn("Essayer sur le fil local",true,()->{demoPending=true;browse(Site.DEMO);}),16);
        add(l,txt("Travailler sur une page",18,white),23);
        add(l,btn("Coller un lien ou un texte",false,this::paste),10);
        add(l,btn("Ouvrir X",false,()->browse("https://x.com/")),8);
        add(l,btn("Réponses aux mentions · API X",false,()->new XInbox(this).settings()),8);
        String remembered=prefs.getString("domain","");
        if(!remembered.isEmpty())add(l,btn("Retour à "+remembered,false,()->browse("https://"+remembered+"/")),8);
        detail=txt("Le navigateur garde ta session sur ce téléphone. Tu peux aussi partager un texte ou un lien vers CHK Bot depuis Android.",14,grey);add(l,detail,18);
        summary=txt("",14,white);summary.setPadding(0,dp(9),0,dp(9));summary.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        add(status,summary,0);
        flex(dock,btn("Retour",false,this::onBackPressed),1);
        action=btn("Mission",true,this::missionButton);flex(dock,action,1.22f);
        flex(dock,btn("Journal",false,()->{stop("Journal ouvert.");journal();}),1);
        settings=btn("Réglages",false,()->{stop("Réglages ouverts.");preferences();});flex(dock,settings,1.12f);
    }
    private void configureBrowser(){
        WebSettings w=web.getSettings();w.setJavaScriptEnabled(true);w.setDomStorageEnabled(true);
        w.setAllowFileAccess(false);w.setAllowContentAccess(false);w.setJavaScriptCanOpenWindowsAutomatically(false);
        w.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);w.setSupportMultipleWindows(false);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web,false);
        web.setWebChromeClient(new WebChromeClient(){
            public void onProgressChanged(WebView v,int progress){loading.setVisibility(progress<100&&!atHome?View.VISIBLE:View.GONE);loading.setProgress(progress);}
        });
        web.setWebViewClient(new WebViewClient(){
            public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){
                if(Site.DEMO.equals(r.getUrl().toString())&&r.isForMainFrame())try{
                    return new WebResourceResponse("text/html","UTF-8",getAssets().open("atelier.html"));
                }catch(IOException ignored){}
                if("atelier.invalid".equals(r.getUrl().getHost()))return new WebResourceResponse("text/plain","utf-8",new ByteArrayInputStream(new byte[0]));
                return null;
            }
            public boolean shouldOverrideUrlLoading(WebView v,String url){return Site.host(url).isEmpty();}
            public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return Site.host(r.getUrl().toString()).isEmpty();}
            public void onPageStarted(WebView v,String url,Bitmap icon){
                if(mission!=null&&!mission.expects(url))stop("Changement de page.");if(!atHome)address.setText(url);
                if(Site.DEMO.equals(url))history.resetDemo();
            }
            public void doUpdateVisitedHistory(WebView v,String url,boolean reload){
                if(mission!=null&&!mission.live()&&!mission.expects(url))stop("Changement de page.");
                if(!atHome&&!address.isFocused())address.setText(url);
            }
            public void onPageFinished(WebView v,String url){
                if(atHome||!url.equals(v.getUrl()))return;
                address.setText(url);CookieManager.getInstance().flush();
                if(mission!=null)mission.loaded(url);
                if(Site.DEMO.equals(url)&&demoPending){
                    demoPending=false;
                    web.postDelayed(()->{if(foreground&&!atHome&&Site.DEMO.equals(web.getUrl())&&mission==null)launch(url,"Android","Bonjour {auteur}, merci pour ton retour sur Android !","",true,3,"Moi",false);},650);
                }
            }
        });
    }
    private void go(){browse(address.getText().toString());}
    void browse(String value){
        String url=Site.address(value);
        if(url.isEmpty()){note("Entre une adresse HTTPS valide.");return;}
        stop("Nouvelle navigation.");status.setVisibility(View.GONE);
        if(!Site.DEMO.equals(url)){demoPending=false;prefs.edit().putString("domain",Site.host(url)).apply();}
        ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(address.getWindowToken(),0);
        atHome=false;home.setVisibility(View.GONE);address.clearFocus();web.requestFocus();web.loadUrl(url);
    }
    private void goHome(){
        stop("Retour à l’accueil.");demoPending=false;atHome=true;
        home.setVisibility(View.VISIBLE);loading.setVisibility(View.GONE);status.setVisibility(View.GONE);address.setText("");address.clearFocus();
        if(web.getUrl()!=null){
            detail.setText("Reprendre la page de "+Site.host(web.getUrl()));detail.setTextColor(mint);
            detail.setOnClickListener(v->{atHome=false;home.setVisibility(View.GONE);address.setText(web.getUrl());});
        }
    }
    private void paste(){
        ClipboardManager c=(ClipboardManager)getSystemService(CLIPBOARD_SERVICE);ClipData clip=c.getPrimaryClip();
        if(clip==null||clip.getItemCount()==0||clip.getItemAt(0).getText()==null){note("Aucun texte copié.");return;}
        receive(clip.getItemAt(0).getText().toString());
    }
    private void receive(String data){
        String raw=data.trim();
        if(raw.startsWith("https://")&&!Site.host(raw).isEmpty()){
            new AlertDialog.Builder(this).setTitle("Ouvrir "+Site.host(raw)+" ?").setMessage(raw).setNegativeButton("Annuler",null)
                .setPositiveButton("Ouvrir",(d,i)->browse(raw)).show();
        }else compose(null,raw);
    }
    void copy(String body){
        ((ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Réponse",body));note("Réponse copiée.");
    }
    void showStatus(String s){
        status.setVisibility(View.VISIBLE);summary.setText(s);action.setText(mission==null?"Mission":"Arrêter");shape(action,mission==null?mint:0xffffac91,14);
        summary.setOnClickListener(v->{if(mission==null)status.setVisibility(View.GONE);});
    }
    void stop(String why){if(mission!=null)mission.stop(why);}
    private String read(String name){return prefs.getString(name,"");}
    private void missionButton(){
        if(mission!=null){stop("Arrêt demandé.");return;}
        String page=atHome?"":web.getUrl();
        if(Site.x(page)){
            LinearLayout b=column();String[] target=Site.post(page);
            add(b,txt(target==null?"Ouvre un post individuel pour préparer ta réponse.":"Post de "+target[0],16,white),4);
            add(b,txt("La navigation sur X reste manuelle. Pour les demandes reçues, configure l’API officielle.",14,grey),6);
            AlertDialog d=dialog("Répondre sur X",b).setNegativeButton("Fermer",null).create();
            if(target!=null)add(b,btn("Préparer une réponse",true,()->{d.dismiss();compose(target,"");}),12);
            add(b,btn("Mentions reçues · API X",false,()->{d.dismiss();new XInbox(this).settings();}),6);d.show();
        }else if(Site.host(page).isEmpty()){
            LinearLayout b=column();EditText url=field("https://…",address.getText().toString(),1,8192);
            add(b,txt("Choisis un site et connecte-toi. Relance Mission sur la page qui contient les discussions.",15,grey),4);
            add(b,url,12);dialog("Ouvrir un site",b).setNegativeButton("Annuler",null).setNeutralButton("Texte copié",(d,i)->paste()).setPositiveButton("Ouvrir",(d,i)->browse(url.getText().toString())).show();
        }else configureMission(page);
    }
    private void configureMission(String url){
        LinearLayout b=column();boolean demo=Site.DEMO.equals(url);
        add(b,txt("Quel sujet suivre ?",15,white),3);
        EditText filter=field("Ex. Android, jeux -pub",demo?"Android":read("filter"),2,300);add(b,filter,6);
        EditText model=field("Réponse prédéfinie ou vide pour une suggestion",demo?"Bonjour {auteur} !":read("template"),3,2000);add(b,model,10);
        add(b,txt("Variables : {auteur} et {sujet}. Les exemples personnalisés sont dans Réglages.",13,grey),5);
        EditText self=field("Ton nom affiché à exclure",demo?"Moi":read("self."+Site.host(url)),1,100);add(b,self,10);
        NumberPicker picker=new NumberPicker(this);picker.setMinValue(1);picker.setMaxValue(20);picker.setValue(3);picker.setWrapSelectorWheel(false);
        LinearLayout row=line(true);row.setGravity(Gravity.CENTER_VERTICAL);flex(row,txt("Nombre maximal de réponses",15,white),1);row.addView(picker,dp(80),dp(114));add(b,row,2);
        CheckBox linked=new CheckBox(this);linked.setText("Ouvrir aussi les discussions liées sur ce site (8 au maximum)");if(!demo)add(b,linked,3);
        CheckBox auto=new CheckBox(this);auto.setText("Envoyer sans relire chaque réponse");auto.setChecked(demo);add(b,auto,2);
        CheckBox ok=new CheckBox(this);ok.setText("Ce site autorise cette mission et les destinataires ont demandé une réponse.");ok.setChecked(demo);add(b,ok,3);
        add(b,txt("Laisse la page ouverte. Le bot s’arrête si le site change ou si l’envoi reste incertain.",13,grey),6);
        AlertDialog d=dialog("Mission · "+Site.host(url),b).setPositiveButton("Démarrer",null).setNegativeButton("Annuler",null).create();
        d.show();d.getButton(-1).setOnClickListener(v->{
            String f=filter.getText().toString().trim(),t=model.getText().toString().trim(),s=self.getText().toString().trim();
            if(!ok.isChecked()){note("Vérifie l’autorisation du site et des destinataires.");return;}
            if(auto.isChecked()&&(t.isEmpty()||f.isEmpty()||s.isEmpty())){note("Pour l’envoi automatique, précise le sujet, le texte et ton nom.");return;}
            if(!demo)prefs.edit().putString("filter",f).putString("template",t).putString("self."+Site.host(url),s).apply();
            picker.clearFocus();d.dismiss();launch(url,f,t,read("examples"),auto.isChecked(),picker.getValue(),s,linked.isChecked());
        });
    }
    private void launch(String url,String f,String template,String examples,boolean auto,int max,String self,boolean linked){
        if(!foreground||atHome||mission!=null||!url.equals(web.getUrl())||Site.x(url)||Site.host(url).isEmpty()){note("Vérifie la page ouverte.");return;}
        mission=new Mission(this,url,f,template,examples,auto,max,self,linked);mission.start();
    }
    private void compose(String[] target,String input){
        if(target!=null&&history.known("x.com",target[0],target[1])){note("Cette personne est déjà dans le journal.");journal();return;}
        LinearLayout b=column();String by=target==null?"":target[0];
        EditText source=field("Texte du post à coller",input,3,3000);add(b,source,4);
        EditText result=field("Ta réponse",read("template").replace("{auteur}",by).replace("{sujet}",""),4,2000);
        add(b,btn("Suggérer à partir du texte",false,()->{
            String p=source.getText().toString().trim();if(p.isEmpty()){note("Colle d’abord le texte.");return;}
            result.setText(ReplyEngine.draft("","",by,p,read("examples")));
        }),8);
        add(b,result,9);
        if(target!=null)add(b,txt("Vérifie le destinataire et le texte dans X avant de publier. Ensuite, confirme dans le journal.",14,grey),6);
        AlertDialog d=dialog(target==null?"Réponse à un texte":"Réponse à "+by,b).setNegativeButton("Fermer",null).create();
        add(b,btn("Copier la réponse",target==null,()->copy(result.getText().toString())),6);
        if(target!=null)add(b,btn("Préremplir dans X",true,()->{
            String msg=result.getText().toString().trim();
            if(msg.isEmpty()||msg.length()>280){note("Entre un texte de 1 à 280 caractères.");return;}
            if(!history.reserve("x.com",by,target[1],"À vérifier")){note("Déjà traité.");return;}
            d.dismiss();copy(msg);
            browse("https://x.com/intent/tweet?in_reply_to="+target[1]+"&text="+Uri.encode(msg));
        }),8);
        d.show();
    }
    private void journal(){
        LinearLayout b=column();List<String[]> rows=history.recent();
        add(b,txt(rows.isEmpty()?"Aucune réponse dans le navigateur.":"Les envois incertains restent bloqués pour éviter les doublons.",14,grey),2);
        AlertDialog d=dialog("Journal du navigateur",b).setNegativeButton("Fermer",null).create();
        for(String[] r:rows){
            String date=DateFormat.getDateTimeInstance(DateFormat.SHORT,DateFormat.SHORT).format(new Date(Long.parseLong(r[3])));
            add(b,btn(r[1]+"  ·  "+r[0]+"\n"+r[2]+"  ·  "+date,false,()->{
                AlertDialog.Builder ask=new AlertDialog.Builder(this).setTitle(r[1]).setMessage("Oublier cette entrée autorisera une nouvelle réponse à cette personne. Vérifie le site d’abord.")
                    .setNegativeButton("Annuler",null).setNeutralButton("Oublier",(di,i)->{history.remove(r[0],r[1]);d.dismiss();journal();});
                if(r[2].equals("À vérifier"))ask.setPositiveButton("J’ai vérifié l’envoi",(di,i)->{history.mark(r[0],r[1],"Confirmé par toi");d.dismiss();journal();});ask.show();
            }),8);
        }d.show();
    }
    private void preferences(){
        LinearLayout b=column();
        add(b,txt("Modèle de réponse",17,mint),5);
        EditText template=field("Bonjour {auteur}, …",read("template"),3,2000);add(b,template,6);
        add(b,txt("Exemples pour le moteur local",16,white),15);
        add(b,txt("Une paire par ligne. Le modèle a priorité sur les exemples.",14,grey),4);
        EditText examples=field("Comment installer le jeu ? => Ouvre le Play Store.",read("examples"),4,8000);add(b,examples,8);
        add(b,btn("Enregistrer mes réponses",true,()->{prefs.edit().putString("template",template.getText().toString()).putString("examples",examples.getText().toString()).apply();note("Réponses enregistrées.");}),8);
        add(b,btn("Mentions reçues · API X",false,()->new XInbox(this).settings()),8);
        updater.bind(b);AlertDialog dialog=dialog("Réglages",b).setNegativeButton("Fermer",null).create();
        dialog.setOnDismissListener(d->updater.unbind());dialog.show();
    }
    @Override public void onBackPressed(){
        if(mission!=null){stop("Arrêt demandé.");return;}
        if(!atHome&&web.canGoBack()){web.goBack();return;}
        if(!atHome)goHome();else super.onBackPressed();
    }
    @Override protected void onResume(){super.onResume();foreground=true;web.onResume();updater.resumed();}
    @Override protected void onPause(){foreground=false;demoPending=false;stop("Application en pause.");updater.paused();web.onPause();super.onPause();}
    @Override protected void onDestroy(){updater.destroy();history.close();web.destroy();super.onDestroy();}
}
