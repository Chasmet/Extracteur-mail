package com.sync30.bot;

import java.net.URI;
import java.util.Locale;

public final class UpdatePolicy {
 public static final String API="https://api.github.com/repos/Chasmet/Extracteur-mail/releases/latest";
 public static final String ROOT="https://github.com/Chasmet/Extracteur-mail/releases/download/";
 public static final long MAX_APK=150L*1024L*1024L;
 private UpdatePolicy(){}
 public static String version(String tag){
  if(tag==null)return "";
  if(tag.startsWith("bot-v"))tag=tag.substring(4);
  String v=tag.startsWith("v")?tag.substring(1):tag;
  return v.matches("[0-9]{1,9}(\\.[0-9]{1,9}){1,2}")?v:"";
 }
 public static boolean newer(String candidate,String current){
  String a=version(candidate),b=version(current);
  if(a.isEmpty()||b.isEmpty())return false;
  String[] x=a.split("\\."),y=b.split("\\.");
  for(int n=0;n<3;n++){long i=n<x.length?Long.parseLong(x[n]):0,j=n<y.length?Long.parseLong(y[n]):0;if(i!=j)return i>j;}
  return false;
 }
 public static String assetName(String tag){String v=version(tag);return v.isEmpty()?"":"CHK-Bot-"+v+".apk";}
 public static boolean assetAllowed(String tag,String name,String url){
  String valid=assetName(tag);
  return !valid.isEmpty()&&name.equals(valid)&&url.equals(ROOT+tag+"/"+valid);
 }
 public static boolean redirectAllowed(String raw){
  try{
   URI u=new URI(raw);String h=u.getHost();
   if(h==null||!"https".equalsIgnoreCase(u.getScheme())||u.getUserInfo()!=null||(u.getPort()!=-1&&u.getPort()!=443))return false;
   h=h.toLowerCase(Locale.ROOT);
   return h.equals("github.com")||h.equals("release-assets.githubusercontent.com")||h.equals("objects.githubusercontent.com")||h.equals("github-releases.githubusercontent.com");
  }catch(Exception e){return false;}
 }
 public static String requiredDigest(String value){
  if(value==null||value.isEmpty())return "";
  return value.matches("(?i)sha256:[0-9a-f]{64}")?value.substring(7).toLowerCase(Locale.ROOT):null;
 }
}

