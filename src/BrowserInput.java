package com.sync30.extracteurmail;

import java.net.URI;
import java.net.URLEncoder;
import java.util.Locale;

public final class BrowserInput {
    private BrowserInput(){}
    public static String resolve(String raw) {
        String s=raw==null?"":raw.trim();
        if(s.isEmpty())return "";
        String low=s.toLowerCase(Locale.ROOT);
        if(low.equals("x")||low.equals("twitter")||low.equals("https://x/"))return "https://x.com";
        if(low.matches("^(javascript|file|content|intent|data|about|ftp):.*"))return "";
        boolean explicit=low.startsWith("https://")||low.startsWith("http://");
        boolean host=!s.matches(".*\\s.*") && s.matches("(?i)[a-z0-9][a-z0-9.-]*\\.[a-z][a-z0-9-]*(?::[0-9]+)?(?:[/#?].*)?");
        if(explicit||host) {
            try {
                URI u=new URI(explicit?s:"https://"+s);
                if(u.getHost()==null||u.getUserInfo()!=null)return "";
                if(!"https".equalsIgnoreCase(u.getScheme())&&!"http".equalsIgnoreCase(u.getScheme()))return "";
                if("http".equalsIgnoreCase(u.getScheme()))return "https"+s.substring(4);
                return explicit?s:"https://"+s;
            } catch(Exception e){return "";}
        }
        try {return "https://www.google.com/search?q="+URLEncoder.encode(s,"UTF-8");}
        catch(Exception e){return "";}
    }
    public static boolean safeHttps(String raw){
        try{
            URI u=new URI(raw);
            return "https".equalsIgnoreCase(u.getScheme())&&u.getHost()!=null&&u.getUserInfo()==null;
        }catch(Exception e){return false;}
    }
}
