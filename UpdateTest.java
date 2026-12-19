import com.sync30.extracteurmail.UpdatePolicy;
public class UpdateTest {
 public static void main(String[] args){
  yes(UpdatePolicy.newer("v1.5.0","1.3.0"));yes(UpdatePolicy.newer("v1.5.0","1.4.0"));
  no(UpdatePolicy.newer("v1.5.0","1.5.0"));
  yes(UpdatePolicy.assetAllowed("v1.5.0","Extracteur-Mail-1.5.0.apk",UpdatePolicy.ROOT+"v1.5.0/Extracteur-Mail-1.5.0.apk"));
  yes(UpdatePolicy.newer("v1.10.0","1.2.0"));yes(UpdatePolicy.newer("2.0","1.99.99"));
  no(UpdatePolicy.newer("v1.2.0","1.2"));no(UpdatePolicy.newer("1.1.9","1.2.0"));
  no(UpdatePolicy.newer("v1.3.0-beta","1.2.0"));no(UpdatePolicy.newer("invalid","1.2"));
  yes(UpdatePolicy.assetAllowed("v1.3.0","Extracteur-Mail-1.3.0.apk","https://github.com/Chasmet/Extracteur-mail/releases/download/v1.3.0/Extracteur-Mail-1.3.0.apk"));
  no(UpdatePolicy.assetAllowed("v1.3.0","evil.apk","https://github.com/Chasmet/Extracteur-mail/releases/download/v1.3.0/evil.apk"));
  no(UpdatePolicy.assetAllowed("v1.3.0","Extracteur-Mail-1.3.0.apk","https://evil.example/Extracteur-Mail-1.3.0.apk"));
  yes(UpdatePolicy.redirectAllowed("https://release-assets.githubusercontent.com/file?jwt=demo"));
  no(UpdatePolicy.redirectAllowed("http://github.com/file"));no(UpdatePolicy.redirectAllowed("https://github.com.evil.example/file"));
  no(UpdatePolicy.redirectAllowed("https://github.com@evil.example/file"));no(UpdatePolicy.redirectAllowed("https://github.com:8080/file"));
  yes("".equals(UpdatePolicy.requiredDigest("")));yes(UpdatePolicy.requiredDigest("sha256:abc")==null);
  yes(UpdatePolicy.requiredDigest("sha256:"+"a".repeat(64)).length()==64);
  System.out.println("OK: versions, sélection de l’APK officielle, redirections HTTPS, contrôle SHA-256.");
 }
 static void yes(boolean v){if(!v)throw new AssertionError();}
 static void no(boolean v){yes(!v);}
}
