const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const path = require('node:path');

class Cible {
    constructor() { this.listeners = {}; }
    addEventListener(nom, fonction) { (this.listeners[nom] ||= []).push(fonction); }
    emettre(nom, evenement = {}) { (this.listeners[nom] || []).forEach(fonction => fonction(evenement)); }
}

function creer(dataset, avecGalerie) {
    const classes = new Set();
    const vue = (nom, hidden) => ({ dataset: { vue: nom }, hidden, classList: { toggle() {} } });
    const vues = [vue('image', false)];
    if (avecGalerie) {
        vues.push(vue('global', true));
    }
    const couches = [0, 1].map(() => ({ classList: { add() {}, remove() {} }, style: {} }));
    const vide = { hidden: true };
    const qr = { hidden: true };
    const conteneur = { dataset: { images: '/diaporama/a.svg|/diaporama/b.svg' },
        querySelectorAll: () => couches, querySelector: () => vide };
    const veille = { dataset, classList: { add: c => classes.add(c), remove: c => classes.delete(c),
        contains: c => classes.has(c) },
        querySelectorAll: () => vues,
        querySelector: selecteur => selecteur === '.qr-lancement' ? qr
            : selecteur === '[data-vue="global"]' ? (avecGalerie ? vues[1] : null) : null };
    const document = new Cible();
    const elements = { 'zone-affichage': {}, diaporama: conteneur, 'veille-rotation': veille };
    document.getElementById = identifiant => elements[identifiant] || null;
    const intervalles = [];
    const contexte = {
        document, navigator: {}, Math, Image: function () {}, Array, Boolean,
        window: { matchMedia: () => ({ matches: false, addEventListener() {} }) },
        setInterval: fonction => { intervalles.push(fonction); return intervalles.length; },
        clearInterval: () => {}
    };
    vm.runInNewContext(fs.readFileSync(path.join(__dirname, '../../main/resources/static/js/affichage.js'), 'utf8'),
        contexte);
    document.emettre('DOMContentLoaded');
    return { document, veille, vues, vide, qr, classes, couches, intervalles };
}

test('veille avec vidéos : statistiques et QR permanent sans images', () => {
    const env = creer({ videos: 'true' }, true);
    assert.equal(env.classes.has('stats-seules'), true);
    assert.equal(env.vues[0].hidden, true);
    assert.equal(env.vues[1].hidden, false);
    assert.equal(env.qr.hidden, false);
    assert.equal(env.vide.hidden, true);
    env.intervalles[0]();
    assert.equal(env.vues[0].hidden, true);
    assert.equal(env.vues[1].hidden, false);
    assert.equal(env.qr.hidden, false);
});

test('veille avec vidéos et sans historique : titre et QR', () => {
    const env = creer({ videos: 'true' }, false);
    assert.equal(env.vues[0].hidden, false);
    assert.equal(env.vide.hidden, false);
    assert.equal(env.qr.hidden, false);
});

test('veille sans playlist : diaporama d images conservé', () => {
    const env = creer({ videos: 'false' }, true);
    assert.equal(env.classes.has('stats-seules'), false);
    assert.equal(env.vues[0].hidden, false);
});

test('repli sur les images quand aucune vidéo n est lisible', () => {
    const env = creer({ videos: 'true' }, true);
    assert.equal(env.classes.has('stats-seules'), true);
    env.veille.dataset.repliImages = 'true';
    env.document.emettre('ludalex:veille-modifiee');
    assert.equal(env.classes.has('stats-seules'), false);
    assert.equal(env.vues[0].hidden, false);
    assert.equal(env.vues[1].hidden, true);
});
