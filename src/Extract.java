package com.sync30.extracteurmail;

import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;

public final class Extract {
    private Extract() {}

    // Format ASCII courant. Ne pas tronquer une adresse internationale en une autre adresse.
    private static final String LABEL = "[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?";
    private static final String ADDRESS = "[a-zA-Z0-9][a-zA-Z0-9._%+'-]{0,63}@(?:"
            + LABEL + "\\.){1,125}[a-zA-Z]{2,63}";
    private static final String WORD = "\\p{L}\\p{M}\\p{N}_@-";
    private static final Pattern RECIPIENT = Pattern.compile(ADDRESS);
    private static final Pattern TEXT = Pattern.compile(
            "(?i:mailto:)[^\\s<>\"]+|(?<![.%+" + WORD + "])(" + ADDRESS + ")"
            + "(?![" + WORD + "]|\\.+[" + WORD + "])");
    private static final Pattern AT = Pattern.compile("(?i)(?<!\\s)\\s*(?:\\[at\\]|\\(at\\)|\\(@\\))\\s*");
    private static final Pattern DOT = Pattern.compile("(?i)(?<!\\s)\\s*(?:\\[dot\\]|\\(dot\\))\\s*");

    public static Set<String> parse(String html) {
        if (html == null || html.isEmpty()) return new LinkedHashSet<>();
        Element doc = Jsoup.parseBodyFragment(html).body();
        doc.select("script,style,noscript,template,[hidden]").remove();
        Set<String> emails = parseText(doc.text());
        for (Element link : doc.select("a[href]")) {
            String uri = link.attr("href").trim();
            if (uri.regionMatches(true, 0, "mailto:", 0, 7)) addMailto(emails, uri);
        }
        return emails;
    }

    /** Texte collé par l’utilisateur, sans interprétation de balises ni d’entités HTML. */
    public static Set<String> parseText(String text) {
        Set<String> emails = new LinkedHashSet<>();
        if (text == null || text.isEmpty()) return emails;
        text = text.replace('\u00a0',' ').replace('\u202f',' ');
        if (text.indexOf('[') >= 0 || text.indexOf('(') >= 0) {
            text = DOT.matcher(AT.matcher(text).replaceAll("@")).replaceAll(".");
        }
        Matcher m = TEXT.matcher(text);
        while (m.find()) {
            String address = m.group(1);
            if (address != null) add(emails, address);
            else {
                String link = m.group();
                int end = link.length();
                while (end > 7 && ".'])".indexOf(link.charAt(end - 1)) >= 0) end--;
                addMailto(emails, link.substring(0, end));
            }
        }
        return emails;
    }

    private static void addMailto(Set<String> emails, String uri) {
        // Ignorer objet, corps, copie, copie cachée et fragment avant le décodage.
        int end = uri.length();
        for (int i = 7; i < end; i++) {
            if (uri.charAt(i) == '?' || uri.charAt(i) == '#') {
                end = i;
                break;
            }
        }
        for (String raw : uri.substring(7, end).split("[,;]")) {
            try {
                // Dans le chemin d’un URI mailto, un + littéral reste un +.
                String decoded = URLDecoder.decode(raw.replace("+", "%2B"), "UTF-8");
                if (decoded.indexOf('\r') >= 0 || decoded.indexOf('\n') >= 0) continue;
                for (String recipient : decoded.split("[,;]")) {
                    String address = recipient.trim();
                    if (RECIPIENT.matcher(address).matches()) add(emails, address);
                }
            } catch (IllegalArgumentException ignored) {
                // Encodage % incomplet pour ce destinataire. Traiter les suivants.
            } catch (UnsupportedEncodingException impossible) {
                throw new AssertionError(impossible);
            }
        }
    }

    private static void add(Set<String> emails, String address) {
        if (address.length() <= 254 && !address.contains("..") && !address.contains(".@"))
        {
            String normalized = address.toLowerCase(Locale.ROOT);
            if (PublicTld.recognized(normalized)) emails.add(normalized);
        }
    }

    public static String csv(String val) { return "\""+val.replace("\"","\"\"")+"\""; }
}
