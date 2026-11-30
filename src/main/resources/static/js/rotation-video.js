(function (global) {
    function RotationVideo() {
        this.phase = 'video';
        this.resteVideo = 600000;
        this.resteVeille = 60000;
        this.depuis = null;
    }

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

    RotationVideo.prototype.changerPhase = function () {
        this.depuis = null;
        if (this.phase === 'video') {
            this.phase = 'veille';
            this.resteVeille = 60000;
        } else {
            this.phase = 'video';
            this.resteVideo = 600000;
        }
    };

    if (typeof module !== 'undefined' && module.exports) {
        module.exports = RotationVideo;
    } else {
        global.RotationVideo = RotationVideo;
    }
})(typeof window !== 'undefined' ? window : globalThis);