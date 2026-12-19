package com.sync30.extracteurmail;
import java.util.*;
import java.util.regex.*;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
public final class Extract {
 static final Pattern MAIL=Pattern.compile("(?i)(?<![\\w.%+@-])[a-z0-9][a-z0-9._%+'-]{0,63}@[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?(?:\\.[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?)*\\.[a-z]{2,63}(?![\\w@-])");
 public static Set<String> parse(String html){
  Element doc=Jsoup.parseBodyFragment(html).body();
  StringBuilder s=new StringBuilder(doc.wholeText());
  for(Element a:doc.select("a[href^=mailto:]"))s.append('\n').append(a.attr("href").substring(7).split("\\?",2)[0]);
  Matcher m=MAIL.matcher(s.toString().replace('\u00a0',' ').replace('\u202f',' ').replaceAll("(?i)\\s*(\\[at\\]|\\(at\\)|\\(@\\))\\s*","@").replaceAll("(?i)\\s*(\\[dot\\]|\\(dot\\))\\s*","."));
  Set<String> emails=new LinkedHashSet<>();
  while(m.find()){String e=m.group().toLowerCase(Locale.ROOT);if(!e.contains("..")&&!e.contains(".@")&&e.length()<=254&&PublicTld.recognized(e))emails.add(e);}
  return emails;
 }
 public static String csv(String val){return "\""+val.replace("\"","\"\"")+"\"";}
}
