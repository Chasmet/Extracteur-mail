import com.sync30.extracteurmail.Extract;
import java.util.Arrays;
import java.util.Set;

public class Test {
    private static void check(Set<String> actual, String... expected) {
        if (!Arrays.equals(actual.toArray(), expected))
            throw new AssertionError(Arrays.toString(expected) + " attendu, obtenu " + actual);
    }

    public static void main(String[] args) {
        String html = "Test@exemple.fr test@exemple.fr <a href='mailto:contact@exemple.org?subject=info'>contact</a> "
                + "pro [at] exemple [dot] net invalid@localhost a..b@cc.org";
        check(Extract.parse(html), "test@exemple.fr", "pro@exemple.net", "contact@exemple.org");
        check(Extract.parse("Personne"));
        if (!Extract.csv("a\"b").equals("\"a\"\"b\"")) throw new AssertionError();

        check(Extract.parse("<a href='MAILTO:Info+Pro%40EXAMPLE.org,Promo%2BParis%40example.org;"
                + "sales@example.org?cc=copy@example.org&amp;body=other@example.org'>Écrire</a>"
                + "<a href='mailto:info+pro@example.org#private@example.org'>Même adresse</a>"),
                "info+pro@example.org", "promo+paris@example.org", "sales@example.org");
        check(Extract.parse("<a href='mailto:broken%ZZ@example.org,ok%40example.org%2Cinfo@example.fr'>Contact</a>"
                + "<a href='mailto:hello@example.org%0D%0Acc%3Aextra@example.org'>Ignorer</a>"
                + "<a href='mailto:?bcc=private@example.org'>Ignorer</a>"),
                "ok@example.org", "info@example.fr");
        check(Extract.parse("<p>first@example.org</p><p>second@EXAMPLE.org</p>"
                + "<div hidden>hidden@example.org</div><script>hidden@example.org</script>"
                + "<a href='https://example.org/?user=hidden@example.org'>Détails</a>"),
                "first@example.org", "second@example.org");
        check(Extract.parseText("Équipe <PRO+tag@example.fr>, pro+TAG@example.fr\n"
                + "adresse (at) exemple (dot) fr. mailto:ok%40example.org?cc=absent@example.org"),
                "pro+tag@example.fr", "adresse@exemple.fr", "ok@example.org");
        check(Extract.parseText("nepasdecoder&#64;example.fr ni <b>rémi@example.fr</b>"));
        check(Extract.parseText("(mailto:o'neil@example.org). mailto:a@example.org?cc=o'neil@example.net"),
                "o'neil@example.org", "a@example.org");
        check(Extract.parseText("émilie@example.org re\u0301mi@example.org user@exemple.fré "
                + "a@@test.org bad.@example.fr .bad@example.fr a@bad-.org a@-bad.org "
                + "x@example.fr.99 y@example.fr..com z@example.fr_invalid bad@localhost"));
        check(Extract.parseText("contact (@) exemple [dot] fr"),"contact@exemple.fr");
        check(Extract.parseText("contact\u00a0(@)\u202fexemple [dot] fr"),"contact@exemple.fr");
        check(Extract.parseText("roman@exemple.introuvable contact@exemple.frSUITE"));
        check(Extract.parseText(null));
        check(Extract.parseText(""));
        String big = new String(new char[64]).replace('\0', 'a');
        check(Extract.parseText(big+"@example.org a"+big+"@example.org x@"+big+".org"), big+"@example.org");
        String label = big.substring(1);
        check(Extract.parseText("a@"+label+"."+label+"."+label+"."+label));

        StringBuilder s = new StringBuilder();
        for (int n=0; n<10000; n++) s.append("bureau").append(n).append("@exemple.fr\n");
        if (Extract.parse(s.toString()).size()!=10000) throw new AssertionError();
        if (Extract.parseText(s.toString()).size()!=10000) throw new AssertionError();
        System.out.println("OK : 10 000 adresses fictives, texte, HTML, doublons, mailto, accents, limites et CSV");
    }
}
