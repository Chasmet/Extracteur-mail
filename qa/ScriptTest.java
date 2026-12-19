package com.sync30.extracteurmail;
public class ScriptTest {
 public static void main(String[] args) {
  System.out.println(ScanSession.script(true));
  System.out.println(ScanSession.script(false));
  System.out.println(ContactPolicy.visibleWhere());
 }
}
