import com.sync30.extracteurmail.ReplyPolicy;
public class ReplyTest {
 public static void main(String[] args){
  check("alice",ReplyPolicy.author("https://x.com/Alice/status/123456?s=20"));
  check("alice",ReplyPolicy.author("https://twitter.com/ALICE/status/1"));
  check("alice",ReplyPolicy.handle(" @ALICE "));
  check("",ReplyPolicy.handle("@user name"));check("",ReplyPolicy.handle("evil<script>"));
  check("",ReplyPolicy.author("https://x.com.evil.example/alice/status/1"));
  check("",ReplyPolicy.author("https://x.com@evil.example/alice/status/1"));
  check("",ReplyPolicy.author("https://x.com/search?q=alice"));
  check("",ReplyPolicy.author("https://x.com/i/web/status/1"));
  check("",ReplyPolicy.author("https://x.com/alice/status/1/likes"));
  check("",ReplyPolicy.author("https://x.com:444/alice/status/1"));
  check("",ReplyPolicy.author("https://x.com/%61lice/status/1"));
  System.out.println("OK : auteur issu d'un lien X de post et normalisation anti-doublons.");
 }
 static void check(String expected,String got){if(!expected.equals(got))throw new AssertionError(expected+" != "+got);}
}
