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
const LOCALE = id => ({ entreeId: id, type: 'LOCALE', source: '/videos/' + id + '/lecture' });

// Playlist de vidéos dans l'ordre ; le serveur simulé renvoie l'entrée qui suit « apres », en boucle
function creer(reprise, playlist) {
    const horloge = { t: 0 };
    const minuteurs = [];
    let compteur = 0;
    const local = new Cible();
    local.volume = 1;
    local.currentTime = 0;
    local.duration = NaN;
    // Un vrai lecteur repart de zéro à chaque nouvelle source
    let source = '';
    Object.defineProperty(local, 'src', { get: () => source, set: valeur => { source = valeur; local.currentTime = 0; } });
    local.pause = () => local.emettre('pause');
    local.play = () => { local.emettre('playing'); return Promise.resolve(); };
    local.removeAttribute = () => {};
    local.load = () => {};
    const youtube = new Cible();
    youtube.replaceChildren = () => {};
    const demarrer = new Cible();
    demarrer.hidden = true;
    const document = new Cible();
    document.createElement = () => ({});
    const veille = { dataset: { extraitMinutes: '3', veilleMinutes: '1', fonduSecondes: '0', reprise } };
    const elements = { 'zone-videos': new Cible(), 'lecteur-local': local, 'lecteur-youtube': youtube,
        'demarrer-video': demarrer, 'veille-rotation': veille, 'zone-affichage': new Cible() };
    document.getElementById = identifiant => elements[identifiant] || null;
    const joueurs = [];
    const demandes = [];
    const fenetre = { location: { origin: 'http://localhost' }, YT: { PlayerState: { PLAYING: 1, ENDED: 0 },
        Player: function (cible, options) {
            joueurs.push(options);
            this.temps = 0;
            this.playVideo = () => options.events.onStateChange({ data: 1 });
            this.pauseVideo = () => {};
            this.unMute = () => {};
            this.mute = () => {};
            this.setVolume = () => {};
            this.getCurrentTime = () => this.temps;
            this.getDuration = () => 1000;
            this.destroy = () => {};
            joueur.courant = this;
            setImmediate(() => options.events.onReady());
        } } };
    const joueur = { courant: null };
    const contexte = {
        document, window: fenetre, RotationVideo, Set, Promise,
        performance: { now: () => horloge.t },
        setTimeout: (fonction, delai) => { minuteurs.push({ id: ++compteur, at: horloge.t + delai, fonction });
            return compteur; },
        clearTimeout: id => { const i = minuteurs.findIndex(m => m.id === id); if (i >= 0) { minuteurs.splice(i, 1); } },
        fetch: url => {
            demandes.push(url);
            const apres = /apres=(\d+)/.exec(url);
            const index = apres ? playlist.findIndex(v => v.entreeId === Number(apres[1])) + 1 : 0;
            return Promise.resolve({ ok: true, status: 200, json: () => Promise.resolve(playlist[index % playlist.length]) });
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
    return { document, elements, local, demandes, joueurs, joueur, avancer };
}

// Lit la vidéo courante 3 minutes (le temps de lecture avance avec l'horloge), puis traverse la veille
async function extraitEtVeille(env) {
    const depart = env.local.currentTime;
    env.avancer(3 * 60000 - 1);
    env.local.currentTime = depart + 180;
    env.avancer(1);
    env.avancer(60000);
    await attendre();
}

test('tour de playlist : chaque vidéo reprend à sa position quand le tour revient', async () => {
    const env = creer('tour', [LOCALE(1), LOCALE(2)]);
    env.document.emettre('DOMContentLoaded');
    await attendre();
    assert.equal(env.local.src, '/videos/1/lecture');
    await extraitEtVeille(env);
    assert.equal(env.local.src, '/videos/2/lecture');
    assert.equal(env.local.currentTime, 0);
    await extraitEtVeille(env);
    assert.equal(env.local.src, '/videos/1/lecture');
    assert.equal(env.local.currentTime, 180);
    await extraitEtVeille(env);
    assert.equal(env.local.src, '/videos/2/lecture');
    assert.equal(env.local.currentTime, 180);
});

test('suivante : la vidéo interrompue repart du début', async () => {
    const env = creer('suivante', [LOCALE(1), LOCALE(2)]);
    env.document.emettre('DOMContentLoaded');
    await attendre();
    await extraitEtVeille(env);
    env.local.currentTime = 0;
    await extraitEtVeille(env);
    assert.equal(env.local.src, '/videos/1/lecture');
    assert.equal(env.local.currentTime, 0);
});

test('tour de playlist : une vidéo terminée repart de zéro au tour suivant', async () => {
    const env = creer('tour', [LOCALE(1), LOCALE(2)]);
    env.document.emettre('DOMContentLoaded');
    await attendre();
    await extraitEtVeille(env);
    env.local.currentTime = 50;
    env.local.emettre('ended');
    await attendre();
    assert.equal(env.local.src, '/videos/1/lecture');
    assert.equal(env.local.currentTime, 180);
    await extraitEtVeille(env);
    assert.equal(env.local.src, '/videos/2/lecture');
    assert.equal(env.local.currentTime, 0);
});

test('tour de playlist : le saut à la barre espace ne mémorise aucune position', async () => {
    const env = creer('tour', [LOCALE(1), LOCALE(2)]);
    env.document.emettre('DOMContentLoaded');
    await attendre();
    env.local.currentTime = 90;
    env.document.emettre('keydown', { code: 'Space', key: ' ', repeat: false, preventDefault() {} });
    await attendre();
    assert.equal(env.local.src, '/videos/2/lecture');
    env.document.emettre('keydown', { code: 'Space', key: ' ', repeat: false, preventDefault() {} });
    await attendre();
    assert.equal(env.local.src, '/videos/1/lecture');
    assert.equal(env.local.currentTime, 0);
});

test('tour de playlist : une playlist d une seule vidéo reprend à sa position', async () => {
    const env = creer('tour', [LOCALE(1)]);
    env.document.emettre('DOMContentLoaded');
    await attendre();
    await extraitEtVeille(env);
    assert.equal(env.local.src, '/videos/1/lecture');
    assert.equal(env.local.currentTime, 180);
});

test('tour de playlist : une même vidéo dans deux playlists a une position par entrée', async () => {
    const env = creer('tour', [LOCALE(1), { ...LOCALE(2), source: '/videos/1/lecture' }]);
    env.document.emettre('DOMContentLoaded');
    await attendre();
    await extraitEtVeille(env);
    assert.equal(env.local.currentTime, 0);
    await extraitEtVeille(env);
    assert.equal(env.local.currentTime, 180);
});

test('tour de playlist : une vidéo YouTube reprend avec le paramètre start', async () => {
    const env = creer('tour', [{ entreeId: 1, type: 'YOUTUBE', source: 'abc' }, LOCALE(2)]);
    env.document.emettre('DOMContentLoaded');
    await attendre();
    await attendre();
    assert.equal(env.joueurs[0].playerVars.start, undefined);
    env.joueur.courant.temps = 120.7;
    env.avancer(3 * 60000);
    env.avancer(60000);
    await attendre();
    assert.equal(env.local.src, '/videos/2/lecture');
    env.avancer(3 * 60000);
    env.avancer(60000);
    await attendre();
    await attendre();
    assert.equal(env.joueurs[1].playerVars.start, 120);
});
