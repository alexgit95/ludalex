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

// Rotation d'une partie en cours : vues présentes (hors image) et jeu de données de l'élément
function creer(dataset, noms = ['combat', 'jeu', 'global']) {
    const vues = ['combat', 'image', ...noms.filter(nom => nom !== 'combat')].map(nom =>
        ({ dataset: { vue: nom }, hidden: nom !== 'combat', classList: { toggle() {} } }));
    const couches = [0, 1].map(() => ({ classList: { add() {}, remove() {} }, style: {} }));
    const vide = { hidden: true };
    const conteneur = { dataset: { images: '/diaporama/a.svg|/diaporama/b.svg' },
        querySelectorAll: () => couches, querySelector: () => vide };
    const rotation = { dataset, querySelectorAll: () => vues,
        querySelector: selecteur => vues.find(vue => selecteur === '[data-vue="' + vue.dataset.vue + '"]') || null };
    const document = new Cible();
    const elements = { 'zone-affichage': {}, diaporama: conteneur, rotation, 'veille-rotation': null };
    document.getElementById = identifiant => elements[identifiant] || null;
    const etat = { intervalles: [], arretes: 0 };
    const contexte = {
        document, navigator: {}, Math, Image: function () {}, Array, Boolean,
        window: { matchMedia: () => ({ matches: false, addEventListener() {} }) },
        setInterval: fonction => { etat.intervalles.push(fonction); return etat.intervalles.length; },
        clearInterval: () => { etat.arretes += 1; }
    };
    vm.runInNewContext(fs.readFileSync(path.join(__dirname, '../../main/resources/static/js/affichage.js'), 'utf8'),
        contexte);
    document.emettre('DOMContentLoaded');
    const visible = () => vues.filter(vue => !vue.hidden).map(vue => vue.dataset.vue).join();
    const avancer = () => etat.intervalles[etat.intervalles.length - 1]();
    return { document, rotation, vues, etat, visible, avancer };
}

test('sans vidéo, une image du diaporama est intercalée entre chaque vue', () => {
    const env = creer({ videos: 'false' });
    const suite = [env.visible()];
    for (let i = 0; i < 6; i++) { env.avancer(); suite.push(env.visible()); }
    assert.deepEqual(suite, ['combat', 'image', 'jeu', 'image', 'global', 'image', 'combat']);
});

test('avec une vidéo lisible, la rotation ne comporte plus d image', () => {
    const env = creer({ videos: 'true' });
    const suite = [env.visible()];
    for (let i = 0; i < 4; i++) { env.avancer(); suite.push(env.visible()); }
    assert.deepEqual(suite, ['combat', 'jeu', 'global', 'combat', 'jeu']);
});

test('une vue d historique vide est sautée sans image', () => {
    const env = creer({ videos: 'true' }, ['combat', 'global']);
    const suite = [env.visible()];
    for (let i = 0; i < 3; i++) { env.avancer(); suite.push(env.visible()); }
    assert.deepEqual(suite, ['combat', 'global', 'combat', 'global']);
});

test('sans aucun historique, la rotation se réduit à la confrontation', () => {
    const env = creer({ videos: 'true' }, ['combat']);
    env.avancer();
    assert.equal(env.visible(), 'combat');
});

test('les images reviennent quand aucune vidéo n est lisible', () => {
    const env = creer({ videos: 'true' });
    env.avancer();
    assert.equal(env.visible(), 'jeu');
    env.rotation.dataset.repliImages = 'true';
    env.document.emettre('ludalex:veille-modifiee');
    env.avancer();
    assert.equal(env.visible(), 'image');
    env.avancer();
    assert.equal(env.visible(), 'global');
});

test('les images disparaissent de nouveau quand une vidéo redevient lisible', () => {
    const env = creer({ videos: 'true', repliImages: 'true' });
    env.avancer();
    assert.equal(env.visible(), 'image');
    env.rotation.dataset.repliImages = 'false';
    env.document.emettre('ludalex:veille-modifiee');
    assert.equal(env.visible(), 'jeu');
    env.avancer();
    assert.equal(env.visible(), 'global');
});

test('un intermède de partie relance la rotation à la confrontation', () => {
    const env = creer({ videos: 'true' });
    env.avancer();
    env.avancer();
    assert.equal(env.visible(), 'global');
    const arretes = env.etat.arretes;
    const intervalles = env.etat.intervalles.length;
    env.document.emettre('ludalex:intermede');
    assert.equal(env.visible(), 'combat');
    assert.equal(env.etat.arretes, arretes + 1);
    assert.equal(env.etat.intervalles.length, intervalles + 1);
    env.avancer();
    assert.equal(env.visible(), 'jeu');
});
