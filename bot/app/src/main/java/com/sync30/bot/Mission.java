package com.sync30.bot;

import android.app.AlertDialog;
import android.os.*;
import android.widget.*;
import org.json.*;
import java.util.*;

/** One foreground operation, tied to the exact document and the user's chosen site. */
final class Mission {
    private final MainActivity a;
    private final Handler h=new Handler(Looper.getMainLooper());
    private String url;
    private final String origin,domain,filter,template,examples,self;
    private final boolean automatic,explore;
    private final Set<String> visited=new HashSet<>();
    private boolean loading;
    private int scrollY;
    private final Runnable deadline=()->stop("La discussion n’a pas fini de charger.");
    private final int limit;
    private final Set<String> seen=new HashSet<>(),ownTexts=new HashSet<>();
    private boolean done,uncertain;
    private int steps,stalls,read,dupes,sent;
    private String author,id,text,post;
    private AlertDialog choice;
    private long ticket;
    interface Callback {void run(JSONObject j);}
    Mission(MainActivity a,String url,String filter,String template,String examples,boolean automatic,int limit,String self,boolean explore){
        this.a=a;this.url=url;this.origin=url;this.explore=explore;domain=Site.host(url);this.filter=filter;this.template=template;this.examples=examples;
        this.automatic=automatic;this.limit=limit;this.self=self;
    }
    // A navigation is allowed only if we explicitly requested the exact URL.
    private void go(String next){
        if(!live()||uncertain){stop("Changement de page.");return;}
        if(origin.equals(url))scrollY=a.web.getScrollY();
        stalls=0;ticket++;loading=true;url=next;
        a.showStatus(origin.equals(next)?"Retour au fil…":"Lecture de la discussion…");
        h.postDelayed(deadline,20000);
        a.web.loadUrl(next);
    }
    boolean expects(String next){return loading&&url.equals(next)&&!done&&a.foreground;}
    void loaded(String next){
        if(!expects(next)||!live())return;
        h.removeCallbacks(deadline);loading=false;
        later(()->{if(origin.equals(next))a.web.scrollTo(0,scrollY);later(this::scan,500);},850);
    }
    void start(){a.showStatus("Lecture de la page…");later(this::scan,300);}
    boolean live(){return !done&&a.mission==this&&a.foreground&&!a.isFinishing()&&url.equals(a.web.getUrl());}
    void stop(String why){
        if(done)return;
        done=true;h.removeCallbacksAndMessages(null);if(choice!=null)choice.dismiss();
        if(a.mission==this)a.mission=null;
        a.showStatus((uncertain?"Envoi incertain. Vérifie le fil avant de réessayer. ": "")+why+"\n"+read+" lus   ·   "+sent+" confirmés   ·   "+dupes+" doublons évités");
    }
    void later(Runnable r,int ms){h.postDelayed(()->{if(live())r.run();else stop("Page ou application quittée.");},ms);}
    void command(String op,Callback cb){
        if(!live()){stop("Navigation interrompue.");return;}
        JSONObject q=new JSONObject();
        try{
            q.put("url",url).put("op",op);
            if(!op.equals("scan")&&!op.equals("scroll"))q.put("id",id);
            if(op.equals("fill")||op.equals("send")||op.equals("verify"))q.put("text",text);
        }catch(JSONException bad){stop("Commande invalide.");return;}
        long n=++ticket;
        Runnable timeout=()->{if(ticket==n)stop("Le site ne répond plus.");};
        h.postDelayed(timeout,12000);
        a.web.evaluateJavascript(a.script+"("+q.toString().replace("\u2028","\\u2028").replace("\u2029","\\u2029")+")",raw->{
            h.removeCallbacks(timeout);
            if(n!=ticket||done)return;
            if(!live()){stop("Page modifiée.");return;}
            try{
                JSONObject j=new JSONObject(raw);
                if(!j.optBoolean("ok")&&!(op.equals("fill")&&j.optBoolean("retry"))){stop(j.optString("error","Action refusée."));return;}
                cb.run(j);
            }catch(Exception bad){stop("Résultat illisible. Contrôle le site.");}
        });
    }
    private void scan(){
        if(sent>=limit){stop("Objectif atteint.");return;}
        if(++steps>80){stop("Fin du parcours de cette page.");return;}
        a.showStatus("Lecture du fil   ·   "+read+" lus   ·   "+sent+"/"+limit+" confirmés");
        command("scan",data->{
            JSONArray rows=data.optJSONArray("items");
            if(rows==null){stop("Aucune publication reconnue.");return;}
            for(int i=0;i<rows.length();i++){
                JSONObject p=rows.optJSONObject(i);if(p==null)continue;
                String key=p.optString("id"),body=p.optString("text").trim(),by=p.optString("author").trim();
                if(key.isEmpty()||!seen.add(key))continue;
                read++;
                if(by.isEmpty()||by.length()>100||body.isEmpty()||ownTexts.contains(body)||Site.key(domain,by).equals(Site.key(domain,self)))continue;
                if(a.history.known(domain,by,key)){dupes++;continue;}
                if(!ReplyEngine.matches(filter,body))continue;
                String link=p.optString("url");
                if(explore&&origin.equals(url)&&visited.size()<8&&Site.discussion(origin,link)&&visited.add(link)){
                    // Evaluate the full post again in its own document before acting.
                    seen.remove(key);read--;go(link);return;
                }
                String msg=ReplyEngine.draft(filter,template,by,body,examples).trim();
                if(msg.isEmpty()||msg.length()>2000)continue;
                author=by;id=key;post=body;text=msg;stalls=0;
                if(automatic)open();else review(p.optString("url"));return;
            }
            command("scroll",result->{
                if(result.optBoolean("moved"))stalls=0;else stalls++;
                if(stalls>2&&!url.equals(origin)){go(origin);return;}
                if(stalls>2)stop(read==0?"Aucun article reconnu. Essaie le texte copié.":"Fin du fil ou aucun autre résultat.");
                else later(this::scan,stalls>0?1400:800);
            });
        });
    }
    void review(String link){
        LinearLayout box=a.column();a.add(box,a.txt(post,15,a.white),0);
        EditText msg=a.field("Ta réponse",text,4,2000);a.add(box,msg,14);
        if(Site.discussion(url,link))a.add(box,a.btn("Ouvrir la discussion",false,()->{stop("Discussion ouverte.");a.browse(link);}),6);
        a.add(box,a.btn("Ignorer cet auteur",false,()->{
            a.history.reserve(domain,author,id,"Ignoré");choice.dismiss();later(this::scan,250);
        }),4);
        choice=a.dialog("Répondre à "+author,box).setNegativeButton("Arrêter",(d,w)->stop("Arrêt demandé."))
            .setNeutralButton("Passer",(d,w)->later(this::scan,250)).setPositiveButton("Envoyer",(d,w)->{
                text=msg.getText().toString().trim();if(text.isEmpty()){stop("Réponse vide.");return;}open();
            }).setOnCancelListener(d->stop("Arrêt demandé.")).show();
    }
    private void open(){
        a.showStatus("Ouverture de la réponse à "+author+"   ·   "+sent+"/"+limit);
        command("open",j->later(()->fill(0),550));
    }
    private void fill(int n){
        command("fill",j->{
            if(!j.optBoolean("ok")){
                if(n<5)later(()->fill(n+1),500);else stop("Éditeur indisponible.");return;
            }
            a.showStatus("Réponse préparée pour "+author+"   ·   "+sent+"/"+limit);
            later(this::send,automatic?1700:550);
        });
    }
    private void send(){
        // Persist before the click. A timeout, process death or navigation cannot repeat the action.
        if(!a.history.reserve(domain,author,id,"À vérifier")){stop("Doublon ou historique inaccessible.");return;}
        uncertain=true;
        a.showStatus("Vérification de la réponse à "+author+"…");
        command("send",j->later(()->verify(0),700));
    }
    private void verify(int n){
        command("verify",j->{
            if(j.optBoolean("confirmed")){
                a.history.mark(domain,author,"Confirmé sur la page");uncertain=false;sent++;ownTexts.add(text);
                a.showStatus("Réponse visible pour "+author+"   ·   "+sent+"/"+limit);
                later(this::scan,1700);
            }else if(n<9)later(()->verify(n+1),1000);
            else stop("Aucun nouvel essai automatique.");
        });
    }
}
