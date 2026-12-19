import com.sync30.extracteurmail.Extract;
public class Test {
 public static void main(String[] args){
  String html="Test@exemple.fr test@exemple.fr <a href='mailto:contact@exemple.org?subject=info'>contact</a> pro [at] exemple [dot] net invalid@localhost a..b@cc.org";
  String got=Extract.parse(html).toString();
  if(!got.equals("[test@exemple.fr, pro@exemple.net, contact@exemple.org]"))throw new AssertionError(got);
  if(!Extract.parse("Personne").isEmpty())throw new AssertionError();
  if(!Extract.csv("a\"b").equals("\"a\"\"b\""))throw new AssertionError();
  StringBuilder s=new StringBuilder();
  for(int n=0;n<10000;n++)s.append("bureau"+n+"@exemple.fr\n");
  if(Extract.parse(s.toString()).size()!=10000)throw new AssertionError();
  System.out.println("OK: 10000 adresses fictives, doublons, mailto, notation masquée, CSV");
 }
}
