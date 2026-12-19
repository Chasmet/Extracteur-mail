package com.sync30.extracteurmail;

import java.net.URI;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Only the address explicitly opened by the user; no DOM reading or website automation. */
public final class ReplyPolicy {
    private static final Pattern HANDLE=Pattern.compile("[A-Za-z0-9_]{1,15}");
    private static final Pattern POST=Pattern.compile("^/([A-Za-z0-9_]{1,15})/status/[0-9]+/?$");
    private ReplyPolicy(){}
    static URI valid(String url){
        try {
            URI u=new URI(url);
            String host=u.getHost();
            if(!"https".equalsIgnoreCase(u.getScheme())||u.getUserInfo()!=null||
               host==null||(u.getPort()!=-1&&u.getPort()!=443))return null;
            host=host.toLowerCase(Locale.ROOT);
            return host.equals("x.com")||host.equals("www.x.com")||host.equals("twitter.com")||
                host.equals("www.twitter.com")||host.equals("mobile.twitter.com")?u:null;
        }catch(Exception e){return null;}
    }
    public static boolean isX(String url){return valid(url)!=null;}
    public static String handle(String raw){
        if(raw==null)return "";
        String s=raw.trim();
        if(s.startsWith("@"))s=s.substring(1);
        return HANDLE.matcher(s).matches()?s.toLowerCase(Locale.ROOT):"";
    }
    public static String author(String url){
        URI u=valid(url);
        if(u==null||u.getRawPath()==null)return "";
        Matcher m=POST.matcher(u.getRawPath());
        return m.matches()?handle(m.group(1)):"";
    }
}
