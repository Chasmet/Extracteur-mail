package com.sync30.bot;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Moteur local sans état. matches("jeux Android, football -pub", texte) exige les deux
 * premiers mots OU football et exclut « pub » dans les deux cas. Les guillemets imposent
 * une expression contiguë. Une consigne vide accepte tout texte sans refus explicite.
 * Les préfixes « Réponds en anglais » et « Réponds en français » choisissent la
 * langue des suggestions automatiques. Modèles et exemples gardent leur formulation.
 *
 * draft(consigne, modele, auteur, texte, exemples) applique le modèle s'il est renseigné.
 * Sinon, il compare le texte aux exemples fournis par l'utilisateur, une paire par ligne
 * (ex. « prix de la version Android => Bonjour {auteur}, quel pays ? »), puis propose
 * à défaut une question ou un remerciement selon le sujet. {auteur} et {sujet} sont
 * remplacés une seule fois. L'appelant conserve les exemples et décide de l'envoi.
 * Aucun réseau, aucun stockage interne, aucune interprétation de commandes dans le texte.
 */
public final class ReplyEngine {
    private ReplyEngine() {}

    private static final Pattern MARKS = Pattern.compile("\\p{M}+");
    private static final Pattern SEP = Pattern.compile("[^\\p{L}\\p{N}]+");
    private static final Pattern LINK = Pattern.compile("(?i)(?:https?://|www\\.)\\S+|(?:^|\\s)@[\\p{L}\\p{N}_]+");
    private static final Pattern EXCLUDE = Pattern.compile("(?<!\\S)-(?:\"([^\"]+)\"|([\\p{L}\\p{N}_]+))");
    private static final Pattern QUOTE = Pattern.compile("\"([^\"]+)\"");
    private static final Pattern CHOICES = Pattern.compile("[,;\\n|]+|\\s+(?:ou|or)\\s+", Pattern.CASE_INSENSITIVE);
    private static final Pattern LANG = Pattern.compile(
        "^(?:r[eé]pond(?:s|re|ez)? en (anglais|fran[cç]ais)|reply in (english|french))(?:[\\s,:-]+|$)");
    private static final Pattern TOKEN = Pattern.compile("\\{(auteur|sujet)\\}");
    private static final Pattern CONTROL = Pattern.compile("[\\p{Cc}\\p{Cf}]");
    private static final Pattern REFUSAL = Pattern.compile(
        "\\b(?:ne (?:me )?(?:contacte[rz]?|repond[sz]?|repondez|sollicite[rz]?|ecri(?:s|vez)) (?:plus|pas)|"+
        "pas de (?:pub|publicite|demarchage|messages? prives?)|desabonne[rz]? moi|"+
        "no (?:ads|spam|dms|replies|solicitation)|(?:do not|don t|dont|stop) (?:contact(?:ing)?|messag(?:e|ing)|reply(?:ing)?|dm)(?: me| to me)?|"+
        "unsubscribe|opt out)\\b");
    private static final Set<String> IGNORED = words(
        "a au aux avec c ce ces cet cette ceux d dans de des du en et est il ils je j la le les l leur ma me mes mon " +
        "n nous on ont par pas pour qu que qui s se sur tu un une vos vous ton ta tes y ca c est ce sont ou comme " +
        "repond reponds repondre repondez parle parlent parlant concernant cherche chercher recherche trouve trouver " +
        "message messages commentaire commentaires publication publications post posts uniquement seulement sujet sujets mot mots cles " +
        "tous toutes tout texte desole stp merci bonjour salut bonsoir svp peux peut est existe possible " +
        "i it its is as are be for if with to of from this an the in on about or and that here there what when how " +
        "do does where you your my we our has have can could would am at only find search reply respond comments " +
        "comment messages message please hello hi thanks thank");
    private static final Set<String> FR = words("bonjour salut bonsoir merci je ai vous tu ou est le la des les un une dans avec pour du sur voulez comment quand quelle quel peut pas votre mes mon prix telecharger marche fonctionne jeu jeux musique");
    private static final Set<String> EN = words("hi hello good thanks thank what how where why when the this that my you your it to on of with for a is are has have does do can please works working cost price download game games music");
    private static final Map<String,String> TERMS = new HashMap<>();
    static {
        group("jeu jeux game games gaming");
        group("football foot soccer");
        group("app apps appli applis application applications logiciel logiciels software");
        group("musique music musical chanson chansons song songs morceau morceaux");
        group("video videos clip clips");
        group("photo photos image images picture pictures");
        group("langue langues language languages");
        group("ia ai");
        group("mobile smartphone smartphones telephone telephones phone phones");
        group("prix tarif tarifs coute coutez cout price prices cost costs pricing");
        group("gratuit gratuite gratuits gratuites free");
        group("telecharger telechargement telecharge download downloading");
        group("installer installation installe install installing");
        group("lien liens link links");
        group("aide aider help support");
        group("bug bugs erreur erreurs error errors plantage plante crash crashes crashing probleme problemes problem problems issue issues");
        group("version versions");
        group("maj update updates");
        group("rap rappeur rappeurs rapper rappers");
    }
    private static Set<String> words(String line) {
        return new HashSet<>(Arrays.asList(line.split(" ")));
    }
    private static void group(String terms) {
        String[] parts = terms.split(" ");
        for (String part : parts) TERMS.put(part, parts[0]);
    }
    private static String safe(String s) { return s == null ? "" : s; }
    private static String normalize(String s) {
        String low = Normalizer.normalize(safe(s).toLowerCase(Locale.ROOT), Normalizer.Form.NFD);
        return SEP.matcher(MARKS.matcher(low).replaceAll("")).replaceAll(" ").trim();
    }
    private static String canonical(String word) {
        String key = TERMS.get(word);
        return key == null ? word : key;
    }
    private static Set<String> bag(String normalized, boolean filter) {
        Set<String> out = new HashSet<>();
        for (String w : normalized.split(" ")) {
            if (!w.isEmpty() && (!filter || !IGNORED.contains(w))) out.add(canonical(w));
        }
        return out;
    }
    private static boolean contains(String sentence, String phrase) {
        return !phrase.isEmpty() && (" " + sentence + " ").contains(" " + phrase + " ");
    }
    private static String cleanPost(String text) {
        return normalize(LINK.matcher(safe(text)).replaceAll(" "));
    }
    private static boolean refused(String normalized) {
        return normalized.isEmpty() || normalized.equals("stop") || REFUSAL.matcher(normalized).find();
    }
    // Garder les séparateurs à l'intérieur des guillemets.
    private static ArrayList<String> alternatives(String q) {
        ArrayList<String> clauses = new ArrayList<>();
        Matcher cuts = CHOICES.matcher(q);
        int start = 0, pos = 0;
        boolean inside = false;
        while (cuts.find()) {
            while (pos < cuts.start()) if (q.charAt(pos++) == '"') inside = !inside;
            if (!inside) {
                clauses.add(q.substring(start, cuts.start()));
                start = cuts.end();
            }
        }
        clauses.add(q.substring(start));
        return clauses;
    }

    public static boolean matches(String instruction, String post) {
        String line = cleanPost(post);
        if (refused(line)) return false;
        String q = LANG.matcher(safe(instruction).trim().toLowerCase(Locale.ROOT)).replaceFirst("")
            .replace('«','"').replace('»','"').replace('“','"').replace('”','"');
        if (q.isEmpty()) return true;
        Set<String> tokens = bag(line, false);
        Matcher ex = EXCLUDE.matcher(q);
        while (ex.find()) {
            if (ex.group(1) != null ? contains(line, normalize(ex.group(1))) :
                tokens.contains(canonical(normalize(ex.group(2))))) return false;
        }
        q = ex.replaceAll(" ").trim();
        if (q.isEmpty()) return true;
        for (String clause : alternatives(q)) {
            Matcher phrases = QUOTE.matcher(clause);
            boolean valid = true, quoted = false;
            while (phrases.find()) {
                quoted = true;
                if (!contains(line, normalize(phrases.group(1)))) { valid = false; break; }
            }
            if (!valid) continue;
            String rest = normalize(phrases.replaceAll(" "));
            Set<String> terms = bag(rest, true);
            if (terms.isEmpty() && !quoted) {
                if (contains(line, rest)) return true;
            } else if (tokens.containsAll(terms)) return true;
        }
        return false;
    }

    private static boolean english(String text) {
        int score = 0;
        for (String w : text.split(" ")) {
            if (EN.contains(w)) score++;
            if (FR.contains(w)) score--;
        }
        return score > 0;
    }
    private static boolean any(Set<String> set, String terms) {
        for (String term : terms.split(" ")) if (set.contains(term)) return true;
        return false;
    }
    private static String topic(Set<String> set, boolean en) {
        if (set.contains("jeu")) return set.contains("android") ? (en ? "Android games" : "les jeux Android") : (en ? "gaming" : "les jeux");
        if (set.contains("football")) return en ? "football" : "le football";
        if (set.contains("musique") || set.contains("rap")) return en ? "music" : "la musique";
        if (set.contains("video")) return en ? "video" : "la vidéo";
        if (set.contains("photo")) return en ? "images" : "les images";
        if (set.contains("langue")) return en ? "languages" : "les langues";
        if (set.contains("ia")) return en ? "AI" : "l’IA";
        if (set.contains("android")) return "Android";
        if (set.contains("ios")) return "iOS";
        if (set.contains("app")) return en ? "the app" : "l’application";
        if (set.contains("maj")) return en ? "the update" : "la mise à jour";
        if (set.contains("prix")) return en ? "pricing" : "le tarif";
        if (set.contains("bug")) return en ? "the issue" : "ce problème";
        return en ? "this topic" : "ce sujet";
    }
    private static boolean negative(String line) {
        return any(bag(line, false), "pas jamais impossible not never cannot no non sans bug") ||
                contains(line,"doesn t") || contains(line,"can t") || contains(line,"won t");
    }
    // Ne jamais réutiliser un exemple sur le seul partage d'un mot banal.
    private static String best(String line, String examples) {
        if (examples == null || examples.trim().isEmpty()) return "";
        Set<String> target = bag(line, true);
        boolean neg = negative(line);
        double bestScore = 0.0;
        String answer = "";
        for (String row : examples.split("\\r?\\n")) {
            int p = row.indexOf("=>");
            if (p < 1) continue;
            String source = cleanPost(row.substring(0,p));
            String reply = row.substring(p+2).trim();
            if (source.isEmpty() || reply.isEmpty()) continue;
            if (source.equals(line)) return reply;
            if (neg != negative(source)) continue;
            Set<String> from = bag(source, true);
            int common = 0;
            for (String term : from) if (target.contains(term)) common++;
            if (common < 2) continue;
            double score = 2.0 * common / (from.size() + target.size());
            if (score >= 0.70 && score > bestScore) { bestScore = score; answer = reply; }
        }
        return answer;
    }
    private static String suggest(String text, String line, Set<String> terms, boolean en) {
        if (terms.contains("bug") || contains(line,"ne marche pas") || contains(line,"ne fonctionne pas") ||
            contains(line,"doesn t work") || contains(line,"not working")) {
            return en ? "At what step does it fail, and what message do you see?" :
                "À quelle étape ça bloque et quel message s’affiche ?";
        }
        if (any(terms,"prix gratuit")) return en ? "Which version and country are you asking about?" :
            "Pour quelle version et dans quel pays souhaites-tu connaître le tarif ?";
        if (any(terms,"lien installer telecharger")) {
            if (any(terms,"android ios")) {
                String os = terms.contains("android") ? "Android" : "iOS";
                return en ? "Which app are you looking for on " + os + "?" :
                    "Quelle application cherches-tu sur " + os + " ?";
            }
            return en ? "Which device do you want to use?" : "Sur quel appareil souhaites-tu l’utiliser ?";
        }
        if (any(terms,"bravo merci super excellent top remercier thanks great awesome love") && !negative(line))
            return en ? "Thank you! What did you like most?" : "Merci ! Qu’est-ce qui t’a le plus plu ?";
        if (terms.contains("football")) return en ? "Which team are you following this season?" : "Quelle équipe suis-tu cette saison ?";
        if (terms.contains("musique") || terms.contains("rap"))
            return en ? "Which track would you recommend first?" : "Quel morceau tu conseillerais d’écouter en premier ?";
        if (terms.contains("jeu")) return en ? "What kind of gameplay do you enjoy most?" :
            "Quel style de jeu préfères-tu ?";
        if (terms.contains("langue")) return en ? "Which language would you like to practise?" : "Quelle langue souhaites-tu pratiquer ?";
        if (terms.contains("video")) return en ? "Which video format do you use most?" : "Quel format vidéo utilises-tu le plus ?";
        if (text.indexOf('?') >= 0) return en ? "Could you give an example to clarify the question?" :
            "Tu peux donner un exemple pour préciser ta question ?";
        return en ? "What matters most to you about {sujet}?" : "Sur {sujet}, quel point compte le plus pour toi ?";
    }
    public static String draft(String instruction, String template, String author, String post, String examples) {
        String line = cleanPost(post);
        if (refused(line)) return "";
        Set<String> terms = bag(line, false);
        Matcher language = LANG.matcher(safe(instruction).trim().toLowerCase(Locale.ROOT));
        boolean en = language.find() ? ("anglais".equals(language.group(1)) || "english".equals(language.group(2))) :
            english(line);
        String reply = safe(template).trim();
        if (reply.isEmpty()) reply = best(line, examples);
        if (reply.isEmpty()) reply = suggest(post, line, terms, en);
        String person = CONTROL.matcher(safe(author)).replaceAll(" ").trim();
        String subject = topic(terms,en);
        Matcher slots = TOKEN.matcher(reply);
        StringBuffer out = new StringBuffer();
        while (slots.find()) {
            String value = slots.group(1).equals("auteur") ? person : subject;
            slots.appendReplacement(out, Matcher.quoteReplacement(value));
        }
        slots.appendTail(out);
        return out.toString().trim();
    }
}
