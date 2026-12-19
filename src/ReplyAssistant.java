package com.sync30.extracteurmail;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;
import android.text.InputFilter;
import android.view.View;
import android.view.WindowManager;
import android.widget.*;
import java.text.DateFormat;
import java.util.Date;

/** Local writing aid; actual reading and sending remain manual in the browser. */
final class ReplyAssistant {
    private static final int SLOTS=5;
    final Main h;
    ReplyAssistant(Main h){
        this.h=h;
        h.db.execSQL("CREATE TABLE IF NOT EXISTS reply_history(handle TEXT PRIMARY KEY, state TEXT NOT NULL, finished INTEGER NOT NULL)");
    }
    private String pending(){return h.prefs.getString("reply_pending","");}
    private String state(String handle){
        if(handle.isEmpty())return "";
        try(Cursor c=h.db.rawQuery("SELECT state FROM reply_history WHERE handle=?",new String[]{handle})){
            return c.moveToFirst()?c.getString(0):"";
        }
    }
    private void record(String handle,String state){
        if(ReplyPolicy.handle(handle).isEmpty())return;
        ContentValues v=new ContentValues();
        v.put("handle",handle);v.put("state",state);v.put("finished",System.currentTimeMillis());
        h.db.insertWithOnConflict("reply_history",null,v,SQLiteDatabase.CONFLICT_REPLACE);
    }
    private void clearPending(){h.prefs.edit().remove("reply_pending").apply();}
    private int count(){return (int)DatabaseUtils.queryNumEntries(h.db,"reply_history","state='sent'",null);}
    private String template(int n){return h.prefs.getString("reply_template_"+n,"");}
    private void save(int n,String text){h.prefs.edit().putString("reply_template_"+n,text).putInt("reply_slot",n).apply();}
    private EditText field(String hint,int lines,int limit){
        EditText e=new EditText(h);
        e.setHint(hint);e.setContentDescription(hint);e.setHintTextColor(h.grey);e.setTextColor(h.white);e.setTextSize(15);
        e.setGravity(android.view.Gravity.TOP);e.setMinLines(lines);
        e.setInputType(android.text.InputType.TYPE_CLASS_TEXT|(lines>1?android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE:android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS));
        if(lines==1)e.setSingleLine(true);else e.setMaxLines(5);
        e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(limit)});
        e.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        e.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        h.stroke(e,h.bg,h.muted,12);h.pad(e,12,10);
        return e;
    }
    void open(){
        // Store an explicitly visited post's author only. No script is executed on the site.
        String url=h.tabs.isEmpty()?"":h.current().url;
        String detected=h.current().home?"":ReplyPolicy.author(url);
        Main.Sheet sheet=h.new Sheet("Réponses préparées");
        h.add(sheet.box,h.label(count()+" personne(s) déjà marquée(s) comme répondues",13,h.grey),0);
        h.add(sheet.box,h.btn("Historique des réponses",false,()->{sheet.dialog.dismiss();history();}),3);
        String p=pending();
        if(!p.isEmpty()){
            h.add(sheet.box,h.label("Réponse préparée pour @"+p,17,h.cyan),12);
            h.add(sheet.box,h.label("Si tu as vérifié la publication dans X, marque-la comme publiée. Sinon, abandonne cette préparation.",14,h.grey),2);
            h.add(sheet.box,h.btn("Marquer comme publiée",true,()->{
                if(p.equals(pending())){
                    if(state(p).isEmpty())record(p,"sent");
                    clearPending();sheet.dialog.dismiss();h.note("@"+p+" mémorisé · tu peux passer à une autre personne");
                }
            }),8);
            h.add(sheet.box,h.btn("Abandonner la préparation",false,()->{
                if(p.equals(pending()))clearPending();sheet.dialog.dismiss();open();
            }),3);
            // Do not prepare a second reply before the first one has a known result.
            sheet.open();return;
        }
        h.add(sheet.box,h.label("Destinataire X",14,h.grey),8);
        EditText recipient=field("@utilisateur",1,16);recipient.setText(detected.isEmpty()?"":"@"+detected);
        h.add(sheet.box,recipient,2);
        if(detected.isEmpty())h.add(sheet.box,h.label("Ouvre un post ou saisis le compte après avoir lu la discussion.",12,h.grey),1);
        else {recipient.setEnabled(false);recipient.setAlpha(.9f);}
        String[] names=new String[SLOTS];
        for(int i=0;i<SLOTS;i++)names[i]="Modèle "+(i+1)+(template(i).isEmpty()?" · vide":"");
        int[] slot={Math.max(0,Math.min(SLOTS-1,h.prefs.getInt("reply_slot",0)))};
        Spinner spinner=new Spinner(h);
        ArrayAdapter<String> adapter=new ArrayAdapter<>(h,android.R.layout.simple_spinner_dropdown_item,names);
        spinner.setAdapter(adapter);spinner.setSelection(slot[0]);
        h.add(sheet.box,h.label("Message prédéfini",14,h.grey),10);
        h.add(sheet.box,spinner,0);
        EditText message=field("Écris ta réponse à personnaliser",4,2000);
        message.setText(template(slot[0]));h.add(sheet.box,message,2);
        TextView info=h.label("",13,h.grey);h.add(sheet.box,info,3);
        TextView copy=h.btn("Copier et fermer",true,()->{
            String handle=ReplyPolicy.handle(recipient.getText().toString());
            String body=message.getText().toString().trim();
            if(handle.isEmpty()||body.isEmpty()||!state(handle).isEmpty()||!pending().isEmpty())return;
            save(slot[0],message.getText().toString());
            h.prefs.edit().putString("reply_pending",handle).apply();
            ClipboardManager cm=(ClipboardManager)h.getSystemService(Context.CLIPBOARD_SERVICE);
            if(cm==null){clearPending();h.note("Presse-papiers indisponible");return;}
            try{
                cm.setPrimaryClip(ClipData.newPlainText("Réponse préparée",body));
            }catch(RuntimeException e){clearPending();h.note("Impossible de copier");return;}
            sheet.dialog.dismiss();h.note("Réponse copiée · colle et valide dans X");
        });
        Runnable update=()->{
            String handle=ReplyPolicy.handle(recipient.getText().toString()),seen=state(handle);
            boolean valid=!handle.isEmpty()&&seen.isEmpty()&&!message.getText().toString().trim().isEmpty();
            info.setText(handle.isEmpty()?"Saisis un @utilisateur valide":seen.equals("sent")?"Déjà répondu à @"+handle:seen.equals("blocked")?"Ne plus contacter @"+handle:"Relis et personnalise la réponse avant de la publier.");
            info.setTextColor(seen.isEmpty()?h.grey:h.danger);
            copy.setEnabled(valid);copy.setAlpha(valid?1f:.42f);
        };
        h.watch(recipient,update);h.watch(message,update);
        spinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            public void onNothingSelected(android.widget.AdapterView<?> a){}
            public void onItemSelected(android.widget.AdapterView<?> a,View v,int pos,long id){
                if(pos==slot[0])return;
                save(slot[0],message.getText().toString());
                slot[0]=pos;h.prefs.edit().putInt("reply_slot",pos).apply();message.setText(template(pos));update.run();
            }
        });
        h.add(sheet.box,h.btn("Enregistrer le modèle",false,()->{
            save(slot[0],message.getText().toString());h.note("Modèle enregistré");
        }),5);
        h.add(sheet.box,copy,6);
        h.add(sheet.box,h.btn("Ne plus contacter",false,()->{
            String author=ReplyPolicy.handle(recipient.getText().toString());
            if(author.isEmpty()){h.note("Saisis un @utilisateur valide");return;}
            PreferencesScreen.dialog(h).setTitle("Ne plus contacter @"+author+" ?")
                .setMessage("Ce compte sera signalé dans ton historique local.")
                .setNegativeButton("Annuler",null).setPositiveButton("Enregistrer",(d,i)->{record(author,"blocked");update.run();}).show();
        }),3);
        h.add(sheet.box,h.label("L’application ne publie rien à ta place. Après avoir collé, appuie sur Répondre dans X, vérifie le résultat puis reviens ici.",12,h.grey),6);
        update.run();sheet.box.setFocusableInTouchMode(true);sheet.box.requestFocus();
        sheet.dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        sheet.open();
    }
    void history(){
        Main.Sheet sheet=h.new Sheet("Historique des réponses");
        try(Cursor c=h.db.rawQuery("SELECT handle,state,finished FROM reply_history ORDER BY finished DESC",null)){
            if(c.getCount()==0)h.add(sheet.box,h.label("Aucune personne enregistrée",15,h.grey),8);
            while(c.moveToNext()){
                String author=c.getString(0);
                String state=c.getString(1);
                LinearLayout row=h.line(true);
                String when=DateFormat.getDateTimeInstance(DateFormat.SHORT,DateFormat.SHORT).format(new Date(c.getLong(2)));
                h.flex(row,h.linkRow("@"+author,(state.equals("sent")?"Publié · ":"Ne plus contacter · ")+when,state.equals("sent")?"check-circle":"ban"));
                h.fixed(row,h.icon("x","Oublier @"+author,()->{
                    PreferencesScreen.dialog(h).setTitle("Oublier @"+author+" ?").setMessage("Le contrôle de doublon ne s’appliquera plus à cette personne.")
                      .setNegativeButton("Annuler",null).setPositiveButton("Oublier",(d,i)->{h.db.delete("reply_history","handle=?",new String[]{author});sheet.dialog.dismiss();history();}).show();
                }),48,48);
                h.add(sheet.box,row,2);
            }
        }
        h.add(sheet.box,h.btn("Retour aux modèles",true,()->{sheet.dialog.dismiss();open();}),10);
        sheet.open();
    }
}
