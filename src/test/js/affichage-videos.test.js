const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const path = require('node:path');
const RotationVideo = require('../../main/resources/static/js/rotation-video.js');

test('conserve le curseur si une partie interrompt la recherche de la vidéo suivante', async () => {
    class Cible {
        constructor() { this.listeners = {}; this.hidden = false; }
        addEventListener(nom, fonction) { (this.listeners[nom] ||= []).push(fonction); }
        emettre(nom, evenement = {}) { (this.listeners[nom] || []).forEach(fonction => fonction(evenement)); }
    }
    const zone = new Cible();
    const local = new Cible();
    const youtube = new Cible();
    const bouton = new Cible();
    local.pause = () => local.emettre('pause');
    local.play = () => { local.emettre('playing'); return Promise.resolve(); };
    local.removeAttribute = () => {};
    local.load = () => {};
    youtube.replaceChildren = () => {};
    const document = new Cible();
    const elements = { 'zone-videos': zone, 'lecteur-local': local, 'lecteur-youtube': youtube,
        'demarrer-video': bouton, 'veille-rotation': {} };
    document.getElementById = identifiant => elements[identifiant] || null;
    const demandes = [];
    const contexte = {
        document, window: { location: { origin: 'http://localhost' } }, RotationVideo,
        performance: { now: () => 0 }, Set, Promise,
        setTimeout: () => 1, clearTimeout: () => {},
        fetch: url => new Promise(resolve => demandes.push({ url, resolve }))
    };
    vm.runInNewContext(fs.readFileSync(path.join(__dirname, '../../main/resources/static/js/affichage-videos.js'),
        'utf8'), contexte);
    document.emettre('DOMContentLoaded');
    demandes[0].resolve({ ok: true, status: 200, json: () => Promise.resolve({
        entreeId: 1, type: 'LOCALE', source: '/videos/1/lecture'
    }) });
    await new Promise(resolve => setImmediate(resolve));
    local.emettre('ended');
    assert.equal(demandes[1].url, '/affichage/video-suivante?apres=1');
    document.emettre('htmx:beforeSwap', { detail: { target: { id: 'zone-affichage' }, shouldSwap: true } });
    document.emettre('htmx:afterSettle');
    assert.equal(demandes[2].url, '/affichage/video-suivante?apres=1');
});

test('nettoie le script et le rappel YouTube après expiration', async () => {
    class Cible {
        constructor() { this.listeners = {}; this.hidden = false; }
        addEventListener(nom, fonction) { (this.listeners[nom] ||= []).push(fonction); }
        emettre(nom, evenement = {}) { (this.listeners[nom] || []).forEach(fonction => fonction(evenement)); }
    }
    const zone = new Cible();
    const local = new Cible();
    local.pause = () => {};
    local.removeAttribute = () => {};
    local.load = () => {};
    const youtube = new Cible();
    youtube.replaceChildren = () => {};
    const document = new Cible();
    const elements = { 'zone-videos': zone, 'lecteur-local': local, 'lecteur-youtube': youtube,
        'demarrer-video': new Cible(), 'veille-rotation': {} };
    document.getElementById = identifiant => elements[identifiant] || null;
    let script;
    document.createElement = () => (script = { retire: false, remove() { this.retire = true; } });
    document.head = { appendChild() {} };
    const minuteurs = [];
    const rappelPrecedent = () => {};
    const fenetre = { location: { origin: 'http://localhost' }, onYouTubeIframeAPIReady: rappelPrecedent };
    const contexte = {
        document, window: fenetre, RotationVideo, performance: { now: () => 0 }, Set, Promise,
        setTimeout: (fonction, delai) => { minuteurs.push({ fonction, delai }); return minuteurs.length; },
        clearTimeout: () => {},
        fetch: () => Promise.resolve({ ok: true, status: 200, json: () => Promise.resolve({
            entreeId: 2, type: 'YOUTUBE', source: 'abcdefghijk'
        }) })
    };
    vm.runInNewContext(fs.readFileSync(path.join(__dirname, '../../main/resources/static/js/affichage-videos.js'),
        'utf8'), contexte);
    document.emettre('DOMContentLoaded');
    await new Promise(resolve => setImmediate(resolve));
    assert.notEqual(fenetre.onYouTubeIframeAPIReady, rappelPrecedent);
    minuteurs.find(minuteur => minuteur.delai === 15000).fonction();
    await new Promise(resolve => setImmediate(resolve));
    assert.equal(fenetre.onYouTubeIframeAPIReady, rappelPrecedent);
    assert.equal(script.retire, true);
});
test('applique les durées de la veille lues sur le fragment', async () => {
    class Cible {
        constructor() { this.listeners = {}; this.hidden = false; }
        addEventListener(nom, fonction) { (this.listeners[nom] ||= []).push(fonction); }
        emettre(nom, evenement = {}) { (this.listeners[nom] || []).forEach(fonction => fonction(evenement)); }
    }
    const local = new Cible();
    local.pause = () => local.emettre('pause');
    local.play = () => { local.emettre('playing'); return Promise.resolve(); };
    local.removeAttribute = () => {};
    local.load = () => {};
    const youtube = new Cible();
    youtube.replaceChildren = () => {};
    const document = new Cible();
    const elements = { 'zone-videos': new Cible(), 'lecteur-local': local, 'lecteur-youtube': youtube,
        'demarrer-video': new Cible(), 'veille-rotation': { dataset: { extraitMinutes: '15', veilleMinutes: '3' } } };
    document.getElementById = identifiant => elements[identifiant] || null;
    const delais = [];
    const contexte = {
        document, window: { location: { origin: 'http://localhost' } }, RotationVideo,
        performance: { now: () => 0 }, Set, Promise,
        setTimeout: (fonction, delai) => { delais.push(delai); return delais.length; }, clearTimeout: () => {},
        fetch: () => Promise.resolve({ ok: true, status: 200, json: () => Promise.resolve({
            entreeId: 1, type: 'LOCALE', source: '/videos/1/lecture'
        }) })
    };
    vm.runInNewContext(fs.readFileSync(path.join(__dirname, '../../main/resources/static/js/affichage-videos.js'),
        'utf8'), contexte);
    document.emettre('DOMContentLoaded');
    await new Promise(resolve => setImmediate(resolve));
    assert.ok(delais.includes(900000));
});
