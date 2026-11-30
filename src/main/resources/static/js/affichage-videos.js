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
    var fonduMs = 2000;
    var repriseSuivante = false;
    var volumeActuel = 1;
    var fondu = null;
    var minuteurFondu = null;
    var suiviYoutube = null;
    var ouverture = false;
    var finFondue = false;
    var sortie = null;
    var retourApresPartie = false;
    var repli = false;

    function enVeille() {
        return !suspendu && document.getElementById('veille-rotation') !== null;
    }

    function fixerVolume(valeur) {
        volumeActuel = valeur;
        if (actuelle && actuelle.type === 'LOCALE') {
            local.volume = valeur;
        } else if (lecteurYoutube && typeof lecteurYoutube.setVolume === 'function') {
            lecteurYoutube.setVolume(Math.round(valeur * 100));
        }
    }

    function arreterFondu() {
        if (fondu !== null) {
            clearTimeout(fondu);
            fondu = null;
        }
    }

    function annulerFonduPlanifie() {
        if (minuteurFondu !== null) {
            clearTimeout(minuteurFondu);
            minuteurFondu = null;
        }
    }

    function annulerSuiviYoutube() {
        if (suiviYoutube !== null) {
            clearTimeout(suiviYoutube);
            suiviYoutube = null;
        }
    }

    // Fondu linéaire du volume du lecteur ; un fondu de durée nulle applique la cible immédiatement
    function lancerFondu(de, vers, dureeMs, fin) {
        arreterFondu();
        if (dureeMs <= 0) {
            fixerVolume(vers);
            if (fin) {
                fin();
            }
            return;
        }
        var pas = 50;
        var total = Math.max(1, Math.round(dureeMs / pas));
        var i = 0;
        (function etape() {
            i += 1;
            fixerVolume(de + (vers - de) * i / total);
            if (i >= total) {
                fondu = null;
                if (fin) {
                    fin();
                }
            } else {
                fondu = setTimeout(etape, pas);
            }
        })();
    }

    function planifierFondu(reste) {
        annulerFonduPlanifie();
        if (fonduMs <= 0) {
            return;
        }
        var duree = Math.min(fonduMs, reste);
        minuteurFondu = setTimeout(function () {
            minuteurFondu = null;
            lancerFondu(volumeActuel, 0, duree);
        }, reste - duree);
    }

    function surveillerFin(restantSecondes) {
        if (fonduMs <= 0 || finFondue || !isFinite(restantSecondes)) {
            return;
        }
        if (restantSecondes * 1000 <= fonduMs) {
            finFondue = true;
            lancerFondu(volumeActuel, 0, Math.max(0, restantSecondes * 1000));
        }
    }

    function suivreFinYoutube(identite) {
        annulerSuiviYoutube();
        suiviYoutube = setTimeout(function () {
            suiviYoutube = null;
            if (identiteYoutube !== identite || !lecteurYoutube) {
                return;
            }
            if (typeof lecteurYoutube.getDuration === 'function' && typeof lecteurYoutube.getCurrentTime === 'function') {
                surveillerFin(lecteurYoutube.getDuration() - lecteurYoutube.getCurrentTime());
            }
            suivreFinYoutube(identite);
        }, 500);
    }

    function ouvrir() {
        if (ouverture) {
            ouverture = false;
            if (fonduMs > 0) {
                lancerFondu(0, 1, fonduMs);
            }
        }
    }

    // Repli sur les images de veille quand aucune vid\u00e9o n'est lisible, signal\u00e9 \u00e0 affichage.js
    function signalerRepli(valeur) {
        repli = valeur;
        var veille = document.getElementById('veille-rotation');
        if (!veille || !veille.dataset || (veille.dataset.repliImages === 'true') === valeur) {
            return;
        }
        veille.dataset.repliImages = valeur ? 'true' : 'false';
        if (typeof CustomEvent === 'function' && typeof document.dispatchEvent === 'function') {
            document.dispatchEvent(new CustomEvent('ludalex:veille-modifiee'));
        }
    }

    function annulerMinuteur() {
        if (minuteur !== null) {
            clearTimeout(minuteur);
            minuteur = null;
        }
        annulerFonduPlanifie();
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
        signalerRepli(false);
        demarrer.hidden = true;
        cycle.demarrer(performance.now());
        annulerMinuteur();
        var reste = cycle.reste(performance.now());
        minuteur = setTimeout(passerEnVeille, reste);
        if (fondu === null && volumeActuel < 1 && reste > fonduMs) {
            fixerVolume(1);
        }
        planifierFondu(reste);
    }

    function pauseLecteur() {
        arreterFondu();
        annulerSuiviYoutube();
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
            reprendre(true);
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
        ouverture = true;
        finFondue = false;
        if (actuelle.type === 'LOCALE') {
            var videoDemandee = actuelle;
            fixerVolume(fonduMs > 0 ? 0 : 1);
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
            fixerVolume(fonduMs > 0 ? 0 : 1);
            lecteurYoutube.unMute();
            lecteurYoutube.playVideo();
        }
    }

    function detruireLecteur() {
        annulerVerification();
        arreterFondu();
        annulerSuiviYoutube();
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
                signalerRepli(true);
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
                                ouvrir();
                                lancerCompte();
                                suivreFinYoutube(identite);
                            } else {
                                pauseLecteur();
                            }
                        } else if (evenement.data === window.YT.PlayerState.ENDED) {
                            suivant();
                        } else if (cycle.phase === 'video') {
                            annulerSuiviYoutube();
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
        var duree = parseInt(donnees.fonduSecondes, 10);
        if (duree >= 0) {
            fonduMs = duree * 1000;
        }
        if (veille) {
            repriseSuivante = donnees.repriseSuivante === 'true';
            if (repli) {
                signalerRepli(true);
            }
        }
    }

    function reprendre(retourVideo) {
        suspendu = false;
        appliquerDurees();
        if (!enVeille()) {
            suspendre();
        } else if (cycle.phase === 'veille') {
            zone.hidden = true;
            lancerVeille();
        } else if (actuelle) {
            if (retourVideo === true && repriseSuivante) {
                suivant();
            } else {
                jouer();
            }
        } else {
            suivant();
        }
    }

    local.addEventListener('playing', function () {
        if (enVeille() && actuelle && actuelle.type === 'LOCALE' && cycle.phase === 'video') {
            ouvrir();
            lancerCompte();
        } else {
            local.pause();
        }
    });
    local.addEventListener('timeupdate', function () {
        if (enVeille() && actuelle && actuelle.type === 'LOCALE' && cycle.phase === 'video') {
            surveillerFin(local.duration - local.currentTime);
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
    document.addEventListener('DOMContentLoaded', function () { reprendre(false); });
    document.addEventListener('keydown', function (evenement) {
        if ((evenement.code !== 'Space' && evenement.key !== ' ') || !demarrer.hidden) {
            return;
        }
        if (!enVeille() || cycle.phase !== 'video' || zone.hidden) {
            return;
        }
        evenement.preventDefault();
        if (!evenement.repeat) {
            suivant();
        }
    });
    // Le focus pris par l'iframe YouTube capterait l'espace : il est rendu au document
    if (typeof window.addEventListener === 'function') {
        window.addEventListener('blur', function () {
            setTimeout(function () {
                var actif = document.activeElement;
                if (actif && actif.tagName === 'IFRAME' && typeof actif.blur === 'function') {
                    actif.blur();
                    window.focus();
                }
            }, 0);
        });
    }

    // Quand une partie interrompt la vidéo, le son décroît avant le remplacement du fragment
    function fondreAvantPartie(detail) {
        var reponse = detail.serverResponse || (detail.xhr && detail.xhr.responseText) || '';
        if (fonduMs <= 0 || !enVeille() || cycle.phase !== 'video' || !actuelle || zone.hidden
                || reponse.indexOf('id="veille-rotation"') !== -1) {
            return false;
        }
        detail.shouldSwap = false;
        if (sortie === 'fondu') {
            return true;
        }
        sortie = 'fondu';
        lancerFondu(volumeActuel, 0, fonduMs, function () {
            sortie = 'prete';
            if (typeof htmx !== 'undefined' && typeof htmx.ajax === 'function') {
                htmx.ajax('GET', '/affichage/etat', { source: document.getElementById('zone-affichage'),
                    target: '#zone-affichage', swap: 'outerHTML' });
            }
        });
        return true;
    }
    document.addEventListener('htmx:beforeSwap', function (evenement) {
        if (evenement.detail.target && evenement.detail.target.id === 'zone-affichage'
                && evenement.detail.shouldSwap !== false) {
            if (sortie !== 'prete' && fondreAvantPartie(evenement.detail)) {
                return;
            }
            sortie = null;
            retourApresPartie = document.getElementById('veille-rotation') === null;
            suspendu = true;
            suspendre();
        }
    });
    document.addEventListener('htmx:afterSettle', function () {
        var retour = retourApresPartie;
        retourApresPartie = false;
        reprendre(retour);
    });
})();