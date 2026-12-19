package com.sync30.extracteurmail;

import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteStatement;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Une seule page à la fois. Les contacts et le compteur sont mis à jour sur la file SQLite. */
final class ScanSession {
    final String id=UUID.randomUUID().toString();
    final String url,site;
    private final Set<String> seen=new HashSet<>();
    volatile int added,dupes;

    ScanSession(String url,String site){ this.url=url; this.site=site; }

    void add(SQLiteDatabase db, Set<String> addresses){
        addresses.removeAll(seen);
        if(addresses.isEmpty())return;
        int fresh=0,existing=0;
        db.beginTransaction();
        try(SQLiteStatement insert=db.compileStatement(
                "INSERT OR IGNORE INTO contacts(mail,source,batch) VALUES(?,?,?)")){
            insert.bindString(2,site);insert.bindString(3,id);
            for(String address:addresses){
                if(!ContactPolicy.accepts(address,site))continue;
                insert.bindString(1,address);
                if(insert.executeInsert()==-1)existing++;else fresh++;
            }
            db.setTransactionSuccessful();
        }finally{db.endTransaction();}
        seen.addAll(addresses);
        added+=fresh;dupes+=existing;
    }

    static String script(boolean pageOnly) {
        return "(()=>{const b=document.body;if(!b)return null;"
            +"const visible=x=>x.getClientRects().length&&getComputedStyle(x).visibility==='visible';"
            +"const msg=b.innerText;"
            +"if(Array.from(b.querySelectorAll('iframe[src*=captcha i],iframe[title*=captcha i],iframe[src*=challenges i]')).some(visible)"
            +"||/^(?:rate limit exceeded|too many requests|verify you are human|vérifiez que vous êtes humain|trop de requêtes)\\b/im.test(msg.slice(0,2000)))return [location.hostname,null];"
            +"const p=document.createElement('pre');p.textContent=msg.slice(0,200000);"
            +"const links=Array.from(b.querySelectorAll('a[href^=\"mailto:\" i]')).filter(visible);"
            +"let html=p.outerHTML,truncated=msg.length>200000||links.length>3000;"
            +"for(const x of links.slice(0,3000)){const l=document.createElement('a');"
            +"const href=x.getAttribute('href').split(/[?#]/,1)[0];"
            +"if(href.length>4096||html.length>650000){truncated=true;break;}l.setAttribute('href',href);html+=l.outerHTML;}"
            +"let top=0,height=0;"
            +(pageOnly?"":"if(!truncated){let el=document.elementFromPoint(innerWidth/2,innerHeight/2);"
                +"while(el&&el!==b&&!(el.scrollHeight>el.clientHeight+10&&/auto|scroll/.test(getComputedStyle(el).overflowY)))el=el.parentElement;"
                +"const c=el&&el!==b?el:document.scrollingElement||b;"
                +"top=c.scrollTop;height=c.scrollHeight;c.scrollBy(0,Math.max(150,c.clientHeight*.8));}")
            +"return [location.hostname,html,top,height,truncated]})()";
    }
}
