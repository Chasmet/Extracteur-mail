package com.sync30.extracteurmail;

import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Raccourcis éditoriaux. Aucun e-mail préchargé, aucune requête à l’ouverture du panneau. */
final class ProfileDirectory {
    private static final class Entry {
        final String name, subject, handle, contact;
        Entry(String name, String subject, String handle, String contact) {
            this.name = name;
            this.subject = subject;
            this.handle = handle;
            this.contact = contact;
        }
    }

    private static final Entry[] FR = {
        new Entry("ActuIA", "IA, presse et partenariats", "actuiafr", "https://www.actuia.com/contact/"),
        new Entry("Presse-citron", "Tech et partenariats", "pressecitron", "https://www.presse-citron.net/contact/"),
        new Entry("BlogNT", "Actualité numérique", "BlogNT", "https://www.blog-nouvelles-technologies.fr/contact/"),
        new Entry("Begeek", "Communiqués de presse", "begeek", "https://www.begeek.fr/contact")
    };
    private static final Entry[] EN = {
        new Entry("Android Authority", "Applications et sponsoring", "AndroidAuth", "https://www.androidauthority.com/contact/"),
        new Entry("9to5Google", "Android et actualité Google", "9to5google", "https://9to5google.com/contact/"),
        new Entry("9to5Mac", "Logiciels et actualité Apple", "9to5mac", "https://9to5mac.com/contact/")
    };
    private ProfileDirectory() {}

    static void addShortcut(Main h, LinearLayout page) {
        LinearLayout row = h.linkRow("Profils et contacts",
                (FR.length + EN.length) + " médias tech  ·  Sites et profils X", "users");
        h.style(row,h.tint);
        h.fixed(row,h.glyph("arrow-right",h.cyan),22,22);
        h.touch(row,()->open(h));
        h.add(page,row,12);
    }

    static void open(Main h) {
        Main.Sheet s = h.new Sheet("Profils et contacts");
        h.add(s.box,h.label("Les adresses sont publiées sur les sites des médias. Ouvrir un lien ne crée aucun contact.",14,h.grey),0);
        section(h,s,"En français",FR);
        section(h,s,"En anglais",EN);
        s.open();
    }

    private static void section(Main h, Main.Sheet s, String label, Entry[] entries) {
        TextView header = h.label(label,14,h.cyan);
        header.setTypeface(Typeface.DEFAULT_BOLD);
        header.setAccessibilityHeading(true);
        h.add(s.box,header,8);
        for (Entry e : entries) {
            LinearLayout panel = h.line(false);
            h.pad(panel,12,10);
            h.style(panel,h.bg);
            TextView title = h.text(e.name,16,h.white);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            h.add(panel,title,0);
            h.add(panel,h.text(e.subject,13,h.grey),3);
            LinearLayout actions = h.line(true);
            actions.setGravity(Gravity.CENTER_VERTICAL);
            TextView contact = h.btn("Page contact",true,()->{
                s.dialog.dismiss();
                h.go(e.contact);
            });
            contact.setContentDescription("Page contact de " + e.name);
            TextView profile = h.btn("Profil X",false,()->{
                h.external("https://x.com/" + e.handle);
            });
            profile.setContentDescription("Voir le profil X de " + e.name + " dans une autre application");
            actions.addView(contact,new LinearLayout.LayoutParams(0,-2,1.25f));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,-2,1);
            lp.setMarginStart(h.dp(8));
            actions.addView(profile,lp);
            h.add(panel,actions,10);
            h.add(s.box,panel,7);
        }
    }
}
