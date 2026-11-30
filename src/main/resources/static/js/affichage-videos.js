(function () {
    var cycle = new RotationVideo();
    var zone = document.getElementById('zone-videos');
    var local = document.getElementById('lecteur-local');
    var conteneurYoutube = document.getElementById('lecteur-youtube');
    var demarrer = document.getElementById('demarrer-video');
    var actuelle = null;
    var curseur = null;
    var lecteurYoutube = null;
    var youtubePret = false;
    var identiteYoutube = null;
    var chargementYoutube = null;
    var minuteur = null;
    var attente = null;
    var verification = null;
    var sequence = 0;
    var recherche = false;
    var erreurs = new Set();
    var suspendu = false;

    function enVeille() {
        return !suspendu && document.getElementById('veille-rotation') !== null;
    }

    function annulerMinuteur() {
        if (minuteur !== null) {
            clearTimeout(minuteur);
            minuteur = null;
        }
    }

    function annulerAttente() {
        if (attente !== null) {
            clearTimeout(attente);
            attente = null;
        }
    }

    function annulerVerification() {
        if (verification !== null) {
            clearTimeout(verification);
            verification = null;
        }
    }

    function arreterCompte() {
        annulerMinuteur();
        cycle.suspendre(performance.now());
    }

    function lancerCompte() {
        if (!enVeille() || cycle.phase !== 'video' || !actuelle) {
            return;
        }
        annulerVerification();
        erreurs.clear();
        demarrer.hidden = true;
        cycle.demarrer(performance.now());
        annulerMinuteur();
        minuteur = setTimeout(passerEnVeille, cycle.reste(performance.now()));
    }

    function pauseLecteur() {
        if (actuelle && actuelle.type === 'LOCALE') {
            local.pause();
        } else if (lecteurYoutube && typeof lecteurYoutube.pauseVideo === 'function') {
            lecteurYoutube.pauseVideo();
        }
    }

    function suspendre() {
        sequence += 1;
        recherche = false;
        annulerAttente();
        annulerVerification();
        arreterCompte();
        pauseLecteur();
        zone.hidden = true;
    }

    function passerEnVeille() {
        if (!enVeille() || cycle.phase !== 'video') {
            return;
        }
        arreterCompte();
        pauseLecteur();
        cycle.changerPhase();
        zone.hidden = true;
        lancerVeille();
    }

    function lancerVeille() {
        if (!enVeille() || cycle.phase !== 'veille') {
            return;
        }
        cycle.demarrer(performance.now());
        annulerMinuteur();
        minuteur = setTimeout(function () {
            cycle.suspendre(performance.now());
            cycle.changerPhase();
            reprendre();
        }, cycle.reste(performance.now()));
    }

    function surveillerChargement() {
        annulerVerification();
        verification = setTimeout(echec, 30000);
    }

    function afficherLecteur() {
        zone.hidden = false;
        demarrer.hidden = true;
        local.hidden = !actuelle || actuelle.type !== 'LOCALE';
        conteneurYoutube.hidden = !actuelle || actuelle.type !== 'YOUTUBE';
    }

    function demanderDemarrage() {
        if (!enVeille() || cycle.phase !== 'video') {
            return;
        }
        arreterCompte();
        annulerVerification();
        zone.hidden = false;
        local.hidden = true;
        conteneurYoutube.hidden = true;
        demarrer.hidden = false;
    }

    function jouer() {
        if (!actuelle || !enVeille() || cycle.phase !== 'video') {
            return;
        }
        afficherLecteur();
        surveillerChargement();
        if (actuelle.type === 'LOCALE') {
            var videoDemandee = actuelle;
            local.muted = false;
            var promesse = local.play();
            if (promesse && typeof promesse.catch === 'function') {
                promesse.catch(function (erreur) {
                        if (actuelle !== videoDemandee || !enVeille() || cycle.phase !== 'video'
                            || erreur.name === 'AbortError') {
                        return;
                    }
                    if (erreur.name === 'NotAllowedError') {
                        demanderDemarrage();
                    } else {
                        echec();
                    }
                });
            }
        } else if (youtubePret && lecteurYoutube && typeof lecteurYoutube.playVideo === 'function') {
            lecteurYoutube.unMute();
            lecteurYoutube.playVideo();
        }
    }

    function detruireLecteur() {
        annulerVerification();
        local.pause();
        local.removeAttribute('src');
        local.load();
        if (lecteurYoutube && typeof lecteurYoutube.destroy === 'function') {
            lecteurYoutube.destroy();
        }
        lecteurYoutube = null;
        youtubePret = false;
        identiteYoutube = null;
        conteneurYoutube.replaceChildren();
    }

    function suivant() {
        if (!enVeille() || cycle.phase !== 'video' || recherche) {
            return;
        }
        var apres = actuelle ? actuelle.entreeId : curseur;
        curseur = apres;
        actuelle = null;
        detruireLecteur();
        arreterCompte();
        zone.hidden = true;
        recherche = true;
        var demande = ++sequence;
        var url = '/affichage/video-suivante' + (apres === null ? '' : '?apres=' + encodeURIComponent(apres));
        fetch(url, { cache: 'no-store', credentials: 'same-origin' }).then(function (reponse) {
            if (!reponse.ok) {
                throw new Error('Lecture indisponible');
            }
            return reponse.status === 204 ? null : reponse.json();
        }).then(function (video) {
            if (demande !== sequence || !enVeille()) {
                return;
            }
            recherche = false;
            if (!video || erreurs.has(video.entreeId)) {
                erreurs.clear();
                attente = setTimeout(suivant, 60000);
                return;
            }
            actuelle = video;
            if (video.type === 'LOCALE') {
                local.src = video.source;
                jouer();
            } else if (video.type === 'YOUTUBE') {
                creerYoutube(video);
            } else {
                echec();
            }
        }).catch(function () {
            if (demande === sequence && enVeille()) {
                recherche = false;
                attente = setTimeout(suivant, 60000);
            }
        });
    }

    function echec() {
        if (!actuelle || !enVeille() || cycle.phase !== 'video') {
            return;
        }
        erreurs.add(actuelle.entreeId);
        suivant();
    }

    function chargerYoutube() {
        if (window.YT && typeof window.YT.Player === 'function') {
            return Promise.resolve();
        }
        if (!chargementYoutube) {
            chargementYoutube = new Promise(function (resolve, reject) {
                var precedent = window.onYouTubeIframeAPIReady;
                var script = document.createElement('script');
                var expiration = setTimeout(function () {
                    nettoyer();
                    reject(new Error('YouTube indisponible'));
                }, 15000);
                function nettoyer() {
                    clearTimeout(expiration);
                    if (window.onYouTubeIframeAPIReady === pret) {
                        window.onYouTubeIframeAPIReady = precedent;
                    }
                    script.remove();
                }
                function pret() {
                    nettoyer();
                    if (typeof precedent === 'function') {
                        precedent();
                    }
                    resolve();
                }
                window.onYouTubeIframeAPIReady = pret;
                script.src = 'https://www.youtube.com/iframe_api';
                script.onerror = function () {
                    nettoyer();
                    reject(new Error('YouTube indisponible'));
                };
                document.head.appendChild(script);
            }).catch(function (erreur) {
                chargementYoutube = null;
                throw erreur;
            });
        }
        return chargementYoutube;
    }

    function creerYoutube(video) {
        var identite = {};
        identiteYoutube = identite;
        afficherLecteur();
        surveillerChargement();
        chargerYoutube().then(function () {
            if (identiteYoutube !== identite || !actuelle || actuelle.entreeId !== video.entreeId) {
                return;
            }
            var cible = document.createElement('div');
            conteneurYoutube.replaceChildren(cible);
            lecteurYoutube = new window.YT.Player(cible, {
                videoId: video.source,
                playerVars: { autoplay: 0, playsinline: 1, controls: 1, origin: window.location.origin },
                events: {
                    onReady: function () {
                        if (identiteYoutube === identite && actuelle && actuelle.entreeId === video.entreeId) {
                            youtubePret = true;
                            jouer();
                        }
                    },
                    onStateChange: function (evenement) {
                        if (identiteYoutube !== identite || !actuelle || actuelle.entreeId !== video.entreeId) {
                            return;
                        }
                        if (evenement.data === window.YT.PlayerState.PLAYING) {
                            if (enVeille() && cycle.phase === 'video') {
                                lancerCompte();
                            } else {
                                pauseLecteur();
                            }
                        } else if (evenement.data === window.YT.PlayerState.ENDED) {
                            suivant();
                        } else if (cycle.phase === 'video') {
                            arreterCompte();
                            if (enVeille() && evenement.data === window.YT.PlayerState.BUFFERING) {
                                surveillerChargement();
                            }
                        }
                    },
                    onError: function () {
                        if (identiteYoutube === identite && actuelle && actuelle.entreeId === video.entreeId) {
                            echec();
                        }
                    },
                    onAutoplayBlocked: function () {
                        if (identiteYoutube === identite && actuelle && actuelle.entreeId === video.entreeId) {
                            demanderDemarrage();
                        }
                    }
                }
            });
        }).catch(function () {
            if (identiteYoutube === identite && actuelle && actuelle.entreeId === video.entreeId) {
                echec();
            }
        });
    }

    function appliquerDurees() {
        var veille = document.getElementById('veille-rotation');
        var donnees = veille && veille.dataset ? veille.dataset : {};
        var extrait = parseInt(donnees.extraitMinutes, 10);
        var pause = parseInt(donnees.veilleMinutes, 10);
        if (extrait > 0 && pause > 0) {
            cycle.configurer(extrait * 60000, pause * 60000);
        }
    }

    function reprendre() {
        suspendu = false;
        appliquerDurees();
        if (!enVeille()) {
            suspendre();
        } else if (cycle.phase === 'veille') {
            zone.hidden = true;
            lancerVeille();
        } else if (actuelle) {
            jouer();
        } else {
            suivant();
        }
    }

    local.addEventListener('playing', function () {
        if (enVeille() && actuelle && actuelle.type === 'LOCALE' && cycle.phase === 'video') {
            lancerCompte();
        } else {
            local.pause();
        }
    });
    local.addEventListener('pause', function () {
        if (cycle.phase === 'video') {
            arreterCompte();
        }
    });
    local.addEventListener('waiting', function () {
        if (cycle.phase === 'video') {
            arreterCompte();
            surveillerChargement();
        }
    });
    local.addEventListener('ended', function () {
        if (actuelle && actuelle.type === 'LOCALE') {
            suivant();
        }
    });
    local.addEventListener('error', function () {
        if (actuelle && actuelle.type === 'LOCALE') {
            echec();
        }
    });
    demarrer.addEventListener('click', jouer);
    document.addEventListener('DOMContentLoaded', reprendre);
    document.addEventListener('htmx:beforeSwap', function (evenement) {
        if (evenement.detail.target && evenement.detail.target.id === 'zone-affichage'
                && evenement.detail.shouldSwap !== false) {
            suspendu = true;
            suspendre();
        }
    });
    document.addEventListener('htmx:afterSettle', reprendre);
})();