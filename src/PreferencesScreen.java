package com.sync30.extracteurmail;

import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

/** Réglages du navigateur et de l'application. Toutes les valeurs restent locales. */
final class PreferencesScreen {
    private static final String[] THEMES={"Sombre","Clair","Système"};
    private static final String[] SYMBOLS={"moon","sun","smartphone"};
    private static final int[] SIZES={85,100,115,130};

    static void render(Main h){
        ScrollView scroll=new ScrollView(h);
        scroll.setVerticalScrollBarEnabled(false);
        h.body.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout content=h.line(false);
        content.setPadding(h.dp(20),h.dp(14),h.dp(20),h.dp(16));
        scroll.addView(content,new ScrollView.LayoutParams(-1,-2));
        TextView title=text(h,"Réglages",25,h.white);
        title.setPadding(0,0,0,h.dp(22));
        title.setAccessibilityHeading(true);
        content.addView(title);

        LinearLayout appearance=section(h,content,"Apparence",0);
        themeSelector(h,appearance);
        LinearLayout zoom=row(h,appearance,"book-open",h.cyan);
        zoom.addView(text(h,"Taille du texte web",15,h.white),stretch());
        TextView value=text(h,h.prefs.getInt("zoom",100)+" %",14,h.cyan);
        value.setPadding(h.dp(6),0,h.dp(6),0);
        zoom.addView(value);
        h.fixed(zoom,image(h,"chevron-right",h.grey),18,18);
        click(h,zoom,()->chooseZoom(h,value));

        h.updater.bind(section(h,content,"Mises à jour",18));

        LinearLayout privacy=section(h,content,"Confidentialité",18);
        toggle(h,privacy,"history","Enregistrer l’historique",h.prefs.getBoolean("history",true),
            (b,on)->h.prefs.edit().putBoolean("history",on).apply());
        divider(h,privacy);
        action(h,privacy,"trash-2","Effacer l’historique",h.white,()->confirm(h,
            "Effacer l’historique ?","Les pages visitées seront retirées de l’historique. Les favoris et les contacts seront conservés.",
            "Effacer",()->{
                h.db.delete("history",null,null);
                for(Main.BrowserTab t:h.tabs)t.view.clearHistory();
                h.note("Historique effacé");
            }));
        divider(h,privacy);
        action(h,privacy,"lock","Déconnecter tous les sites",h.danger,()->confirm(h,
            "Déconnecter tous les sites ?","Les onglets seront fermés. Les cookies et les données des sites seront supprimés. Tu devras te reconnecter. Les contacts resteront dans l’application.",
            "Déconnecter",h::clearSessions));

        TextView footer=text(h,"Sync 30 Numérique  ·  Version "+h.updater.installedVersion(),13,h.grey);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0,h.dp(20),0,h.dp(6));
        content.addView(footer,new LinearLayout.LayoutParams(-1,-2));
    }

    private static LinearLayout section(Main h,LinearLayout content,String title,int top){
        TextView heading=text(h,title,14,h.grey);
        heading.setPadding(0,h.dp(top),0,h.dp(8));
        heading.setTypeface(Typeface.DEFAULT_BOLD);
        heading.setAccessibilityHeading(true);
        content.addView(heading);
        LinearLayout card=h.line(false);
        h.style(card,h.card);
        content.addView(card,new LinearLayout.LayoutParams(-1,-2));
        return card;
    }

    private static void themeSelector(Main h,LinearLayout card){
        int current=h.prefs.getInt("theme",0);
        LinearLayout themes=h.line(true);
        themes.setPadding(h.dp(7),h.dp(7),h.dp(7),0);
        for(int i=0;i<THEMES.length;i++){
            int id=i;
            boolean selected=current==i;
            int color=selected?h.cyan:h.grey;
            TextView choice=text(h,THEMES[i],13,color);
            choice.setSelected(selected);
            choice.setGravity(Gravity.CENTER);
            choice.setMinHeight(h.dp(62));
            choice.setPadding(0,h.dp(7),0,h.dp(7));
            android.graphics.drawable.Drawable icon=Icons.get(SYMBOLS[i],color);
            icon.setBounds(0,0,h.dp(21),h.dp(21));
            choice.setCompoundDrawables(null,icon,null,null);
            choice.setCompoundDrawablePadding(h.dp(5));
            if(selected){
                choice.setTypeface(Typeface.DEFAULT_BOLD);
                h.stroke(choice,h.tint,h.cyan,13);
            }
            click(h,choice,()->{
                if(selected)return;
                h.prefs.edit().putInt("theme",id).apply();
                h.applyTheme();
                h.show(3);
            });
            themes.addView(choice,stretch());
        }
        card.addView(themes,new LinearLayout.LayoutParams(-1,-2));
    }

    private static void chooseZoom(Main h,TextView value){
        int index=1;
        String[] labels=new String[SIZES.length];
        int current=h.prefs.getInt("zoom",100);
        for(int i=0;i<SIZES.length;i++){
            if(SIZES[i]==current)index=i;
            labels[i]=SIZES[i]+" %"+(SIZES[i]==100?"  ·  Par défaut":"");
        }
        dialog(h).setTitle("Taille du texte web")
            .setSingleChoiceItems(labels,index,(d,i)->{
                int size=SIZES[i];
                h.prefs.edit().putInt("zoom",size).apply();
                for(Main.BrowserTab t:h.tabs)t.view.getSettings().setTextZoom(size);
                value.setText(size+" %");
                d.dismiss();
            }).setNegativeButton("Annuler",null).show();
    }

    static AlertDialog.Builder dialog(Main h){
        int theme=Color.luminance(h.bg)<.5 ? android.R.style.Theme_Material_Dialog_Alert
                                          : android.R.style.Theme_Material_Light_Dialog_Alert;
        return new AlertDialog.Builder(h,theme);
    }

    private static void confirm(Main h,String title,String message,String button,Runnable task){
        AlertDialog d=dialog(h).setTitle(title).setMessage(message).setNegativeButton("Annuler",null)
            .setPositiveButton(button,(a,i)->task.run()).show();
        d.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(h.danger);
    }

    static TextView text(Main h,String label,int size,int color){
        TextView v=h.label(label,size,color);
        v.setPadding(0,0,0,0);
        return v;
    }

    static ImageView image(Main h,String icon,int color){
        ImageView v=new ImageView(h);
        v.setImageDrawable(Icons.get(icon,color));
        v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return v;
    }

    private static LinearLayout.LayoutParams stretch(){
        return new LinearLayout.LayoutParams(0,-2,1);
    }

    private static LinearLayout row(Main h,LinearLayout card,String icon,int color){
        LinearLayout line=h.line(true);
        line.setMinimumHeight(h.dp(54));
        line.setPadding(h.dp(16),h.dp(3),h.dp(14),h.dp(3));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(h.dp(20),h.dp(20));
        p.rightMargin=h.dp(12);
        line.addView(image(h,icon,color),p);
        card.addView(line,new LinearLayout.LayoutParams(-1,-2));
        return line;
    }

    static void divider(Main h,LinearLayout card){
        View bar=new View(h);
        bar.setBackgroundColor(h.muted);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,h.dp(1));
        p.setMargins(h.dp(48),0,h.dp(14),0);
        card.addView(bar,p);
    }

    static void toggle(Main h,LinearLayout card,String icon,String title,boolean enabled,
                       CompoundButton.OnCheckedChangeListener listener){
        LinearLayout line=row(h,card,icon,h.cyan);
        Switch sw=new Switch(h);
        sw.setText(title);
        sw.setTextSize(15);
        sw.setTextColor(h.white);
        sw.setSwitchPadding(h.dp(8));
        sw.setMinimumHeight(h.dp(48));
        sw.setChecked(enabled);
        int[][] states={{android.R.attr.state_checked},{}};
        sw.setThumbTintList(new ColorStateList(states,new int[]{h.cyan,h.grey}));
        sw.setTrackTintList(new ColorStateList(states,new int[]{(h.cyan&0xffffff)|0x77000000,(h.grey&0xffffff)|0x55000000}));
        sw.setOnCheckedChangeListener(listener);
        line.addView(sw,stretch());
    }

    private static void action(Main h,LinearLayout card,String icon,String title,int color,Runnable task){
        LinearLayout line=row(h,card,icon,color==h.danger?h.danger:h.cyan);
        line.addView(text(h,title,15,color),stretch());
        h.fixed(line,image(h,"chevron-right",h.grey),18,18);
        click(h,line,task);
    }

    private static void click(Main h,View v,Runnable task){
        GradientDrawable mask=new GradientDrawable();
        mask.setColor(Color.WHITE);
        mask.setCornerRadius(h.dp(14));
        v.setForeground(new RippleDrawable(ColorStateList.valueOf((h.cyan&0xffffff)|0x26000000),null,mask));
        v.setFocusable(true);
        v.setOnClickListener(x->task.run());
    }
}
