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