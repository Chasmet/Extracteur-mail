package com.sync30.extracteurmail;

import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.database.sqlite.SQLiteException;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

/** Local history of completed collection sessions. Erasing this journal never changes contacts. */
final class RunsScreen {
    private static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;
    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    private final Main h;
    private final NumberFormat numbers = NumberFormat.getIntegerInstance(Locale.FRANCE);
    private final SimpleDateFormat date = new SimpleDateFormat("d MMM yyyy 'à' HH:mm", Locale.FRANCE);
    private final LinearLayout page;
    private final ScrollView scroll;
    private boolean deleting;

    static void render(Main h) { new RunsScreen(h).open(); }

    private RunsScreen(Main host) {
        h=host;
        scroll=new ScrollView(h);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setFillViewport(true);
        page=h.line(false);
        page.setGravity(Gravity.TOP);
        page.setPadding(dp(20),dp(14),dp(20),dp(26));
        scroll.addView(page,new ScrollView.LayoutParams(MATCH,WRAP));
    }

    private static final class Run {
        final String site,reason,batch;
        final int added,dupes;
        final long finished;
        Run(Cursor c){
            site=c.getString(0); added=c.getInt(1); dupes=c.getInt(2);
            finished=c.getLong(3); reason=c.getString(4); batch=c.getString(5);
        }
    }

    private int dp(int value){return h.dp(value);}
    private String num(int n){return numbers.format(n);}
    private String added(int n){return num(n)+(n==1?" nouveau contact":" nouveaux contacts");}
    private String duplicates(int n){return num(n)+(n==1?" doublon":" doublons");}
    private boolean visible(){return !h.isDestroyed()&&!h.isFinishing()&&scroll.getParent()==h.body;}
    private TextView text(String s,int sp,int color,boolean bold){
        TextView t=h.label(s,sp,color);
        t.setPadding(0,0,0,0);
        t.setTypeface(Typeface.DEFAULT,bold?Typeface.BOLD:Typeface.NORMAL);
        t.setIncludeFontPadding(true);
        return t;
    }
    private void add(LinearLayout parent,View item,int top){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(MATCH,WRAP);
        lp.topMargin=dp(top);
        parent.addView(item,lp);
    }
    private void flex(LinearLayout row,View item,int before,int after){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,WRAP,1);
        lp.setMarginStart(dp(before)); lp.setMarginEnd(dp(after));
        row.addView(item,lp);
    }
    private ImageView image(String key,int color){
        ImageView v=new ImageView(h);
        v.setImageDrawable(Icons.get(key,color));
        v.setScaleType(ImageView.ScaleType.FIT_CENTER);
        v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return v;
    }
    private void clickable(View v,String hint,Runnable action){
        v.setContentDescription(hint);
        v.setFocusable(true);
        v.setOnClickListener(x->action.run());
        GradientDrawable mask=new GradientDrawable();mask.setColor(Color.WHITE);
        mask.setCornerRadius(dp(14));
        v.setForeground(new RippleDrawable(ColorStateList.valueOf(0x24a4e8f4),null,mask));
    }
    private void open(){
        h.body.addView(scroll,new LinearLayout.LayoutParams(MATCH,0,1));
        TextView header=text("Collectes",25,h.white,true);
        header.setAccessibilityHeading(true);
        add(page,header,0);
        load();
    }
    private void load(){
        h.worker.execute(()->{
            try{
                int total=h.count();
                int sessions=h.prefs.getInt("runs",0);
                ArrayList<Run> rows=new ArrayList<>();
                try(Cursor c=h.db.rawQuery("SELECT site, added, dupes, finished, reason, batch FROM runs ORDER BY finished DESC,rowid DESC LIMIT 50",null)){
                    while(c.moveToNext())rows.add(new Run(c));
                }
                h.runOnUiThread(()->{
                    if(!visible())return;
                    page.removeViews(1,page.getChildCount()-1);
                    summary(total,sessions);
                    if(h.active)paused();
                    else add(page,h.btn("Ouvrir le navigateur",true,()->h.show(1)),12);
                    if(rows.isEmpty())empty();else history(rows);
                });
            }catch(SQLiteException error){
                h.runOnUiThread(()->{
                    if(!visible())return;
                    page.removeViews(1,page.getChildCount()-1);
                    add(page,text("Impossible de charger le journal des collectes.",15,h.grey,false),20);
                    add(page,h.btn("Réessayer",false,this::load),12);
                });
            }
        });
    }
    private LinearLayout metric(int n,String caption,String key){
        LinearLayout block=h.line(false);
        block.setGravity(Gravity.START|Gravity.TOP);
        block.setPadding(dp(4),dp(2),dp(4),dp(2));
        h.fixed(block,image(key,0xff85f5ec),22,22);
        TextView t=text(num(n),32,0xffffffff,true);
        t.setMaxLines(1);
        t.setAutoSizeTextTypeUniformWithConfiguration(14,32,1,TypedValue.COMPLEX_UNIT_SP);
        add(block,t,5);
        add(block,text(caption,14,0xffcae8ee,false),0);
        return block;
    }
    private void summary(int total,int sessions){
        LinearLayout card=h.line(false);
        card.setPadding(dp(16),dp(17),dp(16),dp(4));
        GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xff085d66,0xff103b53,0xff142644});
        g.setCornerRadius(dp(22));
        g.setStroke(dp(1),0x38aff5f1);card.setBackground(g);
        LinearLayout metrics=h.line(true);
        metrics.setGravity(Gravity.TOP);
        flex(metrics,metric(total,total==1?"Contact":"Contacts","users"),0,6);
        View divider=new View(h);
        divider.setBackgroundColor(0x35ccf6ff);
        LinearLayout.LayoutParams split=new LinearLayout.LayoutParams(dp(1),MATCH);
        split.setMargins(0,dp(5),0,dp(5));metrics.addView(divider,split);
        flex(metrics,metric(sessions,sessions==1?"Collecte":"Collectes","scan"),12,0);
        add(card,metrics,0);
        View line=new View(h);line.setBackgroundColor(0x35ccf6ff);
        LinearLayout.LayoutParams bar=new LinearLayout.LayoutParams(MATCH,dp(1));bar.topMargin=dp(14);card.addView(line,bar);
        LinearLayout link=h.line(true);link.setMinimumHeight(dp(48));link.setPadding(dp(4),0,dp(4),0);
        flex(link,text("Voir les contacts",14,0xffa0fff2,true),0,6);
        h.fixed(link,image("arrow-right",0xffa0fff2),19,19);
        clickable(link,"Voir les contacts",()->h.show(2));
        add(card,link,0);add(page,card,16);
    }
    private void paused(){
        LinearLayout box=h.line(false);
        h.style(box,h.card);box.setPadding(dp(16),dp(16),dp(16),dp(16));
        LinearLayout line=h.line(true);
        h.fixed(line,image("pause",h.cyan),18,18);
        flex(line,text("Collecte en pause",16,h.white,true),9,0);
        add(box,line,0);
        TextView host=text(h.site,14,h.grey,false);
        host.setSingleLine(true);host.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        add(box,host,8);
        add(box,text(added(h.added),14,h.grey,false),2);
        add(box,h.btn("Revenir au navigateur",true,()->h.show(1)),13);
        add(page,box,13);
    }
    private void empty(){
        LinearLayout panel=h.line(false);panel.setGravity(Gravity.CENTER_HORIZONTAL);
        panel.setPadding(dp(8),dp(23),dp(8),dp(12));
        ImageView badge=image("history",h.cyan);h.style(badge,h.tint);
        badge.setPadding(dp(14),dp(14),dp(14),dp(14));
        h.fixed(panel,badge,56,56);
        TextView title=text("Aucune collecte enregistrée",17,h.white,true);
        title.setGravity(Gravity.CENTER);add(panel,title,12);
        String msg=h.active?"La collecte apparaîtra ici une fois terminée.":
                "Ouvre une page autorisée, puis touche « Extraire ». Le journal affichera le site et le nombre de nouveaux contacts.";
        TextView desc=text(msg,14,h.grey,false);desc.setGravity(Gravity.CENTER);
        desc.setLineSpacing(dp(2),1);add(panel,desc,6);
        if(!h.active)ProfileDirectory.addShortcut(h,panel);
        add(page,panel,8);
    }
    private void history(ArrayList<Run> rows){
        LinearLayout heading=h.line(true);
        TextView title=text("Historique récent",18,h.white,true);
        title.setAccessibilityHeading(true);
        flex(heading,title,0,4);
        ImageButton clear=h.icon("trash","Effacer le journal des collectes",this::confirm);
        clear.setColorFilter(h.grey);h.fixed(heading,clear,48,48);
        add(page,heading,15);
        LinearLayout panel=h.line(false);
        h.style(panel,h.card);
        for(int i=0;i<rows.size();i++){
            Run r=rows.get(i);
            if(i!=0){
                View divider=new View(h);divider.setBackgroundColor(h.muted);
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(MATCH,dp(1));
                lp.setMarginStart(dp(15));lp.setMarginEnd(dp(15));panel.addView(divider,lp);
            }
            LinearLayout row=h.line(true);
            row.setPadding(dp(14),dp(14),dp(12),dp(14));
            LinearLayout words=h.line(false);
            String host=TextUtils.isEmpty(r.site)?"Page web":r.site;
            TextView domain=text(host,15,h.white,true);
            domain.setSingleLine(true);domain.setEllipsize(TextUtils.TruncateAt.MIDDLE);
            add(words,domain,0);
            String when=date.format(new Date(r.finished));
            add(words,text(when,12,h.grey,false),3);
            String status=TextUtils.isEmpty(r.reason)?"Terminée":r.reason;
            if(r.dupes>0)status+=" · "+duplicates(r.dupes);
            add(words,text(status,12,h.grey,false),3);
            flex(row,words,0,8);
            TextView value=text("+"+num(r.added),16,r.added>0?h.cyan:h.grey,true);
            value.setGravity(Gravity.CENTER);value.setPadding(dp(8),dp(5),dp(8),dp(5));
            if(r.added>0)h.style(value,h.tint);
            value.setContentDescription(added(r.added));row.addView(value,new LinearLayout.LayoutParams(WRAP,WRAP));
            if(r.added>0&&!TextUtils.isEmpty(r.batch)){
                TextView open=text("Voir les ajouts",14,h.cyan,true);
                add(words,open,6);
                h.fixed(row,image("chevron-right",h.cyan),19,19);
                clickable(row,"Voir les ajouts · "+host+" · "+when+" · "+added(r.added),
                    ()->h.contactsScreen.openBatch(r.batch,host));
            }
            add(panel,row,0);
        }
        add(page,panel,3);
    }
    private void confirm(){
        if(deleting)return;
        AlertDialog dialog=new AlertDialog.Builder(h).setTitle("Effacer le journal des collectes ?")
            .setMessage("Tout l’historique des collectes sera supprimé. Tes contacts et tes compteurs seront conservés.")
            .setNegativeButton("Annuler",null)
            .setPositiveButton("Effacer",(d,i)->clear()).show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(h.danger);
    }
    private void clear(){
        if(deleting)return;
        deleting=true;
        h.worker.execute(()->{
            try{
                h.db.delete("runs",null,null);
                h.runOnUiThread(()->{
                    deleting=false;if(!visible())return;
                    if(!h.active){h.message="";h.batch="";}scroll.scrollTo(0,0);load();h.note("Journal effacé");
                });
            }catch(SQLiteException e){
                h.runOnUiThread(()->{deleting=false;if(visible())h.note("Impossible d’effacer le journal.");});
            }
        });
    }
}
