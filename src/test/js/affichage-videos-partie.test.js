const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const path = require('node:path');
const RotationVideo = require('../../main/resources/static/js/rotation-video.js');

class Cible {
    constructor() { this.listeners = {}; this.hidden = false; }
    addEventListener(nom, fonction) { (this.listeners[nom] ||= []).push(fonction); }
    emettre(nom, evenement = {}) { (this.listeners[nom] ||= []).forEach(fonction => fonction(evenement)); }
}

const attendre = () => new Promise(resolve => setImmediate(resolve));

function racine(dataset, vues) {
    const classes = new Set();
    return {
        dataset,
        classes,
        classList: { add: c => classes.add(c), remove: c => classes.delete(c), contains: c => classes.has(c) },
        querySelectorAll: () => vues.map(nom => ({ dataset: { vue: nom } }))
    };
}

// contexte : 'veille' ou 'partie' au chargement ; la veille et la partie ont chacune leur fragment
function creer(contexte, options = {}) {
    const horloge = { t: 0 };
    const minuteurs = [];
    let compteur = 0;
    const local = new Cible();
    local.volume = 1;
    local.muted = false;
    local.lectures = 0;
    local.pause = () => local.emettre('pause');
    local.play = () => { local.lectures += 1; local.emettre('playing'); return Promise.resolve(); };
    local.removeAttribute = () => {};
    local.load = () => {};
    const youtube = new Cible();
    youtube.replaceChildren = () => {};
    const demarrer = new Cible();
    demarrer.hidden = true;
    const document = new Cible();
    const evenements = [];
    document.dispatchEvent = evenement => { evenements.push(evenement.type); document.emettre(evenement.type); };
    const veille = racine({ extraitMinutes: '10', veilleMinutes: '1', fonduSecondes: '0', ...options.veille }, []);
    const partie = racine({ extraitMinutes: '5', intermedeTours: '2', son: 'false', fonduSecondes: '0',
        qrVisible: '5', qrCache: '15', ...options.partie }, options.vues || ['combat', 'jeu', 'global', 'image']);
    const elements = { 'zone-videos': new Cible(), 'lecteur-local': local, 'lecteur-youtube': youtube,
        'demarrer-video': demarrer, 'veille-rotation': contexte === 'veille' ? veille : null,
        'rotation': contexte === 'partie' ? partie : null, 'zone-affichage': new Cible() };
    document.getElementById = identifiant => elements[identifiant] || null;
    const demandes = [];
    const ajax = [];
    const contexteVm = {
        document, window: { location: { origin: 'http://localhost' } }, RotationVideo, Set, Promise, Array,
        CustomEvent: class { constructor(type) { this.type = type; } },
        performance: { now: () => horloge.t },
        setTimeout: (fonction, delai) => { minuteurs.push({ id: ++compteur, at: horloge.t + delai, fonction });
            return compteur; },
        clearTimeout: id => { const i = minuteurs.findIndex(m => m.id === id); if (i >= 0) { minuteurs.splice(i, 1); } },
        htmx: { ajax: (...arguments_) => ajax.push(arguments_) },
        fetch: url => {
            demandes.push(url);
            return Promise.resolve({ ok: true, status: 200,
                json: () => Promise.resolve({ entreeId: 1, type: 'LOCALE', source: '/videos/1/lecture' }) });
        }
    };
    vm.runInNewContext(fs.readFileSync(path.join(__dirname, '../../main/resources/static/js/affichage-videos.js'),
        'utf8'), contexteVm);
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
    // Remplacement du fragment par le contexte demandé (veille, partie ou null pour pause/victoire)
    function basculer(vers, reponse) {
        const detail = { target: { id: 'zone-affichage' }, shouldSwap: true, serverResponse: reponse || '<div>x</div>' };
        document.emettre('htmx:beforeSwap', { detail });
        if (detail.shouldSwap === false) {
            return detail;
        }
        elements['veille-rotation'] = vers === 'veille' ? veille : null;
        elements['rotation'] = vers === 'partie' ? partie : null;
        document.emettre('htmx:afterSettle');
        return detail;
    }
    return { document, elements, veille, partie, local, demandes, ajax, evenements, avancer, basculer,
        zone: elements['zone-videos'] };
}

const espace = () => ({ code: 'Space', key: ' ', repeat: false, empeche: false, preventDefault() { this.empeche = true; } });

test('au chargement pendant une partie, l intermède commence avant la première vidéo', async () => {
    const env = creer('partie');
    env.document.emettre('DOMContentLoaded');
    await attendre();
    // 2 tours x 3 vues (hors image) x 10 s
    assert.equal(env.demandes.length, 0);
    assert.equal(env.zone.hidden, true);
    assert.deepEqual(env.evenements, ['ludalex:intermede']);
    env.avancer(59999);
    await attendre();
    assert.equal(env.demandes.length, 0);
    env.avancer(1);
    await attendre();
    assert.equal(env.demandes.length, 1);
    assert.equal(env.local.lectures, 1);
});

test('l intermède dure le nombre de tours réglé sur les vues non vides', async () => {
    const env = creer('partie', { partie: { intermedeTours: '3' }, vues: ['combat', 'image'] });
    env.document.emettre('DOMContentLoaded');
    await attendre();
    env.avancer(29999);
    await attendre();
    assert.equal(env.demandes.length, 0);
    env.avancer(1);
    await attendre();
    assert.equal(env.demandes.length, 1);
});

test('l extrait de partie est suivi d un nouvel intermède', async () => {
    const env = creer('partie', { partie: { intermedeTours: '1' }, vues: ['combat'] });
    env.document.emettre('DOMContentLoaded');
    await attendre();
    env.avancer(10000);
    await attendre();
    assert.equal(env.zone.hidden, false);
    env.avancer(5 * 60000 - 1);
    assert.equal(env.zone.hidden, false);
    assert.equal(env.evenements.length, 1);
    env.avancer(1);
    assert.equal(env.zone.hidden, true);
    assert.equal(env.evenements.length, 2);
});

test('une partie qui démarre pendant une vidéo lance l intermède puis reprend la même vidéo', async () => {
    const env = creer('veille', { partie: { intermedeTours: '1' }, vues: ['combat'] });
    env.document.emettre('DOMContentLoaded');
    await attendre();
    assert.equal(env.demandes.length, 1);
    env.avancer(60000);
    env.basculer('partie', '<div id="rotation"></div>');
    assert.equal(env.zone.hidden, true);
    assert.deepEqual(env.evenements, ['ludalex:intermede']);
    env.avancer(9999);
    assert.equal(env.local.lectures, 1);
    env.avancer(1);
    await attendre();
    assert.equal(env.local.lectures, 2);
    assert.equal(env.demandes.length, 1);
});

test('au retour de l intermède de partie, la vidéo suivante démarre si le réglage le demande', async () => {
    const env = creer('veille', { veille: { repriseSuivante: 'true' },
        partie: { intermedeTours: '1', repriseSuivante: 'true' }, vues: ['combat'] });
    env.document.emettre('DOMContentLoaded');
    await attendre();
    env.basculer('partie', '<div id="rotation"></div>');
    env.avancer(10000);
    await attendre();
    assert.equal(env.demandes[1], '/affichage/video-suivante?apres=1');
});

test('les durées d extrait sont propres à chaque contexte', async () => {
    const env = creer('veille', { partie: { extraitMinutes: '5', intermedeTours: '1' }, vues: ['combat'] });
    env.document.emettre('DOMContentLoaded');
    await attendre();
    env.basculer('partie', '<div id="rotation"></div>');
    env.avancer(10000);
    await attendre();
    env.avancer(5 * 60000 - 1);
    assert.equal(env.zone.hidden, false);
    env.avancer(1);
    assert.equal(env.zone.hidden, true);
});

test('la vidéo est muette pendant une partie quand le son est désactivé', async () => {
    const env = creer('partie', { partie: { intermedeTours: '1', son: 'false' }, vues: ['combat'] });
    env.document.emettre('DOMContentLoaded');
    await attendre();
    env.avancer(10000);
    await attendre();
    assert.equal(env.local.muted, true);
});

test('la vidéo a du son pendant une partie quand le réglage est activé, et en veille', async () => {
    const env = creer('partie', { partie: { intermedeTours: '1', son: 'true' }, vues: ['combat'] });
    env.document.emettre('DOMContentLoaded');
    await attendre();
    env.avancer(10000);
    await attendre();
    assert.equal(env.local.muted, false);

    const veille = creer('veille', { partie: { son: 'false' } });
    veille.document.emettre('DOMContentLoaded');
    await attendre();
    assert.equal(veille.local.muted, false);
});

test('le son désactivé en partie ne déclenche aucun fondu avant une pause', async () => {
    const env = creer('partie', { partie: { intermedeTours: '1', son: 'false', fonduSecondes: '2' }, vues: ['combat'] });
    env.document.emettre('DOMContentLoaded');
    await attendre();
    env.avancer(10000);
    await attendre();
    const detail = env.basculer(null, '<div>pause</div>');
    assert.equal(detail.shouldSwap, true);
    assert.equal(env.ajax.length, 0);
});

test('le son activé en partie fond avant l écran de pause', async () => {
    const env = creer('partie', { partie: { intermedeTours: '1', son: 'true', fonduSecondes: '2' }, vues: ['combat'] });
    env.document.emettre('DOMContentLoaded');
    await attendre();
    env.avancer(10000);
    await attendre();
    const detail = env.basculer(null, '<div>pause</div>');
    assert.equal(detail.shouldSwap, false);
    env.avancer(2000);
    assert.equal(env.ajax.length, 1);
});

test('un remplacement partie vers partie ne fond pas et reprend la vidéo', async () => {
    const env = creer('partie', { partie: { intermedeTours: '1', son: 'true', fonduSecondes: '2' }, vues: ['combat'] });
    env.document.emettre('DOMContentLoaded');
    await attendre();
    env.avancer(10000);
    await attendre();
    const detail = env.basculer('partie', '<div id="rotation"></div>');
    assert.equal(detail.shouldSwap, true);
    assert.equal(env.ajax.length, 0);
    assert.equal(env.local.lectures, 2);
    assert.equal(env.demandes.length, 1);
});

test('la vidéo reprend après une pause de partie', async () => {
    const env = creer('partie', { partie: { intermedeTours: '1' }, vues: ['combat'] });
    env.document.emettre('DOMContentLoaded');
    await attendre();
    env.avancer(10000);
    await attendre();
    env.basculer(null);
    assert.equal(env.zone.hidden, true);
    env.basculer('partie', '<div id="rotation"></div>');
    assert.equal(env.zone.hidden, false);
    assert.equal(env.local.lectures, 2);
    assert.equal(env.demandes.length, 1);
});

test('le QR en surimpression clignote pendant la vidéo d une partie', async () => {
    const env = creer('partie', { partie: { intermedeTours: '1' }, vues: ['combat'] });
    env.document.emettre('DOMContentLoaded');
    await attendre();
    assert.equal(env.partie.classes.has('qr-compact'), false);
    env.avancer(10000);
    await attendre();
    assert.equal(env.partie.classes.has('qr-compact'), true);
    assert.equal(env.partie.classes.has('qr-cache'), false);
    env.avancer(4999);
    assert.equal(env.partie.classes.has('qr-cache'), false);
    env.avancer(1);
    assert.equal(env.partie.classes.has('qr-cache'), true);
    env.avancer(14999);
    assert.equal(env.partie.classes.has('qr-cache'), true);
    env.avancer(1);
    assert.equal(env.partie.classes.has('qr-cache'), false);
    env.avancer(5000);
    assert.equal(env.partie.classes.has('qr-cache'), true);
});

test('une durée cachée nulle laisse le QR visible en permanence', async () => {
    const env = creer('partie', { partie: { intermedeTours: '1', qrCache: '0' }, vues: ['combat'] });
    env.document.emettre('DOMContentLoaded');
    await attendre();
    env.avancer(10000);
    await attendre();
    env.avancer(120000);
    assert.equal(env.partie.classes.has('qr-compact'), true);
    assert.equal(env.partie.classes.has('qr-cache'), false);
});

test('le QR en surimpression disparaît pendant l intermède, la pause et la veille', async () => {
    const env = creer('partie', { partie: { intermedeTours: '1' }, vues: ['combat'] });
    env.document.emettre('DOMContentLoaded');
    await attendre();
    env.avancer(10000);
    await attendre();
    assert.equal(env.partie.classes.has('qr-compact'), true);
    env.avancer(5 * 60000);
    assert.equal(env.partie.classes.has('qr-compact'), false);
    assert.equal(env.partie.classes.has('qr-cache'), false);
    env.avancer(10000);
    await attendre();
    assert.equal(env.partie.classes.has('qr-compact'), true);
    env.basculer(null);
    assert.equal(env.partie.classes.has('qr-compact'), false);
});

test('aucun QR en surimpression en veille', async () => {
    const env = creer('veille');
    env.document.emettre('DOMContentLoaded');
    await attendre();
    assert.equal(env.partie.classes.has('qr-compact'), false);
});

test('la barre espace passe à la vidéo suivante pendant la vidéo d une partie seulement', async () => {
    const env = creer('partie', { partie: { intermedeTours: '1' }, vues: ['combat'] });
    env.document.emettre('DOMContentLoaded');
    await attendre();
    const pendantIntermede = espace();
    env.document.emettre('keydown', pendantIntermede);
    assert.equal(pendantIntermede.empeche, false);
    env.avancer(10000);
    await attendre();
    const pendantVideo = espace();
    env.document.emettre('keydown', pendantVideo);
    assert.equal(pendantVideo.empeche, true);
    assert.equal(env.demandes[1], '/affichage/video-suivante?apres=1');
});

test('recommencerPhase repart de la durée complète de la phase courante', () => {
    const rotation = new RotationVideo();
    rotation.configurer(300000, 30000);
    rotation.changerPhase();
    rotation.demarrer(0);
    rotation.suspendre(20000);
    assert.equal(rotation.reste(20000), 10000);
    rotation.recommencerPhase();
    assert.equal(rotation.reste(20000), 30000);
    rotation.changerPhase();
    rotation.demarrer(0);
    rotation.suspendre(100000);
    rotation.recommencerPhase();
    assert.equal(rotation.reste(100000), 300000);
});
