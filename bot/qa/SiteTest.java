package com.sync30.bot;
public class SiteTest {
    static int checks;
    static void yes(boolean v){if(!v)throw new AssertionError(checks);checks++;}
    public static void main(String[] args) {
        yes(Site.host("http://x.com").isEmpty());
        yes(Site.host("https://x.com@evil.example").isEmpty());
        yes(Site.host("https://abc.com:144").isEmpty());
        yes(Site.x("https://mobile.twitter.com/abc"));
        yes(!Site.x("https://x.com.example.com"));
        yes(Site.post("https://x.com/Jean/status/12345?a=b")[0].equals("@jean"));
        yes(Site.post("https://x.com/Jean/status/12345?a=b")[1].equals("12345"));
        yes(Site.post("https://exemple.net/Jean/status/12345")==null);
        yes(Site.post("https://x.com/i/status/12345")==null);
        yes(Site.key("x.com","@Alfa").equals(Site.key("x.com","alfa ")));
        yes(!Site.key("x.com","alfa").equals(Site.key("example.com","alfa")));
        yes(UpdatePolicy.newer("bot-v1.0.10","1.0.2"));
        yes(!UpdatePolicy.newer("bot-v1.0.0","1.0.1"));
        yes(!UpdatePolicy.newer("bot-v1.0.0","1.0.0"));
        yes(UpdatePolicy.assetAllowed("bot-v1.0.0","CHK-Bot-1.0.0.apk",UpdatePolicy.ROOT+"bot-v1.0.0/CHK-Bot-1.0.0.apk"));
        yes(!UpdatePolicy.assetAllowed("bot-v1.0.0","CHK-Bot-1.0.0.apk","https://evil.com/CHK-Bot-1.0.0.apk"));
        yes(!UpdatePolicy.redirectAllowed("https://github.com.evil.example"));
        yes(UpdatePolicy.requiredDigest("sha256:111111")==null);
        String root="https://forum.test/feed";
        yes(Site.discussion(root,"https://forum.test/t/nouveautes/123"));
        yes(Site.discussion(root,"https://forum.test/post/42"));
        yes(!Site.discussion(root,"https://forum.test/post/42?token=abc"));
        yes(!Site.discussion(root,"https://forum.test/post/delete"));
        yes(!Site.discussion(root,"https://forum.test/logout/post/42"));
        yes(!Site.discussion(root,"https://forum.test/logout"));
        yes(!Site.discussion(root,"https://forum.test/post/../admin"));
        yes(!Site.discussion(root,"https://example.com/post/42"));
        yes(!Site.discussion("https://x.com/","https://x.com/u/status/1"));
        System.out.println("Sites et canal de mise à jour · "+checks+" contrôles réussis");
    }
}
