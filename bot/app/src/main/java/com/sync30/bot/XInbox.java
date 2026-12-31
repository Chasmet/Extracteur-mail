package com.sync30.bot;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.os.Build;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.text.InputFilter;
import android.text.InputType;
import android.util.Base64;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.net.ssl.HttpsURLConnection;

/**
 * Foreground, one-shot X API client. All network calls use a user-supplied OAuth2
 * user-context access token. Never shares cookies, redirects or API content with the WebView.
 */
public final class XInbox {
    private static final AtomicBoolean BUSY = new AtomicBoolean();
    private static volatile String memoryToken = "";
    private final Activity host;
    private final SharedPreferences db;
    private static final String SUFFIX = "\nPour arrêter, réponds STOP.";
    private static final int LIMIT = 3;

    public XInbox(Activity host) {
        this.host = host;
        db = host.getSharedPreferences("x_inbox_v1", Activity.MODE_PRIVATE);
    }

    private EditText field(LinearLayout parent, String hint, String text, int limit) {
        EditText e = new EditText(host);
        e.setSingleLine(true);
        e.setHint(hint);
        e.setContentDescription(hint);
        e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(limit)});
        e.setText(text);
        parent.addView(e);
        return e;
    }

    private TextView label(LinearLayout parent, String text) {
        TextView v = new TextView(host);
        v.setText(text);
        v.setTextSize(15);
        v.setPadding(0,12,0,6);
        parent.addView(v);
        return v;
    }

    private Button button(LinearLayout box, String text) {
        Button b = new Button(host);
        b.setAllCaps(false);
        b.setText(text);
        box.addView(b);
        return b;
    }

    public void settings() {
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = Math.round(18 * host.getResources().getDisplayMetrics().density);
        box.setPadding(p,0,p,p);
        ScrollView scroll = new ScrollView(host);
        scroll.addView(box);
        label(box,"API X · Les lectures et publications peuvent être facturées par X. Utilise un jeton OAuth 2 utilisateur avec tweet.read, users.read et tweet.write. Renouvelle-le à son expiration.");
        EditText user = field(box,"Ton @compte X",db.getString("name",""),16);
        boolean saved = Build.VERSION.SDK_INT >= 23 ? db.contains("token") : !memoryToken.isEmpty();
        EditText token = field(box,saved ? "Jeton enregistré · laisser vide pour le garder" : "Jeton utilisateur X", "",4096);
        token.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        token.setSaveEnabled(false);
        if (Build.VERSION.SDK_INT >= 26) {
            token.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
            token.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        }
        label(box,Build.VERSION.SDK_INT >= 23 ? "Jeton chiffré sur cet appareil avec Android Keystore." : "Le jeton restera uniquement en mémoire pendant cette session.");
        label(box,"Annonce le déclencheur et la réponse automatique sur ton compte. Seule la demande exacte « @toncompte CODE » est acceptée. Choisis un code distinctif de 4 à 32 lettres ou chiffres.");
        EditText code = field(box,"Code de la demande",db.getString("code",""),32);
        EditText body = field(box,"Ta réponse sans autre @mention",db.getString("body",""),110);
        body.setSingleLine(false);
        body.setMinLines(2);
        body.setMaxLines(5);
        label(box,"La réponse se terminera par « Pour arrêter, réponds STOP. » Une seule réponse par personne sur cet appareil. Trois envois maximum par lancement.");
        CheckBox opt = new CheckBox(host);
        opt.setText("J’ai annoncé la règle et obtenu les autorisations requises, notamment celle de X pour une campagne de marque, d’éditeur ou d’annonceur.");
        box.addView(opt);
        Button save = button(box,"Enregistrer sans publier");
        Button run = button(box,"Lancer les réponses publiques");
        Button forget = button(box,"Retirer le jeton");
        TextView report = label(box,db.getString("report","Aucun envoi. Seules les demandes reçues après l’enregistrement de cette règle seront traitées."));
        report.setTextIsSelectable(true);
        AlertDialog dialog = new AlertDialog.Builder(host).setTitle("Mentions reçues sur X").setView(scroll).setNegativeButton("Fermer",null).create();
        dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        AtomicBoolean stopped = new AtomicBoolean();
        dialog.setOnDismissListener(d -> {stopped.set(true); token.setText("");});
        forget.setOnClickListener(v -> {
            if (BUSY.get()) return;
            memoryToken = "";
            token.setText("");
            if (db.edit().remove("token").remove("iv").commit()) {
                token.setHint("Jeton utilisateur X");
                report.setText("Jeton retiré. L’historique des refus et des réponses reste sur le téléphone.");
            } else report.setText("Impossible de confirmer la suppression du jeton.");
        });
        View.OnClickListener action = v -> {
            boolean publish = v == run;
            String name = user.getText().toString().trim().replaceFirst("^@","").toLowerCase(Locale.US);
            String key = code.getText().toString().trim().toUpperCase(Locale.US);
            String msg = body.getText().toString().trim();
            String supplied = token.getText().toString().trim();
            if (!XRule.valid(name,key,msg)) {
                report.setText("Vérifie le compte, le code (hors STOP) et la réponse. N’ajoute pas de @mention.");
                return;
            }
            if (publish && !opt.isChecked()) {
                report.setText("Vérifie les conditions et coche la case avant tout envoi.");
                return;
            }
            if (publish && (!name.equals(db.getString("name","")) || !key.equals(db.getString("code","")) || !msg.equals(db.getString("body","")) || !db.contains("enabled"))) {
                report.setText("Enregistre la règle d’abord, puis lance la mission quand tu as reçu de nouvelles demandes.");
                return;
            }
            if (!BUSY.compareAndSet(false,true)) {report.setText("Une opération est déjà en cours.");return;}
            for (View control : new View[]{save,run,forget,token,user,code,body,opt}) control.setEnabled(false);
            token.setText("");
            report.setText(publish ? "Lecture des mentions… Fermer interrompt la suite. Un envoi en cours peut aboutir." : "Enregistrement local…");
            new Thread(() -> {
                String result;
                StringBuilder log = new StringBuilder();
                try {
                    String auth = credentials(supplied);
                    if (!publish) {
                        SharedPreferences.Editor edit = db.edit();
                        if (!name.equals(db.getString("name","")) || !key.equals(db.getString("code","")) || !msg.equals(db.getString("body","")) || !db.contains("enabled"))
                            edit.putString("enabled",utc(System.currentTimeMillis()+1000));
                        persist(edit.putString("name",name).putString("code",key).putString("body",msg));
                        result = "Règle enregistrée. Demande exacte attendue depuis son activation : @"+name+" "+key+". Aucun envoi.";
                    } else {
                        execute(name,key,msg,auth,stopped,dialog,log);
                        result = log.toString();
                    }
                } catch (Notice e) {
                    result = log.toString()+e.getMessage();
                } catch (Exception e) {
                    result = log.toString()+"Opération interrompue. Vérifie le réseau, le jeton et le stockage. Aucun renvoi automatique.";
                }
                if (publish) db.edit().putString("report",result).apply();
                BUSY.set(false);
                String output = result;
                host.runOnUiThread(() -> {
                    if (stopped.get() || host.isDestroyed()) return;
                    for (View control : new View[]{save,run,forget,token,user,code,body,opt}) control.setEnabled(true);
                    if (db.contains("token") || !memoryToken.isEmpty()) token.setHint("Jeton enregistré · laisser vide pour le garder");
                    opt.setChecked(false);
                    report.setText(output);
                    scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
                });
            },"XInbox").start();
        };
        save.setOnClickListener(action);
        run.setOnClickListener(action);
        dialog.show();
    }

    private static String utc(long timestamp) {
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
        fmt.setTimeZone(TimeZone.getTimeZone("UTC"));
        return fmt.format(new Date(timestamp));
    }

    private String credentials(String supplied) throws Exception {
        if (!supplied.isEmpty() && !supplied.matches("[!-~]{12,4096}")) throw new Notice("Format du jeton non reconnu.");
        if (Build.VERSION.SDK_INT < 23) {
            if (!supplied.isEmpty()) memoryToken = supplied;
            if (memoryToken.isEmpty()) throw new Notice("Saisis ton jeton OAuth 2 utilisateur.");
            return memoryToken;
        }
        if (supplied.isEmpty() && !db.contains("token")) throw new Notice("Saisis ton jeton OAuth 2 utilisateur.");
        return Vault.access(db,supplied);
    }

    @android.annotation.TargetApi(23)
    private static final class Vault {
        private static final String ALIAS = "x-inbox-v1";
        static String access(SharedPreferences db, String token) throws Exception {
            KeyStore store = KeyStore.getInstance("AndroidKeyStore");
            store.load(null);
            if (!store.containsAlias(ALIAS)) {
                if (token.isEmpty()) throw new Notice("Clé indisponible. Ressaisis le jeton.");
                KeyGenerator kg = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
                kg.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                        .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
                kg.generateKey();
            }
            SecretKey key = (SecretKey)store.getKey(ALIAS,null);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            if (token.isEmpty()) {
                cipher.init(Cipher.DECRYPT_MODE,key,new GCMParameterSpec(128,Base64.decode(db.getString("iv",""),Base64.NO_WRAP)));
                return new String(cipher.doFinal(Base64.decode(db.getString("token",""),Base64.NO_WRAP)),StandardCharsets.UTF_8);
            }
            cipher.init(Cipher.ENCRYPT_MODE,key);
            String enc = Base64.encodeToString(cipher.doFinal(token.getBytes(StandardCharsets.UTF_8)),Base64.NO_WRAP);
            persist(db.edit().putString("iv",Base64.encodeToString(cipher.getIV(),Base64.NO_WRAP)).putString("token",enc));
            return token;
        }
    }

    private static class Notice extends IOException {
        Notice(String text) {super(text);}
    }

    private static void persist(SharedPreferences.Editor edit) throws Notice {
        if (!edit.commit()) throw new Notice("Écriture locale impossible. Mission interrompue.");
    }

    private void active(AtomicBoolean stopped) throws Notice {
        if (stopped.get() || host.isFinishing() || host.isDestroyed() || host.isChangingConfigurations())
            throw new Notice("Mission interrompue.");
    }

    private void execute(String name, String code, String message, String auth, AtomicBoolean stopped, AlertDialog dialog, StringBuilder log) throws Exception {
        active(stopped);
        JSONObject self = request("/users/me",auth,null).getJSONObject("data");
        String me = self.getString("id");
        if (!XRule.id(me) || !name.equalsIgnoreCase(self.getString("username"))) throw new Notice("Le jeton ne correspond pas au compte indiqué. Aucun envoi.");
        String prefix = "acct."+me+".";
        String start = db.getString("enabled","");
        String cursor = start.equals(db.getString(prefix+"window","")) ? db.getString(prefix+"cursor","") : "";
        String path = "/users/"+me+"/mentions?max_results=20"+
                (XRule.id(cursor) ? "&since_id="+cursor : "&start_time="+URLEncoder.encode(start,"UTF-8"));
        ArrayList<JSONObject> eligible = new ArrayList<>();
        String page = "", newest = "";
        int count = 0;
        for (int n=0;n<5;n++) {
            active(stopped);
            String base = path+(page.isEmpty()?"":"&pagination_token="+URLEncoder.encode(page,"UTF-8"));
            JSONObject data;
            try {data = request(base+"&post.fields=possibly_sensitive&expansions=author_id",auth,null);}
            catch (BadQuery e) {data = request(base+"&tweet.fields=author_id,possibly_sensitive&expansions=author_id",auth,null);}
            JSONObject meta = data.getJSONObject("meta");
            JSONArray mentions = data.optJSONArray("data");
            int total = meta.getInt("result_count");
            if (total != (mentions==null?0:mentions.length())) throw new Notice("Lecture incomplète. Aucun envoi.");
            if (n==0) newest = meta.optString("newest_id","");
            SharedPreferences.Editor stops = db.edit();
            for (int i=0;i<total;i++) {
                JSONObject post = mentions.getJSONObject(i);
                String author = post.getString("author_id"), id = post.getString("id"), text = post.getString("text");
                if (!XRule.id(author) || !XRule.id(id)) throw new Notice("Identifiant X absent. Aucun envoi.");
                count++;
                if (me.equals(author)) continue;
                if (XRule.refusal(text)) stops.putBoolean(prefix+"stop."+author,true);
                else if (XRule.request(name,code,text) && !post.optBoolean("possibly_sensitive")) eligible.add(post);
            }
            persist(stops);
            page = meta.optString("next_token","");
            if (page.isEmpty()) break;
        }
        if (!page.isEmpty()) throw new Notice("Plus de 100 mentions. Les refus n’ont pas tous pu être vérifiés. Aucun envoi.");
        log.append(count).append(" mention(s) lue(s).\n");
        int sent = 0;
        boolean remaining = false;
        for (JSONObject mention: eligible) {
            active(stopped);
            String author = mention.getString("author_id"), target = mention.getString("id");
            String byUser = prefix+"user."+author, byPost = prefix+"post."+target;
            if (!XRule.allowed(db.getBoolean(prefix+"stop."+author,false),db.contains(byUser),db.contains(byPost))) continue;
            if (sent>=LIMIT) {remaining=true;break;}
            JSONObject body = new JSONObject().put("text",message+SUFFIX).put("reply",new JSONObject().put("in_reply_to_tweet_id",target));
            // Never begin a new send with the app in the background.
            CountDownLatch checked = new CountDownLatch(1);
            AtomicBoolean visible = new AtomicBoolean(false);
            host.runOnUiThread(() -> {
                visible.set(dialog.isShowing() && dialog.getWindow().getDecorView().hasWindowFocus());
                checked.countDown();
            });
            if (!checked.await(3, TimeUnit.SECONDS) || !visible.get()) throw new Notice("Application en arrière-plan. Mission interrompue.");
            // Reserve before the POST. Even process death or a timeout cannot trigger a duplicate.
            persist(db.edit().putString(byUser,"pending").putString(byPost,"pending"));
            try {
                active(stopped);
                JSONObject out = request("/tweets",auth,body).getJSONObject("data");
                String id = out.getString("id");
                if (!XRule.id(id) || id.equals(target)) throw new Notice("Identifiant de réponse invalide.");
                persist(db.edit().putString(byUser,id).putString(byPost,id));
                sent++;
                log.append("Réponse acceptée par X · ").append(id).append("\n");
            } catch (Exception e) {
                String reason = e instanceof Notice ? e.getMessage() : "Erreur réseau ou réponse incomplète.";
                throw new Notice(reason+" Envoi non confirmé pour le post "+target+". Vérifie sur X. Aucun nouvel essai.");
            }
        }
        if (!remaining && XRule.id(newest)) persist(db.edit().putString(prefix+"cursor",newest).putString(prefix+"window",start));
        log.append(sent).append(" réponse(s) confirmée(s).");
        if (remaining) log.append(" D’autres demandes sont en attente.");
    }

    private static final class BadQuery extends Notice {
        BadQuery() {super("Requête refusée par X (400). Vérifie les paramètres.");}
    }

    private static JSONObject request(String path, String token, JSONObject payload) throws Exception {
        HttpsURLConnection c = (HttpsURLConnection)new URL("https://api.x.com/2"+path).openConnection();
        c.setInstanceFollowRedirects(false);
        c.setUseCaches(false);
        c.setConnectTimeout(12000);
        c.setReadTimeout(18000);
        c.setRequestProperty("Authorization","Bearer "+token);
        c.setRequestProperty("Accept","application/json");
        try {
            if (payload!=null) {
                byte[] raw = payload.toString().getBytes(StandardCharsets.UTF_8);
                c.setRequestMethod("POST");
                c.setRequestProperty("Content-Type","application/json");
                c.setDoOutput(true);
                c.setFixedLengthStreamingMode(raw.length);
                try (OutputStream out=c.getOutputStream()) {out.write(raw);}
            }
            int status = c.getResponseCode();
            if (status==400) throw new BadQuery();
            if (status==401) throw new Notice("Jeton X invalide ou expiré.");
            if (status==402) throw new Notice("Crédits X insuffisants.");
            if (status==403) throw new Notice("Action refusée par X. Vérifie les droits de ton application.");
            if (status==429) throw new Notice("Limite X atteinte. Mission arrêtée.");
            if (status!=200 && !(payload!=null && status==201)) throw new Notice("Erreur X "+status+".");
            try (InputStream in=c.getInputStream(); ByteArrayOutputStream bytes=new ByteArrayOutputStream()) {
                byte[] buffer = new byte[4096];
                int nb;
                while ((nb=in.read(buffer))!=-1) {
                    if (bytes.size()+nb>512*1024) throw new IOException();
                    bytes.write(buffer,0,nb);
                }
                JSONObject json = new JSONObject(bytes.toString("UTF-8"));
                if (json.has("errors") && (json.optJSONArray("errors")==null || json.optJSONArray("errors").length()>0)) throw new Notice("Résultat X incomplet.");
                return json;
            }
        } finally {c.disconnect();}
    }
}

final class XRule {
    static boolean id(String s) {return s!=null && s.matches("[1-9][0-9]{0,18}");}
    static boolean valid(String name,String code,String body) {
        return name.matches("[a-zA-Z0-9_]{1,15}") && code.matches("[A-Z0-9]{4,32}") && !refusal(code)
                && !body.trim().isEmpty() && body.length()<=110 && !body.contains("@") && !body.contains("＠");
    }
    static boolean refusal(String text) {
        return STOP.matcher(text).find();
    }
    private static final java.util.regex.Pattern STOP = java.util.regex.Pattern.compile("(?:^|[^\\p{L}\\p{N}_])(?:stop|unsubscribe|arrêt|arret|désabonnement|desabonnement)(?:$|[^\\p{L}\\p{N}_])",java.util.regex.Pattern.CASE_INSENSITIVE|java.util.regex.Pattern.UNICODE_CASE);
    static boolean request(String name,String code,String text) {
        return !refusal(text) && ("@"+name+" "+code).equalsIgnoreCase(text.trim().replaceAll("[ \\t\\n\\r]+"," "));
    }
    static boolean allowed(boolean stopped,boolean seenUser,boolean seenPost) {
        return !stopped && !seenUser && !seenPost;
    }
}
