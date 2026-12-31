package com.sync30.bot;

import java.net.URI;
import java.util.Locale;
import java.util.regex.*;

final class Site {
    static final String DEMO="https://atelier.invalid/";
    static String host(String url) {
        try {
            URI u=new URI(url);
            if(!"https".equalsIgnoreCase(u.getScheme())||u.getHost()==null||u.getUserInfo()!=null||
               u.getPort()!=-1&&u.getPort()!=443||url.indexOf('\\')>=0||url.length()>8192) return "";
            return u.getHost().toLowerCase(Locale.ROOT).replaceFirst("\\.$","");
        }catch(Exception e){return "";}
    }
    static boolean x(String url) {
        String h=host(url);
        return h.equals("twitter.com")||h.endsWith(".twitter.com")||h.equals("x.com")||h.endsWith(".x.com");
    }
    static String[] post(String url) {
        if(!x(url))return null;
        String h=host(url);
        if(!h.matches("(?:(?:www|mobile|m)\\.)?(?:x|twitter)\\.com"))return null;
        Matcher m=Pattern.compile("^/([a-zA-Z0-9_]{1,15})/status/([0-9]{1,20})/?$").matcher(URI.create(url).getRawPath());
        if(!m.matches()||m.group(1).equalsIgnoreCase("i"))return null;
        return new String[]{"@"+m.group(1).toLowerCase(Locale.ROOT),m.group(2)};
    }
    static String address(String t) {
        String v=t.trim();
        if(!v.contains("://"))v="https://"+v;
        return host(v).isEmpty()?"":v;
    }
    /** Follow only same-site discussion permalinks. Never visit arbitrary action links. */
    static boolean discussion(String base,String link){
        String h=host(base);
        if(h.isEmpty()||!h.equals(host(link))||x(base)||x(link)||base.equals(link))return false;
        URI target=URI.create(link);
        String path=target.getRawPath();
        if (target.getRawQuery()!=null||target.getRawFragment()!=null||path==null||path.length()>420)return false;
        if(!path.matches("/(?:[A-Za-z0-9_-]+/){0,3}(?:posts?|topics?|threads?|discussions?|comments?|articles?|t|p|status)/[A-Za-z0-9_-]+(?:/[0-9]+)?/?"))return false;
        return !path.matches("(?i).*/(?:delete|remove|action|logout|admin|edit|settings|login|unsubscribe|new|moderate|buy|billing|auth|payment|confirm)(?:/.*)?");
    }
    static String key(String domain,String author) {
        return domain+"\u001f"+author.trim().replaceFirst("^@","").toLowerCase(Locale.ROOT).replaceAll("\\s+"," ");
    }
}
