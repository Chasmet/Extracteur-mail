package com.sync30.bot;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.util.*;

final class History {
    private final SQLiteDatabase db;
    History(Context c){
        db=c.openOrCreateDatabase("bot.db",0,null);
        db.execSQL("CREATE TABLE IF NOT EXISTS replies(person TEXT PRIMARY KEY, site TEXT, author TEXT, post TEXT, state TEXT, stamp INTEGER, UNIQUE(site,post))");
    }
    boolean known(String site,String author,String post){
        try(Cursor c=db.rawQuery("SELECT 1 FROM replies WHERE person=? OR (site=? AND post=?) LIMIT 1",new String[]{Site.key(site,author),site,post})){return c.moveToFirst();}
    }
    boolean reserve(String site,String author,String post,String state) {
        ContentValues v=new ContentValues();
        v.put("person",Site.key(site,author));v.put("site",site);v.put("author",author);
        v.put("post",post);v.put("state",state);v.put("stamp",System.currentTimeMillis());
        try{return db.insertWithOnConflict("replies",null,v,SQLiteDatabase.CONFLICT_IGNORE)!=-1;}
        catch(Exception ex){return false;}
    }
    void mark(String site,String author,String state){
        db.execSQL("UPDATE replies SET state=?,stamp=? WHERE person=?",new Object[]{state,System.currentTimeMillis(),Site.key(site,author)});
    }
    void remove(String site,String author){
        db.delete("replies","person=?",new String[]{Site.key(site,author)});
    }
    void resetDemo(){db.delete("replies","site=?",new String[]{"atelier.invalid"});}
    List<String[]> recent(){
        List<String[]> out=new ArrayList<>();
        try(Cursor c=db.rawQuery("SELECT site,author,state,stamp,post FROM replies ORDER BY stamp DESC LIMIT 150",null)){
            while(c.moveToNext())out.add(new String[]{c.getString(0),c.getString(1),c.getString(2),c.getString(3),c.getString(4)});
        }
        return out;
    }
    void close(){db.close();}
}
