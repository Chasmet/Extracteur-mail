package com.sync30.bot;

/** Offline X policy tests. No credentials, web requests or Android runtime required.
 * javac -d /tmp/x-test XRule.java qa/XInboxTest.java && java -cp /tmp/x-test com.sync30.bot.XInboxTest
 * XRule.java is the plain-Java class at the end of XInbox.java including its package statement.
 */
public final class XInboxTest {
    private static int checked;
    private static void test(boolean ok) {
        checked++;
        if (!ok) throw new AssertionError("XRule #"+checked);
    }
    public static void main(String[] args) {
        test(XRule.valid("compte_1","INFO42","Voici la réponse"));
        test(!XRule.valid("compte-1","INFO42","Bonjour"));
        test(!XRule.valid("compte_1","INFO42","Bonjour @tiers"));
        test(!XRule.valid("compte_1","INFO42","Bonjour ＠tiers"));
        test(!XRule.valid("compte_1","STOP","Non"));
        test(!XRule.valid("compte_1","X","Non"));
        test(!XRule.valid("compte_1","INFO42","   "));
        test(XRule.request("compte_1","INFO42","@Compte_1   info42"));
        test(!XRule.request("compte_1","INFO42","@quelquun INFO42"));
        test(!XRule.request("compte_1","INFO42","@compte_1 INFO42 @tiers"));
        test(!XRule.request("compte_1","INFO42","@compte_1 je ne veux pas INFO42"));
        test(!XRule.request("compte_1","INFO42","RT @compte_1 INFO42"));
        test(!XRule.request("compte_1","INFO42","@compte_1 INFO42 STOP"));
        test(!XRule.request("compte_1","INFO42","INFO42"));
        test(XRule.refusal("@compte_1 Stop !"));
        test(XRule.refusal("@compte_1 DÉSABONNEMENT"));
        test(XRule.refusal("arrêt"));
        test(XRule.refusal("Unsubscribe"));
        test(!XRule.refusal("@stopbot INFO42"));
        test(!XRule.id("undefined"));
        test(!XRule.id("0"));
        test(XRule.id("1234567890123456789"));
        test(!XRule.id("12345678901234567890"));
        for (int i=0;i<8;i++) test(XRule.allowed((i&1)!=0,(i&2)!=0,(i&4)!=0)==(i==0));
        System.out.println("XInbox offline: "+checked+" checks OK");
    }
}
