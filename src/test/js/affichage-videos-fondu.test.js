const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const path = require('node:path');
const RotationVideo = require('../../main/resources/static/js/rotation-video.js');

class Cible {
    constructor() { this.listeners = {}; this.hidden = false; }
    addEventListener(nom, fonction) { (this.listeners[nom] ||= []).push(fonction); }
    emettre(nom, evenement = {}) { (this.listeners[nom] || []).forEach(fonction => fonction(evenement)); }
}

const attendre = () => new Promise(resolve => setImmediate(resolve));

function creer(dataset = {}, reponse = () => ({ entreeId: 1, type: 'LOCALE', source: '/videos/1/lecture' })) {
    const horloge = { t: 0 };
    const minuteurs = [];
    let compteur = 0;
    const local = new Cible();
    local.volume = 1;
    local.style = {};
    local.pause = () => local.emettre('pause');
    local.play = () => { local.emettre('playing'); return Promise.resolve(); };
    local.removeAttribute = () => {};
    local.load = () => {};
    const youtube = new Cible();
    youtube.replaceChildren = () => {};
    youtube.style = {};
    const demarrer = new Cible();
    demarrer.hidden = true;
    const document = new Cible();
    const veille = { dataset: { extraitMinutes: '10', veilleMinutes: '1', ...dataset } };
    const elements = { 'zone-videos': new Cible(), 'lecteur-local': local, 'lecteur-youtube': youtube,
        'demarrer-video': demarrer, 'veille-rotation': veille, 'zone-affichage': new Cible() };
    document.getElementById = identifiant => elements[identifiant] || null;
    const demandes = [];
    const ajax = [];
    const contexte = {
        document, window: { location: { origin: 'http://localhost' } }, RotationVideo, Set, Promise,
        performance: { now: () => horloge.t },
        setTimeout: (fonction, delai) => { minuteurs.push({ id: ++compteur, at: horloge.t + delai, fonction });
            return compteur; },
        clearTimeout: id => { const i = minuteurs.findIndex(m => m.id === id); if (i >= 0) { minuteurs.splice(i, 1); } },
        htmx: { ajax: (...arguments_) => ajax.push(arguments_) },
        fetch: url => {
            demandes.push(url);
            const video = reponse(url);
            return Promise.resolve({ ok: true, status: video ? 200 : 204, json: () => Promise.resolve(video) });
        }
    };
    vm.runInNewContext(fs.readFileSync(path.join(__dirname, '../../main/resources/static/js/affichage-videos.js'),
        'utf8'), contexte);
    function avancer(ms) {
        const cible = horloge.t + ms;
        for (;;) {
            const prochain = minuteurs.filter(m => m.at <= cible).sort((a, b) => a.at - b.at)[0];
            if (!prochain) { break; }
            minuteurs.splice(minuteurs.indexOf(prochain), 1);
            horloge.t = prochain.at;
            prochain.fonction();
        }
        horloge.t = cible;
    }
    return { document, elements, veille, local, youtube, demandes, ajax, avancer, contexte };
}

function espace() {
    return { code: 'Space', key: ' ', repeat: false, empeche: false, preventDefault() { this.empeche = true; } };
}

const partie = () => ({ detail: { target: { id: 'zone-affichage' }, shouldSwap: true, serverResponse: '<div>partie</div>' } });

test('la barre espace passe à la vidéo suivante pendant la phase vidéo', async () => {
    const env = creer({ fonduSecondes: '0' });
    env.document.emettre('DOMContentLoaded');
    await attendre();
    const evenement = espace();
    env.document.emettre('keydown', evenement);
    assert.equal(evenement.empeche, true);
    assert.equal(env.demandes[1], '/affichage/video-suivante?apres=1');
});

test('la barre espace est sans effet hors de la veille', async () => {
    const env = creer({ fonduSecondes: '0' });
    env.document.emettre('DOMContentLoaded');
    await attendre();
    env.elements['veille-rotation'] = null;
    const evenement = espace();
    env.document.emettre('keydown', evenement);
    assert.equal(evenement.empeche, false);
    assert.equal(env.demandes.length, 1);
});

test('la barre espace est sans effet pendant la phase de veille du cycle', async () => {
    const env = creer({ fonduSecondes: '0' });
    env.document.emettre('DOMContentLoaded');
    await attendre();
    env.avancer(10 * 60000);
    const evenement = espace();
    env.document.emettre('keydown', evenement);
    assert.equal(evenement.empeche, false);
    assert.equal(env.demandes.length, 1);
});

test('un seul passage à la vidéo suivante pendant la recherche', async () => {
    const env = creer({ fonduSecondes: '0' });
    env.document.emettre('DOMContentLoaded');
    await attendre();
    env.document.emettre('keydown', espace());
    env.document.emettre('keydown', espace());
    assert.equal(env.demandes.length, 2);
});

test('reprend la même vidéo au retour d une partie par défaut', async () => {
    const env = creer({ fonduSecondes: '0', reprise: 'reprendre' });
    env.document.emettre('DOMContentLoaded');
    await attendre();
    env.document.emettre('htmx:beforeSwap', partie());
    env.elements['veille-rotation'] = null;
    env.document.emettre('htmx:afterSettle');
    env.document.emettre('htmx:beforeSwap', partie());
    env.elements['veille-rotation'] = env.veille;
    env.document.emettre('htmx:afterSettle');
    assert.equal(env.demandes.length, 1);
});

test('passe à la vidéo suivante au retour d une partie si le réglage le demande', async () => {
    const env = creer({ fonduSecondes: '0', reprise: 'suivante' });
    env.document.emettre('DOMContentLoaded');
    await attendre();
    env.document.emettre('htmx:beforeSwap', partie());
    env.elements['veille-rotation'] = null;
    env.document.emettre('htmx:afterSettle');
    assert.equal(env.demandes.length, 1);
    env.document.emettre('htmx:beforeSwap', partie());
    env.elements['veille-rotation'] = env.veille;
    env.document.emettre('htmx:afterSettle');
    assert.equal(env.demandes[1], '/affichage/video-suivante?apres=1');
});

test('passe à la vidéo suivante après la phase de veille si le réglage le demande', async () => {
    const env = creer({ fonduSecondes: '0', reprise: 'suivante' });
    env.document.emettre('DOMContentLoaded');
    await attendre();
    env.avancer(10 * 60000);
    assert.equal(env.demandes.length, 1);
    env.avancer(60000);
    assert.equal(env.demandes[1], '/affichage/video-suivante?apres=1');
});

test('reprend la même vidéo après la phase de veille par défaut', async () => {
    const env = creer({ fonduSecondes: '0' });
    env.document.emettre('DOMContentLoaded');
    await attendre();
    env.avancer(10 * 60000 + 60000);
    assert.equal(env.demandes.length, 1);
});

test('un remplacement de veille à veille ne change pas de vidéo même avec le réglage suivante', async () => {
    const env = creer({ fonduSecondes: '0', reprise: 'suivante' });
    env.document.emettre('DOMContentLoaded');
    await attendre();
    env.document.emettre('htmx:beforeSwap', { detail: { target: { id: 'zone-affichage' }, shouldSwap: true,
        serverResponse: '<div id="veille-rotation"></div>' } });
    env.document.emettre('htmx:afterSettle');
    assert.equal(env.demandes.length, 1);
});

test('fondu d ouverture du volume d une vidéo locale', async () => {
    const env = creer({ fonduSecondes: '2' });
    env.document.emettre('DOMContentLoaded');
    await attendre();
    assert.ok(env.local.volume < 0.1);
    env.avancer(1000);
    assert.ok(env.local.volume > 0.3 && env.local.volume < 0.7);
    env.avancer(1100);
    assert.equal(env.local.volume, 1);
});

test('pas de fondu quand la durée vaut zéro', async () => {
    const env = creer({ fonduSecondes: '0' });
    env.document.emettre('DOMContentLoaded');
    await attendre();
    assert.equal(env.local.volume, 1);
});

test('fondu de fermeture avant la fin de l extrait', async () => {
    const env = creer({ fonduSecondes: '2' });
    env.document.emettre('DOMContentLoaded');
    await attendre();
    env.avancer(2100);
    assert.equal(env.local.volume, 1);
    env.avancer(10 * 60000 - 2100 - 1000);
    assert.ok(env.local.volume < 1 && env.local.volume > 0);
    env.avancer(1000);
    assert.equal(env.local.volume, 0);
});

test('fondu de fermeture avant la fin naturelle de la vidéo', async () => {
    const env = creer({ fonduSecondes: '2' });
    env.document.emettre('DOMContentLoaded');
    await attendre();
    env.avancer(2100);
    env.local.duration = 100;
    env.local.currentTime = 90;
    env.local.emettre('timeupdate');
    assert.equal(env.local.volume, 1);
    env.local.currentTime = 98.5;
    env.local.emettre('timeupdate');
    env.avancer(2000);
    assert.equal(env.local.volume, 0);
});

test('fondu avant le remplacement du fragment par une partie', async () => {
    const env = creer({ fonduSecondes: '2' });
    env.document.emettre('DOMContentLoaded');
    await attendre();
    env.avancer(2100);
    const evenement = partie();
    env.document.emettre('htmx:beforeSwap', evenement);
    assert.equal(evenement.detail.shouldSwap, false);
    const second = partie();
    env.document.emettre('htmx:beforeSwap', second);
    assert.equal(second.detail.shouldSwap, false);
    assert.equal(env.ajax.length, 0);
    env.avancer(2100);
    assert.equal(env.local.volume, 0);
    assert.equal(env.ajax.length, 1);
    assert.equal(env.ajax[0][1], '/affichage/etat');
    const suite = partie();
    env.document.emettre('htmx:beforeSwap', suite);
    assert.equal(suite.detail.shouldSwap, true);
});

test('pas de fondu avant une partie quand la durée vaut zéro', async () => {
    const env = creer({ fonduSecondes: '0' });
    env.document.emettre('DOMContentLoaded');
    await attendre();
    const evenement = partie();
    env.document.emettre('htmx:beforeSwap', evenement);
    assert.equal(evenement.detail.shouldSwap, true);
    assert.equal(env.ajax.length, 0);
});

test('signale le repli sur les images quand aucune vidéo n est lisible', async () => {
    const env = creer({ fonduSecondes: '0' }, () => null);
    env.document.emettre('DOMContentLoaded');
    await attendre();
    assert.equal(env.veille.dataset.repliImages, 'true');
});

test('retire le repli dès qu une vidéo est lue', async () => {
    let disponible = false;
    const env = creer({ fonduSecondes: '0' }, () => disponible ? { entreeId: 1, type: 'LOCALE', source: '/v' } : null);
    env.document.emettre('DOMContentLoaded');
    await attendre();
    assert.equal(env.veille.dataset.repliImages, 'true');
    disponible = true;
    env.avancer(60000);
    await attendre();
    assert.equal(env.veille.dataset.repliImages, 'false');
});

test('fondu visuel : l image suit le volume à l ouverture', async () => {
    const env = creer({ fonduSecondes: '2' });
    env.document.emettre('DOMContentLoaded');
    await attendre();
    assert.ok(Number(env.local.style.opacity) < 0.1);
    env.avancer(1000);
    assert.ok(Number(env.local.style.opacity) > 0.3 && Number(env.local.style.opacity) < 0.7);
    env.avancer(1100);
    assert.equal(env.local.style.opacity, '1');
    assert.equal(env.youtube.style.opacity, '1');
});

test('fondu visuel : l image s efface avant la fin de l extrait', async () => {
    const env = creer({ fonduSecondes: '2' });
    env.document.emettre('DOMContentLoaded');
    await attendre();
    env.avancer(2100);
    env.avancer(10 * 60000 - 2100 - 1000);
    assert.ok(Number(env.local.style.opacity) < 1 && Number(env.local.style.opacity) > 0);
    env.avancer(1000);
    assert.equal(env.local.style.opacity, '0');
});

test('fondu visuel : image opaque quand la durée vaut zéro', async () => {
    const env = creer({ fonduSecondes: '0' });
    env.document.emettre('DOMContentLoaded');
    await attendre();
    assert.equal(env.local.style.opacity, '1');
});

test('fondu visuel : aucun fondu image avec le mouvement réduit', async () => {
    const env = creer({ fonduSecondes: '2' });
    env.contexte.window.matchMedia = () => ({ matches: true });
    env.document.emettre('DOMContentLoaded');
    await attendre();
    assert.equal(env.local.style.opacity, '1');
    env.avancer(1000);
    assert.equal(env.local.style.opacity, '1');
});

test('fondu visuel : le saut à la barre espace recommence en fondu d ouverture', async () => {
    const env = creer({ fonduSecondes: '2' });
    env.document.emettre('DOMContentLoaded');
    await attendre();
    env.avancer(2100);
    assert.equal(env.local.style.opacity, '1');
    env.document.emettre('keydown', espace());
    await attendre();
    assert.ok(Number(env.local.style.opacity) < 0.1);
});
