(function (q) {
    "use strict";
    // Evaluated once per command. A new document must never inherit an armed editor.
    var cards = 'article,[role="article"],[data-comment-id],[data-post-id],li.comment,div.comment,div.post,li.post';
    var fields = 'textarea,[contenteditable="true"],[contenteditable="plaintext-only"],[contenteditable=""]';
    var forms = 'form,[role="form"],[data-reply-form],.reply-form,.comment-form';
    var authors = '[rel~="author"],[itemprop="author"],[data-author],.author,.username,.comment-author,.post-author';
    var bodies = '[itemprop="text"],[itemprop="articleBody"],[data-post-text],[data-comment-text],.comment-content,.post-content,.comment-text,.post-text,.entry-content,.message-body';
    var ignore = 'script,style,noscript,svg,iframe,canvas,nav,footer,button,select,input,textarea,template,dialog,[contenteditable],[role="textbox"],[role="button"],[role="alert"],[role="status"],[role="dialog"],.actions,.toolbar,a.reply,' + forms;
    var stateKey = '__sync30LocalReplyV1';
    var state;
    function fail(msg, retry) { return {ok:false, error:msg, retry:!!retry}; }
    function tidy(t) { return String(t || '').replace(/[\s\u200b]+/g,' ').trim(); }
    function clean(t) { return String(t || '').replace(/\r\n?/g, '\n').trim(); }
    function blocked(a) {
        var host = a.hostname.toLowerCase().replace(/\.$/,'');
        return a.protocol !== 'https:' || a.username || a.password ||
            /(^|\.)(x\.com|twitter\.com|t\.co|x\.co|twimg\.com|paypal\.com|stripe\.com|bybit\.com|bybit\.eu|binance\.com|coinbase\.com|ameli\.fr|impots\.gouv\.fr|franceconnect\.gouv\.fr|doctolib\.fr|monespacesante\.fr|accounts\.google\.com|login\.microsoftonline\.com)$/.test(host) ||
            /(^|[.\-])(bank[a-z]*|banque[a-z]*|creditagricole|credit-agricole|creditmutuel|societegenerale|bnpparibas|boursobank|boursorama|caisse-epargne|lapostebanque|labanquepostale|revolut|wallet|pay|payments|checkout|auth|login|identity|sso|medical|patient|health|dossiermedical)([.\-]|$)/.test(host) ||
            /\/(login|sign[_-]?in|oauth2?|auth|connexion|account|settings|password|reset-password|banking|billing|paiement|payments?|checkout|wallet|medical|health|patient|inbox|messages?|private|admin)([\/;._-]|$)/i.test(decodeURIComponent(a.pathname));
    }
    function visible(el) {
        if (!el || !el.getClientRects().length) return false;
        for (var p=el; p && p.nodeType===1; p=p.parentElement) {
            if (p.hidden || p.hasAttribute('inert') || p.getAttribute('aria-hidden')==='true') return false;
            var css = getComputedStyle(p);
            if (css.display==='none' || css.visibility!=='visible' || css.opacity==='0') return false;
        }
        return true;
    }
    function enabled(el) { return visible(el) && !el.matches(':disabled,[aria-disabled="true"],[readonly],[aria-readonly="true"]'); }
    function find(el, sel, visibleOnly) {
        var all = el.querySelectorAll(sel), out=[];
        for (var i=0; i<all.length; i++) {
            if (!visibleOnly || visible(all[i])) out.push(all[i]);
        }
        return out;
    }
    function nearest(el, sel) {
        while (el && el.nodeType===1) {
            if (el.matches(sel)) return el;
            el = el.parentElement;
        }
        return null;
    }
    function owned(root, sel) {
        return find(root, sel, true).filter(function (e) { return nearest(e, cards) === root; });
    }
    function first(root, sel) {
        var all=owned(root, sel);
        for (var i=0;i<all.length;i++) if (!nearest(all[i],ignore)) return all[i];
        return null;
    }
    // Read text nodes, never values from controls, pending drafts, quoted or nested posts.
    function prose(el, fallback) {
        var buf='', seen=0;
        function read(node) {
            if (buf.length>=2400 || ++seen>950) return;
            if (node.nodeType===3) { buf+=node.nodeValue.slice(0,2400); return; }
            if (node.nodeType!==1) return;
            if (node.tagName==='BR') { buf+=' '; return; }
            if (node!==el && (node.matches(cards+','+ignore+',blockquote') ||
                (fallback && node.matches(authors+',header,time')) || !visible(node))) return;
            var separated=getComputedStyle(node).display!=='inline';
            if (separated) buf+=' ';
            for (var c=node.firstChild; c && seen<950 && buf.length<2400; c=c.nextSibling) read(c);
            if (separated) buf+=' ';
        }
        read(el);
        return tidy(buf).slice(0,2000);
    }
    function hash(s) {
        var a=5381, b=52711;
        for (var i=0; i<s.length; i++) {
            a=((a<<5)+a)^s.charCodeAt(i);
            b=((b<<7)-b+s.charCodeAt(i))|0;
        }
        return (a>>>0).toString(36)+'-'+(b>>>0).toString(36);
    }
    function permalink(node) {
        var a=first(node,'a[rel~="bookmark"],a.permalink,a[data-permalink],a.comment-link');
        if (!a) {
            var t=first(node,'time');
            if (t) a=nearest(t,'a[href]');
        }
        if (!a || !node.contains(a) || !a.getAttribute('href')) return '';
        try {
            var u=new URL(a.href);
            if (u.origin!==location.origin || blocked(u) ||
                /[?&](token|code|access_token|key|session|auth|password|signature|secret)=/i.test(u.search)) return '';
            return u.href;
        } catch (e) { return ''; }
    }
    function descriptor(node) {
        var by=first(node, authors), body=first(node,bodies);
        var author=tidy(node.getAttribute('data-author') || (by && (by.getAttribute('data-author') || prose(by,false)))).slice(0,100);
        var text=prose(body || node, !body);
        var link=permalink(node);
        var anchor=node.getAttribute('data-comment-id') || node.getAttribute('data-post-id') || node.id || '';
        var key=link || (location.origin+location.pathname+'#'+anchor);
        return {id:'p-'+hash(JSON.stringify([key,author,text])),author:author,text:text,url:link};
    }
    function offset(el) {
        var r=el.getBoundingClientRect();
        return r.bottom>0 && r.top<window.innerHeight && r.right>0 && r.left<window.innerWidth;
    }
    function results() {
        var all=document.querySelectorAll(cards), out=[];
        for (var i=0; i<all.length && out.length<60; i++) {
            var n=all[i];
            if (!offset(n) || !visible(n) || nearest(n,ignore+',blockquote,[data-sponsored],.sponsored,.advertisement')) continue;
            var d=descriptor(n);
            if (d.text) out.push({node:n, data:d});
        }
        return out;
    }
    function scrollRoot(rows) {
        var p=rows.length ? rows[0].node.parentElement : document.querySelector('[role="feed"],main,[role="main"]');
        while (p && p!==document.body) {
            if (p.scrollHeight>p.clientHeight+3 && /^(auto|scroll)$/.test(getComputedStyle(p).overflowY)) return p;
            p=p.parentElement;
        }
        return document.scrollingElement || document.documentElement;
    }
    function guard() {
        if (!q || window.top!==window || q.url!==location.href || blocked(location))
            return fail('Page modifiée ou domaine non pris en charge.');
        if (find(document,'input[type="password"],input[autocomplete^="cc-"],input[autocomplete="one-time-code"],iframe[src*="captcha"],.g-recaptcha,.h-captcha,.cf-turnstile,#challenge-running,[data-captcha]',true).length)
            return fail('Connexion, paiement ou contrôle de sécurité détecté. Reprends la main.');
        var messages=find(document,'[role="alert"],[role="status"],h1,h2,.error,.notice',true);
        var title=document.title;
        for (var i=0;i<messages.length && i<30;i++) title+=' '+prose(messages[i],false);
        if (/captcha|verify (that )?you are human|vérifiez que vous êtes|too many requests|please slow down|rate limit|trop de (requêtes|demandes)|limite (de .{1,20} )?atteinte|access denied|accès refusé|\b429\b/i.test(title))
            return fail('Limite ou contrôle du site. Navigation suspendue.');
        return null;
    }
    function label(e) {
        return tidy(e.getAttribute('aria-label') || e.getAttribute('title') || (e.tagName==='INPUT' ? e.value : e.innerText)).toLowerCase();
    }
    var replyLabel=/^(répondre|réagir|reply|respond|answer|responder|rispondi|antworten|répondre au commentaire|répondre au message|reply to comment|reply to post)(\s*\(\d+\))?$/i;
    var sendLabel=/^(publier|envoyer|poster|valider la réponse|post|submit|send|publish|comment|répondre|reply|responder|publicar|enviar|antworten|senden)( (ma |la |le |une? |votre |your |my |the )?(réponse|commentaire|comment|reply|response|message))?$/i;
    function editorList(scope) {
        if (!scope) return [];
        var isCard=scope.matches(cards);
        return find(scope,fields,true).filter(function (e) {
            return (!isCard || nearest(e,cards)===scope) && !nearest(e,'[role="search"],[aria-hidden="true"]') &&
                !/(search|recherche|password|token|username|email|address|adresse|e-mail|credit.?card)/i.test([e.id,e.name,e.getAttribute('placeholder'),e.getAttribute('autocomplete')].join(' '));
        });
    }
    function resolveEditor(s) {
        var scope=s.controls ? document.getElementById(s.controls) : s.card;
        if (!scope || !visible(scope)) return null;
        if (scope!==s.card && nearest(scope,cards) && nearest(scope,cards)!==s.card) return null;
        var list=editorList(scope);
        if (list.length!==1) return null;
        var e=list[0], f=nearest(e,forms);
        if (nearest(e, 'blockquote,'+bodies)) return null;
        if (!f && scope!==s.card && scope.matches('[role="dialog"],dialog')) f=scope;
        if (!f || !scope.contains(f) || (e.form && e.form!==f) || !enabled(e)) return null;
        if (f.tagName==='FORM') {
            var action=new URL(f.action || location.href);
            if (action.origin!==location.origin || blocked(action) || (f.target && f.target!=='_self')) return null;
        }
        if (find(f,'input:not([type="hidden"]):not([type="submit"]):not([type="button"]),select,[type="password"],[type="file"]',true).length) return null;
        return {field:e,form:f};
    }
    function draft(e) { return clean(e.tagName==='TEXTAREA' ? e.value : e.innerText); }
    function enter(e, text) {
        e.focus();
        if (e.tagName==='TEXTAREA') {
            Object.getOwnPropertyDescriptor(HTMLTextAreaElement.prototype,'value').set.call(e,text);
        } else {
            e.innerText=text;
        }
        var evt=document.createEvent('Event');
        evt.initEvent('input',true,false);
        e.dispatchEvent(evt);
    }
    function replyCount(s) {
        // Only a new rendered reply *inside this thread* counts. Global success banners can be stale.
        var replies=find(s.card,cards+',.reply-content,.reply-text,[data-reply-id],[data-reply-to],.posted-reply',true);
        var n=0;
        for (var i=0;i<replies.length;i++) {
            var r=replies[i];
            if (nearest(r,ignore+',blockquote')) continue;
            var body=first(r,bodies);
            if (tidy(prose(body || r, !body))===tidy(s.text)) n++;
        }
        return n;
    }
    try {
        var problem=guard();
        if (problem) return problem;
        var rows, root, s, choices, button, ed, text, count, candidate;
        if (q.op==='scan' || q.op==='scroll') {
            rows=results();
            root=scrollRoot(rows);
            if (q.op==='scan') {
                return {ok:true,items:rows.map(function (row) {return row.data;}),
                    end:root.scrollTop+root.clientHeight>=root.scrollHeight-3};
            }
            var before=root.scrollTop;
            root.scrollTop=before+Math.max(1,Math.floor(root.clientHeight*0.78));
            return {ok:true,moved:root.scrollTop>before};
        }
        if (!q.id || typeof q.id!=='string') return fail('Publication manquante.');
        if (!Object.prototype.hasOwnProperty.call(document,stateKey)) {
            Object.defineProperty(document,stateKey,{value:{used:Object.create(null),current:null}});
        }
        state=document[stateKey];
        s=state.current;
        if (q.op==='open') {
            if (state.used[q.id]) return fail('Envoi déjà tenté. Vérifie le résultat sur le site.');
            rows=results().filter(function(row) {return row.data.id===q.id;});
            if (rows.length!==1) return fail('Publication absente, modifiée ou ambiguë.');
            candidate=rows[0].node;
            s={id:q.id,url:q.url,card:candidate,controls:'',phase:'open',original:rows[0].data};
            if (!resolveEditor(s)) {
                choices=owned(candidate,'button,[role="button"],a.reply,a.comment-reply-link').filter(function (b) {
                    var href=b.getAttribute('href') || '';
                    return enabled(b) && replyLabel.test(label(b)) && !nearest(b,forms+',blockquote,'+bodies) &&
                        (!href || href.charAt(0)==='#') && !b.form && !b.getAttribute('formaction');
                });
                if (choices.length!==1) return fail('Bouton Répondre introuvable ou ambigu.');
                button=choices[0];
                s.controls=button.getAttribute('aria-controls') || '';
                if (s.controls && /\s/.test(s.controls)) return fail('Éditeur ambigu.');
                state.current=s;
                button.click();
            } else {
                state.current=s;
            }
            return {ok:true};
        }
        if (!s || s.id!==q.id || s.url!==q.url || !document.documentElement.contains(s.card))
            return fail('La discussion a changé. Vérifie la page.');
        if (q.op==='verify') {
            if (s.phase!=='sent' || (q.text!==undefined && clean(q.text)!==s.text)) return fail('Aucun envoi correspondant.');
            var current=descriptor(s.card);
            if (current.author!==s.original.author || current.url!==s.original.url ||
                current.text.indexOf(s.original.text)!==0) return fail('La publication a changé pendant la vérification.');
            if (replyCount(s)>s.count && (!visible(s.editor) || !draft(s.editor))) s.confirmed=true;
            return {ok:true,confirmed:!!s.confirmed};
        }
        if (state.used[s.id]) return fail('Envoi déjà tenté. Ne pas renvoyer.');
        if (!visible(s.card) || descriptor(s.card).id!==s.id) return fail('La publication a changé.');
        if (typeof q.text!=='string' || !(text=clean(q.text)) || text.length>2000)
            return fail('Réponse vide ou trop longue.');
        ed=resolveEditor(s);
        if (q.op==='fill') {
            if (!ed) return fail('Éditeur indisponible ou ambigu.',true);
            if (draft(ed.field) && !(s.editor===ed.field && draft(ed.field)===text && s.text===text))
                return fail('Un brouillon existe déjà. Il a été conservé.');
            if (ed.field.maxLength>=0 && text.length>ed.field.maxLength) return fail('Limite de caractères dépassée.');
            if (!draft(ed.field)) enter(ed.field,text);
            if (!document.documentElement.contains(ed.field) || draft(ed.field)!==text) return fail('Saisie non confirmée.');
            s.text=text; s.editor=ed.field; s.form=ed.form; s.phase='filled';
            return {ok:true};
        }
        if (q.op!=='send') return fail('Commande inconnue.');
        if (!ed || s.phase!=='filled' || ed.field!==s.editor || ed.form!==s.form || s.text!==text || draft(ed.field)!==text)
            return fail('Destinataire, formulaire ou texte modifié.');
        choices=find(ed.form,'button,input[type="submit"],[role="button"]',true).filter(function (b) {
            return enabled(b) && !b.matches('a,[type="reset"]') && !b.hasAttribute('formaction') && !b.hasAttribute('formtarget') &&
                (!b.form || b.form===ed.form) && !b.hasAttribute('formmethod') &&
                (!b.form || b.type!=='submit' || b.form.method.toLowerCase()==='post') &&
                (nearest(b,forms)===ed.form || (!nearest(b,forms) && ed.form.matches('dialog,[role="dialog"]'))) &&
                sendLabel.test(label(b));
        });
        if (choices.length!==1) return fail('Envoi indisponible ou ambigu.');
        count=replyCount(s);
        if (count) return fail('Cette réponse figure déjà dans la discussion.');
        s.count=count; s.phase='sent'; state.used[s.id]=true;
        choices[0].click();
        return {ok:true,confirmed:false};
    } catch (ex) {
        return fail('Impossible de vérifier cette page. Contrôle le résultat avant de poursuivre.');
    }
})
