import com.sync30.extracteurmail.BrowserInput;
public class BrowserTest {
 public static void main(String[] args){
  check("https://google.com",BrowserInput.resolve("google.com"));
  check("https://x.com",BrowserInput.resolve("http://x.com"));
  check("https://x.com",BrowserInput.resolve("x"));
  check("https://www.google.com/search?q=rap+fran%C3%A7ais",BrowserInput.resolve("rap français"));
  check("https://www.tiktok.com/@demo",BrowserInput.resolve("www.tiktok.com/@demo"));
  check("",BrowserInput.resolve("javascript:alert(1)"));
  check("",BrowserInput.resolve("https://user:password@x.com"));
  check("",BrowserInput.resolve("file:///data/local"));
  check("",BrowserInput.resolve("https://"));
  check("",BrowserInput.resolve(""));
  if(!BrowserInput.safeHttps("https://example.org")||BrowserInput.safeHttps("file:///tmp")||BrowserInput.safeHttps("https://a@b.fr"))throw new AssertionError();
  System.out.println("OK: recherches Google, URL HTTPS, liens sociaux et sécurité URL.");
 }
 static void check(String a,String b){if(!a.equals(b))throw new AssertionError("Attendu="+a+" obtenu="+b);}
}
