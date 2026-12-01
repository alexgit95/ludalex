(function (global) {
    function RotationVideo() {
        this.phase = 'video';
        this.dureeVideo = 600000;
        this.dureeVeille = 60000;
        this.resteVideo = this.dureeVideo;
        this.resteVeille = this.dureeVeille;
        this.depuis = null;
    }

    // Reporte l'écart de durée sur le reste stocké : le temps déjà consommé dans la phase reste acquis.
    RotationVideo.prototype.configurer = function (extraitMs, veilleMs) {
        this.resteVideo = Math.max(0, this.resteVideo + extraitMs - this.dureeVideo);
        this.resteVeille = Math.max(0, this.resteVeille + veilleMs - this.dureeVeille);
        this.dureeVideo = extraitMs;
        this.dureeVeille = veilleMs;
    };

    RotationVideo.prototype.demarrer = function (maintenant) {
        if (this.depuis === null) {
            this.depuis = maintenant;
        }
    };

    RotationVideo.prototype.reste = function (maintenant) {
        var restant = this.phase === 'video' ? this.resteVideo : this.resteVeille;
        return Math.max(0, restant - (this.depuis === null ? 0 : Math.max(0, maintenant - this.depuis)));
    };

    RotationVideo.prototype.suspendre = function (maintenant) {
        var restant = this.reste(maintenant);
        if (this.phase === 'video') {
            this.resteVideo = restant;
        } else {
            this.resteVeille = restant;
        }
        this.depuis = null;
    };

    // Repart de zéro dans la phase courante (nouvel intermède de partie)
    RotationVideo.prototype.recommencerPhase = function () {
        this.depuis = null;
        if (this.phase === 'video') {
            this.resteVideo = this.dureeVideo;
        } else {
            this.resteVeille = this.dureeVeille;
        }
    };

    RotationVideo.prototype.changerPhase = function () {
        this.depuis = null;
        if (this.phase === 'video') {
            this.phase = 'veille';
            this.resteVeille = this.dureeVeille;
        } else {
            this.phase = 'video';
            this.resteVideo = this.dureeVideo;
        }
    };

    if (typeof module !== 'undefined' && module.exports) {
        module.exports = RotationVideo;
    } else {
        global.RotationVideo = RotationVideo;
    }
})(typeof window !== 'undefined' ? window : globalThis);