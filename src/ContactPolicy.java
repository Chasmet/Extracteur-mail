package com.sync30.extracteurmail;

import java.util.Locale;

/** Même filtre pour les nouvelles entrées et les anciennes lignes, sans effacer la base. */
final class ContactPolicy {
    // demo.invalid est couvert par le suffixe .invalid. Une frontière de label est
    // nécessaire pour conserver par exemple les domaines se terminant par « contest ».
    private static final String[] RESERVED = {
        "invalid", "test", "example", "localhost", "example.org", "example.com", "example.net"
    };
    private static final String TRIM = " \t\r\n.";
    private static final String VISIBLE = buildWhere();

    private ContactPolicy() {}

    // Extract valide la syntaxe des adresses en amont. La source est le nom d’hôte.
    static boolean accepts(String mail, String source) {
        if (mail == null) return false;
        int at = mail.indexOf('@');
        if (at < 1 || at != mail.lastIndexOf('@')) return false;
        String domain = normalize(mail.substring(at + 1));
        return !domain.isEmpty() && !reserved(domain) && !reserved(normalize(source));
    }

    private static String normalize(String value) {
        if (value == null) return "";
        int start = 0, end = value.length();
        while (start < end && TRIM.indexOf(value.charAt(start)) >= 0) start++;
        while (end > start && TRIM.indexOf(value.charAt(end - 1)) >= 0) end--;
        return value.substring(start, end).toLowerCase(Locale.ROOT);
    }

    private static boolean reserved(String host) {
        for (String suffix : RESERVED) {
            if (host.equals(suffix) || host.endsWith("." + suffix)) return true;
        }
        return false;
    }

    static String visibleWhere() { return VISIBLE; }

    private static String buildWhere() {
        // La sous-requête calcule une seule fois les deux domaines normalisés par ligne.
        // Seules des constantes de cette classe entrent dans le SQL.
        StringBuilder sql = new StringBuilder(
            "(instr(mail,'@') > 1 AND (SELECT domain <> '.' AND instr(domain,'@') = 0");
        for (String suffix : RESERVED) {
            sql.append(" AND domain NOT GLOB '*.").append(suffix).append("'")
               .append(" AND host NOT GLOB '*.").append(suffix).append("'");
        }
        return sql.append(" FROM (SELECT '.' || lower(trim(substr(mail,instr(mail,'@')+1),'")
                .append(TRIM).append("')) AS domain, '.' || lower(trim(coalesce(source,''),'")
                .append(TRIM).append("')) AS host LIMIT 1)))").toString();
    }
}
