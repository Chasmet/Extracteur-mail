"""Smoke and regression tests for navigator.js. All browser requests are intercepted locally."""
from os import environ
from pathlib import Path
from playwright.sync_api import sync_playwright

script = (Path(__file__).resolve().parents[1] / 'app/src/main/assets/navigator.js').read_text()
site = "https://forum.test/cours"
page = None
html = ""
count = 0


def load(body, url=site):
    global html
    html = body if body.startswith('<!doctype html>') else '<!doctype html><meta charset="utf-8"><title>Salon</title>' + body
    page.goto(url)


def run(op, post=None, text=None, url=None):
    command = dict(op=op, url=url or page.url)
    if post is not None:
        command["id"] = post
    if text is not None:
        command["text"] = text
    return page.evaluate(script, command)


def check(test, note):
    global count
    assert test, note
    count += 1


def ok(op, post=None, text=None):
    result = run(op, post, text)
    check(result.get('ok'), (op, result))
    return result


def item():
    return ok('scan')['items'][0]['id']


def reject(op, post=None, text=None, url=None):
    result = run(op, post, text, url)
    check(result.get('ok') is False and result.get('error'), (op, result))
    return result


def doc(index=1, field='<textarea></textarea>', markup='', extra=''):
    return f"""
    <article data-post-id="{index}">
        <header><span class="author">Anna {index}</span>
            <a rel="bookmark" href="/post/{index}"><time>Hier</time></a>
        </header>
        <p class="post-content">Bonjour <b>à tous</b> !</p>
        <button onclick="this.nextElementSibling.hidden=false">Répondre</button>
        <form method="post" hidden onsubmit="return false" {markup}>{field}
            <button type="button" class="send" onclick="window.receipts=(window.receipts||0)+1">Publier la réponse</button>
            {extra}
        </form>
    </article>
    """


def atelier():
    site_html=(Path(__file__).resolve().parents[1] / 'app/src/main/assets/atelier.html').read_text()
    load(site_html, 'https://atelier.invalid/')
    seen, authors = set(), set()
    for _ in range(14):
        result=ok('scan')
        target=None
        for post in result['items']:
            seen.add(post['id'])
            if post['author'] not in authors and 'Android' in post['text']:
                target=post
                break
        if target:
            key=target['id']
            msg='Réponse locale à '+target['author']+' <texte>'
            ok('open',key)
            ok('fill',key,msg)
            ok('send',key,msg)
            check(ok('verify',key,msg)['confirmed'],('atelier verify',target))
            reject('send',key,msg)
            authors.add(target['author'])
        elif result['end']:
            break
        else:
            check(ok('scroll')['moved'],'atelier scroll')
    check(len(seen)==5 and authors=={'Nora','Sami','Maya'},(seen,authors))
    check(page.locator('.reply-text').count()==3,'atelier duplicate')
    check(page.locator('#summary').inner_text()=='3 réponses pour 3 personnes.','atelier feedback')
    check(page.locator('article .reply-text texte').count()==0,'escaped user content')
    with page.expect_navigation():
        page.locator('#reset').click()
    check(page.locator('.reply-text').count()==0 and page.locator('article').count()==5,'atelier reset')


def suite():
    msg="Salut !\nAujourd’hui <a> & 🎯"
    load(doc(1)+doc(2))
    posts=ok('scan')['items']
    check(len(posts)==2 and posts[0]['id']!=posts[1]['id'], posts)
    check(posts[0]['author']=='Anna 1' and posts[0]['text']=='Bonjour à tous !' and posts[0]['url']=='https://forum.test/post/1',posts)
    check(posts==ok('scan')['items'], 'unstable IDs')
    first,second=[p['id'] for p in posts]
    ok('open', second)
    reject('fill',first,msg)
    reject('send',second,msg)
    ok('fill',second,msg)
    check(page.locator('textarea').nth(1).input_value()==msg and not page.locator('textarea').first.input_value(),'target')
    check(posts==ok('scan')['items'],'draft leaked')
    reject('send',second,'Other')
    ok('send',second,msg)
    reject('send',second,msg)
    reject('open',second)
    reject('verify',first,msg)
    check(page.evaluate('window.receipts')==1,'repeated click')
    page.evaluate("""text=>{
        document.querySelectorAll('textarea')[1].value='';
        document.querySelector('article').appendChild(document.createElement('article')).innerText=text;
        document.body.insertAdjacentHTML('beforeend','<div role="status">Publié !</div>');
    }""",msg)
    check(not ok('verify',second,msg)['confirmed'],'unrelated proof')
    page.evaluate("""text=>{document.querySelector('[data-post-id="2"]').appendChild(document.createElement('article')).innerText=text}""",msg)
    check(ok('verify',second,msg)['confirmed'],'post not observed')

    load(doc(field='<div contenteditable="true" style="min-height:20px"></div>'))
    key=item()
    ok('open',key)
    ok('fill',key,msg)
    check(page.locator('[contenteditable]').inner_text()==msg,'editable')
    page.locator('[contenteditable]').fill('changed text')
    reject('send',key,msg)

    load(doc(field='<textarea>J’ai déjà écrit !</textarea>'))
    key=item()
    ok('open', key)
    reject('fill',key,msg)
    check(page.locator('textarea').input_value()=='J’ai déjà écrit !','draft erased')

    load(doc()+doc())
    reject('open',item())

    load(doc())
    key=item()
    page.locator('p').evaluate("p=>p.innerText='B'")
    reject('open',key)

    load(doc(markup='action="https://other.test/x"'))
    key=item()
    ok('open',key)
    reject('fill',key,msg)

    load(doc(extra='<button>Envoyer</button>'))
    key=item()
    ok('open',key)
    ok('fill',key,msg)
    reject('send',key,msg)

    load(doc().replace('method="post"','method="get"').replace('type="button" class="send"','type="submit" class="send"'))
    key=item()
    ok('open',key)
    ok('fill',key,msg)
    reject('send',key,msg)

    load(doc())
    key=item()
    ok('open',key)
    ok('fill',key,msg)
    ok('send',key,msg)
    page.locator('.author').evaluate("e=>e.innerText='Autre personne'")
    reject('verify',key,msg)

    load(doc().replace('</article>', '<article class="posted-reply">Merci</article></article>'))
    key=item()
    ok('open',key)
    ok('fill',key,'Merci')
    reject('send',key,'Merci')

    load('<article data-author="Jo"><p>Question</p><button aria-controls="replyBox" onclick="document.getElementById(\'replyBox\').hidden=false">Reply</button></article>'
         '<form id="replyBox" hidden onsubmit="return false"><textarea></textarea><button type="button">Send</button></form>')
    key=item()
    ok('open',key)
    ok('fill',key,'Hello')
    ok('send',key,'Hello')
    reject('send',key,'Hello')

    load('<article><p>Texte</p><form><textarea>secret</textarea><button>Post</button></form><input value="privé"><span hidden>non</span><aside style="display:none">invisible</aside><a rel="bookmark" href="https://evil.test/info"></a></article>')
    scanned=ok('scan')['items'][0]
    check(scanned['text']=='Texte' and not scanned['url'],scanned)

    load(doc()+'<div style="height:1300px"></div>'+doc(3))
    check(not ok('scan')['end'] and ok('scroll')['moved'],'page scroll')
    for _ in range(5): ok('scroll')
    check(ok('scan')['end'] and not ok('scroll')['moved'],'end')
    load('<div role="feed" style="height:300px;overflow:auto">'+doc()+'<div style="height:1300px"></div></div>')
    check(ok('scroll')['moved'] and page.evaluate("document.querySelector('[role=feed]').scrollTop")>0,'feed scroll')

    for url in ('https://x.com/u/status/42','https://mobile.twitter.com/u','https://bank.test/', 'https://forum.test/login','https://forum.test/payments','http://forum.test/'):
        load(doc(),url)
        reject('scan')
        reject('scroll')
    for guard in ('<input type="password">','<h1>429 Too Many Requests</h1>', '<div role="alert">Limite atteinte</div>', '<h2>CAPTCHA</h2>'):
        load(doc()+guard)
        reject('scan')
    load(doc())
    reject('scan',url=site+'?diff=1')
    key=item()
    ok('open',key)
    ok('fill',key,msg)
    page.evaluate("location.hash='another'")
    reject('send',key,msg)
    page.reload()
    reject('send',key,msg)
    reject('verify',key,msg)
    atelier()
    print(f'{count} contrôles réussis, aucune connexion à un site réel.')


if __name__ == '__main__':
    with sync_playwright() as pw:
        browser = pw.chromium.launch(executable_path=environ.get('CHROME_BIN','/usr/bin/chromium'), args=['--no-sandbox','--disable-background-networking'])
        page = browser.new_page(viewport={'width':390,'height':750}, service_workers='block')
        page.route("**/*",lambda route: route.fulfill(status=200,content_type='text/html',body=html))
        suite()
        browser.close()
