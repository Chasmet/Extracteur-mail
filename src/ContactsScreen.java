package com.sync30.extracteurmail;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.database.sqlite.SQLiteStatement;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.io.*;
import java.util.*;

/** Écran local. Les lectures SQL et les écritures de fichiers restent hors du fil UI. */
final class ContactsScreen {
    private static final int CSV=7, TXT=8;
    private static final int WRAP=ViewGroup.LayoutParams.WRAP_CONTENT;
    private final Main h;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final Set<String> selected=new HashSet<>();
    private final Runnable searchTask=()->requestRows(false);
    private final String[] orders={"Plus récents","Plus anciens","Adresse A–Z"};
    private final String[] orderSql={"rowid DESC","rowid ASC","mail COLLATE NOCASE ASC"};
    private boolean attached, querying, writing;
    private volatile long generation;
    private String query="", source="";
    private int sort=0, total, done, goal;
    private List<Row> rows=Collections.emptyList(), pendingExport;
    private List<String> sources=Collections.emptyList();
    private LinearLayout header, filters;
    private TextView title, export, domain, order, summary, progressText, selectAll, copyAll, deleteAll;
    private ProgressBar progress;
    private ImageButton clear, menu, closeSelection, addContact;
    private String batch="", batchLabel="";
    private LinearLayout batchBar;

    void openBatch(String token, String label){
        if(token==null||token.isEmpty())return;
        batch=token;batchLabel=label;query=source="";sort=0;
        h.show(2);
    }
    private void addContacts(){
        if(!attached||writing||querying)return;
        h.hideKeyboard();
        ContactImport.open(h,()->{
            if(!alive())return;
            batch=batchLabel=query=source="";sort=0;
            if(attached)h.show(2);
        });
    }
    private EditText search;
    private ListView list;
    private FrameLayout content;
    private RowAdapter adapter;
    private View placeholder;
    private String operation="";
    private static final class Row {
        final String mail,source;
        Row(String mail,String source){this.mail=mail;this.source=source;}
    }
    ContactsScreen(Main h){this.h=h;}
    private int dp(int n){return h.dp(n);}
    private static String number(int n){return java.text.NumberFormat.getIntegerInstance(Locale.FRANCE).format(n);}
    private static String countLabel(int n){return number(n)+(n==1?" contact":" contacts");}
    private static String selectionLabel(int n){return number(n)+(n==1?" sélectionné":" sélectionnés");}
    private boolean alive(){return !h.isDestroyed()&&!h.isFinishing();}
    private LinearLayout.LayoutParams stretch(){return new LinearLayout.LayoutParams(0,WRAP,1);}
    private TextView text(String s,int sp,int color){
        TextView t=h.label(s,sp,color);t.setPadding(0,0,0,0);t.setGravity(Gravity.CENTER_VERTICAL);
        return t;
    }
    private void trim(TextView t){t.setSingleLine(true);t.setEllipsize(TextUtils.TruncateAt.END);}
    private ImageButton icon(String name,String hint,Runnable action){
        ImageButton b=h.icon(name,hint,action);
        b.setFocusable(true);b.setContentDescription(hint);return b;
    }
    private void tint(ImageButton b,int color){b.setColorFilter(color);}
    private void enable(View v,boolean yes){v.setEnabled(yes);v.setAlpha(yes?1f:.42f);}
    private void add(LinearLayout parent,View child,int margin){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,WRAP);
        p.setMargins(dp(6),dp(margin),dp(6),0);parent.addView(child,p);
    }

    private TextView bulkButton(String label,String glyph,int color,Runnable action){
        TextView button=h.btn(label,false,action);
        button.setGravity(Gravity.CENTER);
        button.setTextColor(color);
        button.setTextSize(13);
        button.setMaxLines(2);
        button.setAutoSizeTextTypeUniformWithConfiguration(11,13,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        button.setPadding(dp(4),dp(7),dp(4),dp(7));
        h.style(button,h.card);
        setBulkIcon(button,glyph,color);
        return button;
    }
    private void setBulkIcon(TextView button,String name,int color){
        android.graphics.drawable.Drawable icon=Icons.get(name,color);
        icon.setBounds(0,0,dp(18),dp(18));
        button.setCompoundDrawables(null,icon,null,null);
        button.setCompoundDrawablePadding(dp(4));
    }
    private void toggleAll(){
        if(!attached||querying||writing||rows.isEmpty())return;
        h.hideKeyboard();
        if(selected.size()==rows.size())deselect();
        else{
            for(Row r:rows)selected.add(r.mail);
            updateActions();adapter.notifyDataSetChanged();
        }
    }
    private void renderBulkActions(){
        LinearLayout bulk=h.line(true);
        selectAll=bulkButton("Tout sélectionner","check-square",h.cyan,this::toggleAll);
        copyAll=bulkButton("Tout copier","copy",h.white,()->{
            if(!querying&&!writing&&!rows.isEmpty()){h.hideKeyboard();copy(scope());}
        });
        deleteAll=bulkButton("Tout effacer","trash-2",h.danger,()->{
            if(!querying&&!writing&&!rows.isEmpty()){h.hideKeyboard();confirmDelete(scope());}
        });
        for(TextView button:new TextView[]{selectAll,copyAll,deleteAll}){
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(64),1);
            if(button!=selectAll)lp.setMarginStart(dp(6));
            bulk.addView(button,lp);
        }
        add(h.body,bulk,2);
    }

    void render(){
        if(attached)leave();
        attached=true;
        header=h.line(true);
        closeSelection=icon("x","Annuler la sélection",this::deselect);
        h.fixed(header,closeSelection,48,48);
        title=text("Contacts",25,h.white);trim(title);
        header.addView(title,stretch());
        addContact=icon("plus","Ajouter des contacts",this::addContacts);
        tint(addContact,h.cyan);h.fixed(header,addContact,46,48);
        export=h.btn("Exporter",true,this::chooseFormat);
        export.setTextSize(14);export.setMinHeight(dp(48));export.setPadding(dp(15),dp(6),dp(15),dp(6));
        header.addView(export,new LinearLayout.LayoutParams(WRAP,WRAP));
        menu=icon("more","Actions sur les contacts",this::actions);
        h.fixed(header,menu,48,48);
        add(h.body,header,5);

        batchBar=h.line(true);h.style(batchBar,h.tint);
        TextView batchTitle=text("Ajouts · "+batchLabel,14,h.cyan);
        trim(batchTitle);batchTitle.setPadding(dp(13),0,0,0);
        batchBar.addView(batchTitle,stretch());
        h.fixed(batchBar,icon("x","Voir tous les contacts",this::resetFilter),48,48);
        add(h.body,batchBar,8);
        batchBar.setVisibility(batch.isEmpty()?View.GONE:View.VISIBLE);

        LinearLayout bar=h.line(true);h.style(bar,h.card);
        ImageButton lens=icon("search","Rechercher un contact",this::focusSearch);tint(lens,h.grey);
        h.fixed(bar,lens,48,52);
        search=new EditText(h);
        search.setTextColor(h.white);search.setHintTextColor(h.grey);search.setHint("Adresse ou domaine");
        search.setSingleLine(true);
        search.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        search.setImeOptions(EditorInfo.IME_ACTION_SEARCH|EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        search.setBackground(null);search.setPadding(0,dp(9),0,dp(9));search.setTextSize(15);
        search.setText(query);search.setSelection(query.length());
        search.setOnEditorActionListener((v,a,e)->{
            if(a!=EditorInfo.IME_ACTION_SEARCH)return false;
            ui.removeCallbacks(searchTask);h.hideKeyboard();requestRows(false);return true;
        });
        bar.addView(search,stretch());
        clear=icon("x","Effacer la recherche",()->search.setText(""));
        clear.setVisibility(query.isEmpty()?View.GONE:View.VISIBLE);h.fixed(bar,clear,48,48);
        search.addTextChangedListener(new TextWatcher(){
            @Override public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            @Override public void onTextChanged(CharSequence s,int start,int before,int count){}
            @Override public void afterTextChanged(Editable s){
                query=s.toString();clear.setVisibility(query.isEmpty()?View.GONE:View.VISIBLE);
                generation++;selected.clear();querying=true;updateActions();
                ui.removeCallbacks(searchTask);ui.postDelayed(searchTask,170);
            }
        });
        add(h.body,bar,12);

        filters=h.line(true);
        ImageButton filter=icon("filter","Filtrer par source",this::chooseDomain);tint(filter,h.cyan);
        h.fixed(filters,filter,44,48);
        domain=text("Toutes les sources",14,h.cyan);trim(domain);domain.setMinHeight(dp(48));
        domain.setOnClickListener(v->chooseDomain());filters.addView(domain,new LinearLayout.LayoutParams(0,WRAP,1.15f));
        order=text(orders[sort]+"  ▾",14,h.grey);trim(order);order.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
        order.setMinHeight(dp(48));order.setOnClickListener(v->chooseOrder());filters.addView(order,stretch());
        add(h.body,filters,2);
        summary=text("",13,h.grey);summary.setPadding(dp(5),dp(2),dp(3),dp(8));
        add(h.body,summary,0);
        renderBulkActions();
        progress=new ProgressBar(h,null,android.R.attr.progressBarStyleHorizontal);
        progress.setProgressTintList(ColorStateList.valueOf(h.cyan));progress.setIndeterminateTintList(ColorStateList.valueOf(h.cyan));
        progress.setVisibility(View.GONE);
        h.body.addView(progress,new LinearLayout.LayoutParams(-1,dp(4)));
        progressText=text("",13,h.grey);progressText.setVisibility(View.GONE);add(h.body,progressText,0);

        content=new FrameLayout(h);
        list=new ListView(h);
        list.setSelector(new ColorDrawable(h.muted));list.setDivider(new ColorDrawable(Color.TRANSPARENT));list.setDividerHeight(dp(7));
        list.setPadding(dp(5),dp(2),dp(5),dp(16));list.setClipToPadding(false);list.setVerticalScrollBarEnabled(true);
        list.setOnScrollListener(new AbsListView.OnScrollListener(){
            @Override public void onScrollStateChanged(AbsListView v,int state){if(state==SCROLL_STATE_TOUCH_SCROLL&&search.hasFocus())h.hideKeyboard();}
            @Override public void onScroll(AbsListView v,int first,int visible,int all){}
        });
        adapter=new RowAdapter();list.setAdapter(adapter);
        list.setOnItemClickListener((p,v,i,id)->{
            if(querying||writing||i>=rows.size())return;
            Row r=rows.get(i);if(selected.isEmpty())detail(r);else toggle(r);
        });
        list.setOnItemLongClickListener((p,v,i,id)->{if(!querying&&!writing&&i<rows.size())toggle(rows.get(i));return true;});
        content.addView(list,new FrameLayout.LayoutParams(-1,-1));
        h.body.addView(content,new LinearLayout.LayoutParams(-1,0,1));
        h.body.setFocusableInTouchMode(true);h.body.requestFocus();
        requestRows(true);
    }

    void leave(){
        if(!attached)return;
        attached=false;generation++;ui.removeCallbacks(searchTask);
        if(search!=null&&search.hasFocus())h.hideKeyboard();
        if(list!=null)list.setAdapter(null);
        selected.clear();rows=Collections.emptyList();sources=Collections.emptyList();placeholder=null;
        header=filters=null;title=export=domain=order=summary=progressText=selectAll=copyAll=deleteAll=null;progress=null;
        clear=menu=closeSelection=addContact=null;batchBar=null;batch=batchLabel="";search=null;list=null;content=null;adapter=null;
    }
    boolean back(){
        if(!attached)return false;
        if(!selected.isEmpty()){deselect();return true;}
        if(!query.isEmpty()||!source.isEmpty()||!batch.isEmpty()){resetFilter();return true;}
        return false;
    }
    private void focusSearch(){
        search.requestFocus();
        ((android.view.inputmethod.InputMethodManager)h.getSystemService(Context.INPUT_METHOD_SERVICE))
                .showSoftInput(search,android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);
    }
    private void resetFilter(){
        source=batch=batchLabel="";batchBar.setVisibility(View.GONE);selected.clear();h.hideKeyboard();
        if(!query.isEmpty())search.setText("");else requestRows(false);
    }
    private void chooseOrder(){
        if(writing||querying)return;
        h.hideKeyboard();
        new AlertDialog.Builder(h).setTitle("Trier les contacts").setSingleChoiceItems(orders,sort,(d,i)->{
            d.dismiss();if(!attached)return;sort=i;requestRows(false);
        }).setNegativeButton("Annuler",null).show();
    }
    private void chooseDomain(){
        if(writing||querying)return;
        h.hideKeyboard();
        if(sources.isEmpty()){h.note("Aucune source disponible");return;}
        List<String> snapshot=sources;
        String[] names=new String[snapshot.size()+1];names[0]="Toutes les sources";
        for(int i=0;i<snapshot.size();i++)names[i+1]=snapshot.get(i);
        new AlertDialog.Builder(h).setTitle("Domaine source").setSingleChoiceItems(names,snapshot.indexOf(source)+1,(d,i)->{
            d.dismiss();if(!attached)return;
            source=i==0?"":snapshot.get(i-1);selected.clear();requestRows(false);
        }).setNegativeButton("Annuler",null).show();
    }

    private void requestRows(boolean refreshSources){
        if(!attached||!alive())return;
        ui.removeCallbacks(searchTask);
        final long ticket=++generation;
        final String needle=query.trim().toLowerCase(Locale.ROOT),filter=source,sortSql=orderSql[sort],token=batch;
        querying=true;updateActions();
        h.worker.execute(()->{
            if(generation!=ticket)return;
            ArrayList<Row> result=new ArrayList<>();ArrayList<String> domains=new ArrayList<>();
            int all=0;
            try{
                String where=" WHERE "+ContactPolicy.visibleWhere();
                if(refreshSources){
                    try(Cursor c=h.db.rawQuery("SELECT source,COUNT(*) FROM contacts"+where+" GROUP BY source ORDER BY source COLLATE NOCASE",null)){
                        while(c.moveToNext()){
                            if(generation!=ticket)return;
                            all+=c.getInt(1);
                            if(!c.isNull(0)&&!c.getString(0).isEmpty())domains.add(c.getString(0));
                        }
                    }
                }
                String target=refreshSources&&!domains.contains(filter)?"":filter;
                List<String> args=new ArrayList<>();
                if(!token.isEmpty()){where+=" AND batch=?";args.add(token);}
                if(!target.isEmpty()){where+=" AND source=?";args.add(target);}
                if(!needle.isEmpty()){
                    where+=" AND (instr(lower(mail),?)>0 OR instr(lower(source),?)>0)";
                    args.add(needle);args.add(needle);
                }
                try(Cursor c=h.db.rawQuery("SELECT mail,source FROM contacts"+where+" ORDER BY "+sortSql,args.toArray(new String[0]))){
                    while(c.moveToNext()){
                        if(generation!=ticket)return;
                        result.add(new Row(c.getString(0),c.isNull(1)?"":c.getString(1)));
                    }
                }
                final int count=all;
                ui.post(()->{
                    if(!alive()||!attached||generation!=ticket)return;
                    if(refreshSources){sources=domains;total=count;source=target;}
                    rows=result;querying=false;adapter.notifyDataSetChanged();list.setSelection(0);
                    clearPlaceholder();if(rows.isEmpty())emptyState(false);updateActions();
                });
            }catch(RuntimeException e){
                ui.post(()->{
                    if(!alive()||!attached||generation!=ticket)return;
                    querying=false;rows=Collections.emptyList();selected.clear();adapter.notifyDataSetChanged();
                    clearPlaceholder();emptyState(true);updateActions();
                });
            }
        });
    }

    private void clearPlaceholder(){
        if(placeholder!=null)content.removeView(placeholder);
        placeholder=null;list.setVisibility(View.VISIBLE);
    }
    private void emptyState(boolean error){
        list.setVisibility(View.GONE);
        boolean filtered=!query.trim().isEmpty()||!source.isEmpty()||!batch.isEmpty();
        ScrollView scroll=new ScrollView(h);scroll.setFillViewport(true);
        LinearLayout box=h.line(false);box.setGravity(Gravity.CENTER);box.setPadding(dp(16),dp(20),dp(16),dp(20));
        scroll.addView(box);
        Runnable action=error?()->requestRows(true):filtered?this::resetFilter:()->h.show(1);
        String actionTitle=error?"Réessayer":filtered?"Réinitialiser les filtres":"Ouvrir le navigateur";
        ImageButton mark=icon(filtered?"search":"mail",actionTitle,action);tint(mark,h.cyan);
        h.style(mark,h.card);mark.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        h.fixed(box,mark,64,64);
        TextView head=text(error?"Lecture impossible":filtered?"Aucun résultat":"Aucun contact",21,h.white);
        head.setGravity(Gravity.CENTER);add(box,head,17);
        TextView desc=text(error?"Les contacts n’ont pas pu être chargés.":filtered?"Essaie une autre adresse ou une autre source.":"Appuie sur + pour coller une liste ou ouvre une page dans le navigateur.",15,h.grey);
        desc.setGravity(Gravity.CENTER);add(box,desc,8);
        TextView primary=h.btn(actionTitle,true,action);
        primary.setPadding(dp(18),dp(13),dp(18),dp(13));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(WRAP,WRAP);p.topMargin=dp(18);box.addView(primary,p);
        placeholder=scroll;content.addView(scroll,new FrameLayout.LayoutParams(-1,-1));
    }
    private void updateActions(){
        if(!attached)return;
        int n=selected.size();
        title.setText(n==0?"Contacts":selectionLabel(n));title.setTextSize(n==0?(h.getResources().getConfiguration().screenWidthDp<375?20:25):17);
        closeSelection.setVisibility(n==0?View.GONE:View.VISIBLE);
        addContact.setVisibility(n==0?View.VISIBLE:View.GONE);
        enable(addContact,!writing&&!querying);
        domain.setText(source.isEmpty()?"Toutes les sources":source+"  ▾");order.setText(orders[sort]+"  ▾");
        boolean ok=!writing&&!querying&&!rows.isEmpty();
        enable(menu,ok);enable(export,ok&&pendingExport==null);
        enable(selectAll,ok);enable(copyAll,ok);enable(deleteAll,ok);
        boolean every=ok&&n==rows.size();
        boolean filtered=!query.trim().isEmpty()||!source.isEmpty()||!batch.isEmpty();
        selectAll.setText(every?"Tout désélectionner":"Tout sélectionner");
        selectAll.setContentDescription(every?"Tout désélectionner":"Tout sélectionner");
        setBulkIcon(selectAll,every?"check-square":"square",h.cyan);
        h.style(selectAll,every?h.tint:h.card);
        copyAll.setText(n>0?"Copier ("+number(n)+")":filtered?"Copier les résultats":"Tout copier");
        deleteAll.setText(n>0?"Effacer ("+number(n)+")":filtered?"Effacer les résultats":"Tout effacer");
        enable(search,!writing);enable(clear,!writing);
        list.setEnabled(ok);
        summary.setText(querying?"Recherche…":n>0?selectionLabel(n)+" sur "+number(rows.size()):
                batch.isEmpty()&&source.isEmpty()&&query.trim().isEmpty()?countLabel(total):countLabel(rows.size())+" sur "+number(total));
        progress.setVisibility(writing||querying?View.VISIBLE:View.GONE);
        progress.setIndeterminate(!writing||goal==0);
        if(writing&&goal>0){progress.setMax(goal);progress.setProgress(done);}
        progressText.setVisibility(writing?View.VISIBLE:View.GONE);
        if(writing)progressText.setText(operation+" · "+number(done)+" / "+number(goal));
    }

    private void toggle(Row r){
        if(writing||querying)return;
        if(!selected.add(r.mail))selected.remove(r.mail);
        updateActions();adapter.notifyDataSetChanged();
    }
    private void deselect(){selected.clear();updateActions();adapter.notifyDataSetChanged();}
    private List<Row> scope(){
        if(selected.isEmpty())return rows;
        ArrayList<Row> items=new ArrayList<>(selected.size());
        for(Row r:rows)if(selected.contains(r.mail))items.add(r);
        return items;
    }
    private void detail(Row r){
        h.hideKeyboard();
        String[] options={"Copier l’adresse","Sélectionner","Supprimer ce contact"};
        new AlertDialog.Builder(h).setTitle(r.mail).setItems(options,(a,i)->{
            if(!attached)return;
            if(i==0)copy(Collections.singletonList(r));else if(i==1)toggle(r);else confirmDelete(Collections.singletonList(r));
        }).setNegativeButton("Fermer",null).show();
    }
    private void actions(){
        if(writing||querying||rows.isEmpty())return;
        h.hideKeyboard();
        boolean every=selected.size()==rows.size();
        String target=selected.isEmpty()?"les résultats":"la sélection";
        String[] options={every?"Tout désélectionner":"Tout sélectionner", "Copier "+target,"Exporter "+target,"Supprimer "+target};
        new AlertDialog.Builder(h).setTitle(selected.isEmpty()?countLabel(rows.size()):selectionLabel(selected.size())).setItems(options,(a,i)->{
            if(!attached||writing||querying)return;
            if(i==0){toggleAll();}
            else if(i==1)copy(scope());else if(i==2)chooseFormat();else confirmDelete(scope());
        }).setNegativeButton("Annuler",null).show();
    }
    private void copy(List<Row> items){
        if(items.isEmpty())return;
        StringBuilder text=new StringBuilder();
        for(Row r:items){
            if(text.length()>0)text.append('\n');text.append(r.mail);
            if(text.length()>120000){h.note("Liste trop longue pour le presse-papiers. Utilise l’export TXT.");return;}
        }
        try{
            ClipData clip=ClipData.newPlainText("Contacts",text.toString());
            android.os.PersistableBundle metadata=new android.os.PersistableBundle();
            metadata.putBoolean("android.content.extra.IS_SENSITIVE",true);
            clip.getDescription().setExtras(metadata);
            ((ClipboardManager)h.getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(clip);
            h.note(items.size()==1?"Adresse copiée":number(items.size())+" adresses copiées");
        }catch(RuntimeException e){h.note("Copie impossible. Utilise l’export TXT.");}
    }
    private void confirmDelete(List<Row> items){
        if(items.isEmpty()||writing||querying)return;
        final List<Row> confirmed=new ArrayList<>(items);
        boolean filtered=!query.trim().isEmpty()||!source.isEmpty()||!batch.isEmpty();
        String warning=confirmed.size()==1?confirmed.get(0).mail+"\n\n":
                filtered?"Seuls les contacts concernés par le filtre actuel seront supprimés.\n\n":
                "Tous les contacts concernés par cette action seront supprimés.\n\n";
        new AlertDialog.Builder(h).setTitle("Supprimer "+countLabel(confirmed.size())+" ?")
                .setMessage(warning+"La suppression sur cet appareil est définitive.")
                .setNegativeButton("Annuler",null).setPositiveButton("Supprimer",(d,i)->{
                    if(!attached||writing||querying)return;
                    begin("Suppression",confirmed.size());
                    h.worker.execute(()->{
                        int affected=0;
                        try{
                            h.db.beginTransaction();
                            try(SQLiteStatement st=h.db.compileStatement("DELETE FROM contacts WHERE mail=? AND COALESCE(source,'')=?")){
                                for(Row r:confirmed){st.bindString(1,r.mail);st.bindString(2,r.source);affected+=st.executeUpdateDelete();}
                                h.db.setTransactionSuccessful();
                            }finally{h.db.endTransaction();}
                            finish(countLabel(affected)+(affected==1?" supprimé":" supprimés"),true);
                        }catch(RuntimeException e){finish("La suppression a échoué.",true);}
                    });
                }).show();
    }
    private void chooseFormat(){
        if(writing||querying||rows.isEmpty()||pendingExport!=null)return;
        h.hideKeyboard();
        List<Row> items=scope();
        new AlertDialog.Builder(h).setTitle("Exporter "+countLabel(items.size()))
                .setItems(new String[]{"CSV  ·  Adresses et sources","TXT  ·  Une adresse par ligne"},(d,i)->{
                    if(!attached||writing||pendingExport!=null)return;
                    pendingExport=items;updateActions();
                    int code=i==0?CSV:TXT;
                    Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                            .setType(code==CSV?"text/csv":"text/plain").putExtra(Intent.EXTRA_TITLE,code==CSV?"Contacts.csv":"Contacts.txt");
                    try{h.startActivityForResult(intent,code);}
                    catch(RuntimeException e){pendingExport=null;updateActions();h.note("Impossible d’ouvrir le sélecteur de fichiers.");}
                }).setNegativeButton("Annuler",null).show();
    }
    void onResult(int requestCode,int resultCode,Intent data){
        if(requestCode!=CSV&&requestCode!=TXT)return;
        List<Row> items=pendingExport;pendingExport=null;
        if(resultCode!=Activity.RESULT_OK||data==null||data.getData()==null){updateActions();return;}
        if(items==null||items.isEmpty()){h.note("Relance l’export pour choisir les contacts.");updateActions();return;}
        Uri uri=data.getData();
        boolean csv=requestCode==CSV;
        begin("Export "+(csv?"CSV":"TXT"),items.size());
        h.worker.execute(()->{
            try{
                OutputStream stream=h.getContentResolver().openOutputStream(uri,"wt");
                if(stream==null)throw new IOException("Destination indisponible");
                try(Writer w=new BufferedWriter(new OutputStreamWriter(stream,"UTF-8"))){
                    if(csv)w.write("\ufeffEmail;Source\r\n");
                    int n=0,step=Math.max(50,items.size()/50);
                    for(Row r:items){
                        w.write(csv?Extract.csv(r.mail)+";"+Extract.csv(r.source):r.mail);w.write("\r\n");
                        if(++n%step==0||n==items.size())report(n);
                    }
                }
                finish(countLabel(items.size())+(items.size()==1?" exporté":" exportés")+" en "+(csv?"CSV":"TXT"),false);
            }catch(Exception e){finish("Échec de l’export. Vérifie le stockage et réessaie.",false);}
        });
    }
    private void begin(String label,int size){writing=true;operation=label;done=0;goal=size;updateActions();}
    private void report(int value){ui.post(()->{if(!alive())return;done=value;if(attached){progress.setProgress(value);progressText.setText(operation+" · "+number(done)+" / "+number(goal));}});}
    private void finish(String msg,boolean reload){
        ui.post(()->{
            writing=false;
            if(!alive())return;
            if(reload){selected.clear();if(attached)requestRows(true);}
            else updateActions();
            h.note(msg);
        });
    }
    private int blend(int front,int back,float ratio){
        return Color.rgb((int)(Color.red(front)*ratio+Color.red(back)*(1-ratio)),
                (int)(Color.green(front)*ratio+Color.green(back)*(1-ratio)),(int)(Color.blue(front)*ratio+Color.blue(back)*(1-ratio)));
    }
    private final class Holder {
        final LinearLayout row;
        final TextView avatar,email,host;
        final ImageButton action;
        Row item;
        Holder(){
            row=h.line(true);row.setPadding(dp(8),dp(9),dp(4),dp(9));row.setMinimumHeight(dp(72));
            row.setLayoutParams(new AbsListView.LayoutParams(-1,WRAP));
            avatar=text("",17,h.cyan);avatar.setTypeface(Typeface.DEFAULT_BOLD);avatar.setGravity(Gravity.CENTER);
            avatar.setOnClickListener(v->{if(item!=null)toggle(item);});
            avatar.setFocusable(false);
            h.fixed(row,avatar,48,48);
            LinearLayout body=h.line(false);body.setPadding(dp(9),0,dp(4),0);
            email=text("",15,h.white);email.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
            trim(email);email.setEllipsize(TextUtils.TruncateAt.MIDDLE);
            host=text("",13,h.grey);trim(host);host.setPadding(0,dp(3),0,0);
            body.addView(email,new LinearLayout.LayoutParams(-1,WRAP));
            body.addView(host,new LinearLayout.LayoutParams(-1,WRAP));row.addView(body,stretch());
            action=icon("copy","Copier l’adresse",()->{
                if(querying||writing||item==null)return;
                if(selected.isEmpty())copy(Collections.singletonList(item));else toggle(item);
            });
            action.setFocusable(false);h.fixed(row,action,48,48);
            row.setTag(this);
        }
        void bind(Row r){
            item=r;boolean chosen=selected.contains(r.mail);
            email.setText(r.mail);host.setText(r.source.isEmpty()?"Source inconnue":r.source);
            int accent=(r.mail.hashCode()&1)==0?h.cyan:blend(h.cyan,h.white,.48f);
            avatar.setText(chosen?"✓":r.mail.substring(0,1).toUpperCase(Locale.ROOT));
            avatar.setContentDescription((chosen?"Désélectionner ":"Sélectionner ")+r.mail);
            avatar.setTextColor(chosen?h.bg:accent);
            GradientDrawable circle=new GradientDrawable();circle.setShape(GradientDrawable.OVAL);
            circle.setColor(chosen?h.cyan:blend(accent,h.card,.15f));
            avatar.setBackground(new android.graphics.drawable.InsetDrawable(circle,dp(4)));
            if(chosen)h.stroke(row,blend(h.cyan,h.card,.10f),h.cyan,18);else h.style(row,h.card);
            action.setVisibility(selected.isEmpty()?View.VISIBLE:View.GONE);
            tint(action,h.grey);action.setContentDescription("Copier "+r.mail);
            row.setContentDescription(r.mail+", "+host.getText()+(chosen?", sélectionné":""));
        }
    }
    private final class RowAdapter extends BaseAdapter {
        @Override public int getCount(){return rows.size();}
        @Override public Row getItem(int position){return rows.get(position);}
        @Override public long getItemId(int position){return position;}
        @Override public View getView(int position,View convertView,ViewGroup parent){
            Holder holder=convertView==null?new Holder():(Holder)convertView.getTag();
            holder.bind(getItem(position));return holder.row;
        }
    }
}
