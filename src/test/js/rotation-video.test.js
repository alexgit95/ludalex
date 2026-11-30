const test = require('node:test');
const assert = require('node:assert/strict');
const RotationVideo = require('../../main/resources/static/js/rotation-video.js');

test('cumule les vidéos et ne compte pas les interruptions', () => {
    const rotation = new RotationVideo();
    rotation.demarrer(0);
    rotation.suspendre(180000);
    rotation.demarrer(240000);
    assert.equal(rotation.reste(660000), 0);
    rotation.suspendre(660000);
    rotation.changerPhase();
    assert.equal(rotation.phase, 'veille');
    rotation.demarrer(660000);
    rotation.suspendre(690000);
    assert.equal(rotation.reste(790000), 30000);
    rotation.demarrer(790000);
    assert.equal(rotation.reste(820000), 0);
    rotation.changerPhase();
    assert.equal(rotation.phase, 'video');
    assert.equal(rotation.reste(820000), 600000);
});

test('ne démarre pas le temps vidéo pendant le chargement', () => {
    const rotation = new RotationVideo();
    assert.equal(rotation.reste(300000), 600000);
    rotation.demarrer(300000);
    rotation.suspendre(360000);
    assert.equal(rotation.reste(500000), 540000);
});
test('allonge l\'extrait en conservant le temps déjà lu', () => {
    const rotation = new RotationVideo();
    rotation.demarrer(0);
    rotation.suspendre(420000);
    rotation.configurer(900000, 60000);
    assert.equal(rotation.reste(420000), 480000);
});

test('réduit l\'extrait sous le temps écoulé : bascule immédiate', () => {
    const rotation = new RotationVideo();
    rotation.demarrer(0);
    rotation.suspendre(420000);
    rotation.configurer(300000, 60000);
    assert.equal(rotation.reste(420000), 0);
});

test('applique les nouvelles durées aux phases suivantes', () => {
    const rotation = new RotationVideo();
    rotation.configurer(300000, 180000);
    assert.equal(rotation.reste(0), 300000);
    rotation.changerPhase();
    assert.equal(rotation.reste(0), 180000);
    rotation.changerPhase();
    assert.equal(rotation.reste(0), 300000);
});

test('ajuste la veille en cours selon le temps déjà écoulé', () => {
    const rotation = new RotationVideo();
    rotation.changerPhase();
    rotation.demarrer(0);
    rotation.suspendre(30000);
    rotation.configurer(600000, 120000);
    assert.equal(rotation.reste(30000), 90000);
    rotation.configurer(600000, 20000);
    assert.equal(rotation.reste(30000), 0);
});
