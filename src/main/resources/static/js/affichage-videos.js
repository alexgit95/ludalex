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
    var repriseMode = 'reprendre';
    // Positions (secondes) par entrée de playlist, mode 'tour' ; perdues au rechargement complet
    var positions = {};
    var volumeActuel = 1;
    var fondu = null;
    var minuteurFondu = null;
    var suiviYoutube = null;
    var ouverture = false;
    var finFondue = false;
    var sortie = null;
    var retourApresPartie = false;
    var repli = false;
    var contexteCourant;
    var sonActif = false;
    var qrActif = null;
    var qrMinuteur = null;
    var DUREE_VUE_MS = 10000;

    // 'veille', 'partie' (rotation d'une partie en cours) ou null (pause, victoire, fragment en cours de remplacement)
    function contexte() {
        if (suspendu) {
            return null;
        }
        if (document.getElementById('veille-rotation') !== null) {
            return 'veille';
        }
        return document.getElementById('rotation') !== null ? 'partie' : null;
    }

    function racine() {
        return document.getElementById('veille-rotation') || document.getElementById('rotation');
    }

    function muet() {
        return contexte() === 'partie' && !sonActif;
    }

    function emettre(nom) {
        if (typeof CustomEvent === 'function' && typeof document.dispatchEvent === 'function') {
            document.dispatchEvent(new CustomEvent(nom));
        }
    }

    // Vues d'un tour de la rotation de partie (hors diaporama, retiré quand une vidéo est lisible)
    function compterVues(element) {
        if (!element || typeof element.querySelectorAll !== 'function') {
            return 1;
        }
        var total = 0;
        Array.prototype.forEach.call(element.querySelectorAll('[data-vue]'), function (vue) {
            if (vue.dataset.vue !== 'image') {
                total += 1;
            }
        });
        return Math.max(1, total);
    }

    function annulerQr() {
        if (qrMinuteur !== null) {
            clearTimeout(qrMinuteur);
            qrMinuteur = null;
        }
    }

    function retirerQr() {
        annulerQr();
        if (qrActif && qrActif.classList) {
            qrActif.classList.remove('qr-compact');
            qrActif.classList.remove('qr-cache');
        }
        qrActif = null;
    }

    // Petit QR de fin de partie sur la vidéo : visible puis caché, en boucle (caché = 0 : permanent)
    function majQr() {
        var element = document.getElementById('rotation');
        var actif = element !== null && element.classList && contexte() === 'partie' && !zone.hidden;
        if (!actif) {
            retirerQr();
            return;
        }
        if (qrActif === element) {
            return;
        }
        retirerQr();
        qrActif = element;
        element.classList.add('qr-compact');
        element.classList.remove('qr-cache');
        var visible = parseInt(element.dataset.qrVisible, 10);
        var cache = parseInt(element.dataset.qrCache, 10);
        visible = (visible > 0 ? visible : 5) * 1000;
        cache = (cache >= 0 ? cache : 15) * 1000;
        if (cache === 0) {
            return;
        }
        (function alterner(visibleMaintenant) {
            qrMinuteur = setTimeout(function () {
                if (visibleMaintenant) {
                    element.classList.add('qr-cache');
                } else {
                    element.classList.remove('qr-cache');
                }
                alterner(!visibleMaintenant);
            }, visibleMaintenant ? visible : cache);
        })(true);
    }

    function afficherZone() {
        zone.hidden = false;
        majQr();
    }

    function masquerZone() {
        zone.hidden = true;
        majQr();
    }

    function enDiffusion() {
        return contexte() !== null;
    }

    // L'image suit la courbe du volume : le fondu visuel est synchrone du fondu audio
    function fixerOpacite(valeur) {
        var reduit = typeof window.matchMedia === 'function'
            && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
        [local, conteneurYoutube].forEach(function (lecteur) {
            if (lecteur.style) {
                lecteur.style.opacity = String(reduit ? 1 : valeur);
            }
        });
    }

    function fixerVolume(valeur) {
        volumeActuel = valeur;
        fixerOpacite(valeur);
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
        var element = racine();
        if (!element || !element.dataset || (element.dataset.repliImages === 'true') === valeur) {
            return;
        }
        element.dataset.repliImages = valeur ? 'true' : 'false';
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
        if (!enDiffusion() || cycle.phase !== 'video' || !actuelle) {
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
        masquerZone();
    }

    function passerEnVeille() {
        if (!enDiffusion() || cycle.phase !== 'video') {
            return;
        }
        arreterCompte();
        pauseLecteur();
        cycle.changerPhase();
        masquerZone();
        lancerVeille();
    }

    function lancerVeille() {
        if (!enDiffusion() || cycle.phase !== 'veille') {
            return;
        }
        if (contexte() === 'partie') {
            emettre('ludalex:intermede');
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
        afficherZone();
        demarrer.hidden = true;
        local.hidden = !actuelle || actuelle.type !== 'LOCALE';
        conteneurYoutube.hidden = !actuelle || actuelle.type !== 'YOUTUBE';
    }

    function demanderDemarrage() {
        if (!enDiffusion() || cycle.phase !== 'video') {
            return;
        }
        arreterCompte();
        annulerVerification();
        afficherZone();
        local.hidden = true;
        conteneurYoutube.hidden = true;
        demarrer.hidden = false;
    }

    function jouer() {
        if (!actuelle || !enDiffusion() || cycle.phase !== 'video') {
            return;
        }
        afficherLecteur();
        surveillerChargement();
        ouverture = true;
        finFondue = false;
        if (actuelle.type === 'LOCALE') {
            var videoDemandee = actuelle;
            fixerVolume(fonduMs > 0 ? 0 : 1);
            local.muted = muet();
            var promesse = local.play();
            if (promesse && typeof promesse.catch === 'function') {
                promesse.catch(function (erreur) {
                        if (actuelle !== videoDemandee || !enDiffusion() || cycle.phase !== 'video'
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
            if (muet() && typeof lecteurYoutube.mute === 'function') {
                lecteurYoutube.mute();
            } else {
                lecteurYoutube.unMute();
            }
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

    // Position à mémoriser pour la vidéo interrompue ; rien si elle est quasi terminée ou inconnue
    function positionCourante() {
        var temps;
        var duree;
        if (actuelle && actuelle.type === 'LOCALE') {
            temps = local.currentTime;
            duree = local.duration;
        } else if (lecteurYoutube && typeof lecteurYoutube.getCurrentTime === 'function') {
            temps = lecteurYoutube.getCurrentTime();
            duree = typeof lecteurYoutube.getDuration === 'function' ? lecteurYoutube.getDuration() : NaN;
        }
        if (!(temps > 0) || (isFinite(duree) && duree - temps < 1)) {
            return null;
        }
        return temps;
    }

    // memoriser : retour après la veille ou une partie en mode 'tour' ; sinon (fin, erreur, saut) la position est oubliée
    function suivant(memoriser) {
        if (!enDiffusion() || cycle.phase !== 'video' || recherche) {
            return;
        }
        var apres = actuelle ? actuelle.entreeId : curseur;
        if (actuelle) {
            var position = memoriser === true ? positionCourante() : null;
            if (position === null) {
                delete positions[actuelle.entreeId];
            } else {
                positions[actuelle.entreeId] = position;
            }
        }
        curseur = apres;
        actuelle = null;
        detruireLecteur();
        arreterCompte();
        masquerZone();
        recherche = true;
        var demande = ++sequence;
        var url = '/affichage/video-suivante' + (apres === null ? '' : '?apres=' + encodeURIComponent(apres));
        fetch(url, { cache: 'no-store', credentials: 'same-origin' }).then(function (reponse) {
            if (!reponse.ok) {
                throw new Error('Lecture indisponible');
            }
            return reponse.status === 204 ? null : reponse.json();
        }).then(function (video) {
            if (demande !== sequence || !enDiffusion()) {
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
            var debut = repriseMode === 'tour' ? positions[video.entreeId] : undefined;
            if (video.type === 'LOCALE') {
                local.src = video.source;
                if (debut > 0) {
                    local.currentTime = debut;
                }
                jouer();
            } else if (video.type === 'YOUTUBE') {
                creerYoutube(video, debut);
            } else {
                echec();
            }
        }).catch(function () {
            if (demande === sequence && enDiffusion()) {
                recherche = false;
                attente = setTimeout(suivant, 60000);
            }
        });
    }

    function echec() {
        if (!actuelle || !enDiffusion() || cycle.phase !== 'video') {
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

    function creerYoutube(video, debut) {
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
            var variables = { autoplay: 0, playsinline: 1, controls: 1, origin: window.location.origin };
            if (debut > 0) {
                variables.start = Math.floor(debut);
            }
            lecteurYoutube = new window.YT.Player(cible, {
                videoId: video.source,
                playerVars: variables,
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
                            if (enDiffusion() && cycle.phase === 'video') {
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
                            if (enDiffusion() && evenement.data === window.YT.PlayerState.BUFFERING) {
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

    // La phase 'veille' du cycle est l'intermède : la veille en minutes, ou N tours de la rotation d'une partie
    function appliquerDurees() {
        var element = racine();
        var donnees = element && element.dataset ? element.dataset : {};
        var enPartie = contexte() === 'partie';
        var extrait = parseInt(donnees.extraitMinutes, 10);
        var pause;
        if (enPartie) {
            var tours = parseInt(donnees.intermedeTours, 10);
            pause = tours > 0 ? tours * compterVues(element) * DUREE_VUE_MS : 0;
        } else {
            pause = parseInt(donnees.veilleMinutes, 10) * 60000;
        }
        if (extrait > 0 && pause > 0) {
            cycle.configurer(extrait * 60000, pause);
        }
        sonActif = enPartie && donnees.son === 'true';
        var duree = parseInt(donnees.fonduSecondes, 10);
        if (duree >= 0) {
            fonduMs = enPartie && !sonActif ? 0 : duree * 1000;
        }
        if (element) {
            repriseMode = donnees.reprise === 'suivante' || donnees.reprise === 'tour' ? donnees.reprise : 'reprendre';
            if (repli) {
                signalerRepli(true);
            }
        }
    }

    function reprendre(retourVideo) {
        suspendu = false;
        var precedent = contexteCourant;
        var nouveau = contexte();
        contexteCourant = nouveau;
        appliquerDurees();
        if (nouveau === null) {
            suspendre();
            return;
        }
        // Partie qui démarre ou écran ouvert pendant une partie : intermède immédiat, qui commence par la confrontation
        if (nouveau === 'partie' && precedent !== 'partie') {
            if (cycle.phase === 'video' && (precedent === 'veille' || precedent === undefined)) {
                cycle.changerPhase();
            } else if (cycle.phase === 'veille') {
                cycle.recommencerPhase();
            }
        }
        if (cycle.phase === 'veille') {
            masquerZone();
            lancerVeille();
        } else if (actuelle) {
            if (retourVideo === true && repriseMode !== 'reprendre') {
                suivant(repriseMode === 'tour');
            } else {
                jouer();
            }
        } else {
            suivant();
        }
    }

    local.addEventListener('playing', function () {
        if (enDiffusion() && actuelle && actuelle.type === 'LOCALE' && cycle.phase === 'video') {
            ouvrir();
            lancerCompte();
        } else {
            local.pause();
        }
    });
    local.addEventListener('timeupdate', function () {
        if (enDiffusion() && actuelle && actuelle.type === 'LOCALE' && cycle.phase === 'video') {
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
        if (!enDiffusion() || cycle.phase !== 'video' || zone.hidden) {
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

    function contexteDe(reponse) {
        if (reponse.indexOf('id="veille-rotation"') !== -1) {
            return 'veille';
        }
        return reponse.indexOf('id="rotation"') !== -1 ? 'partie' : null;
    }

    // Quand le prochain écran change de contexte (partie, pause, victoire), le son décroît avant le remplacement du fragment
    function fondreAvantPartie(detail) {
        var reponse = detail.serverResponse || (detail.xhr && detail.xhr.responseText) || '';
        if (fonduMs <= 0 || !enDiffusion() || cycle.phase !== 'video' || !actuelle || zone.hidden
                || contexteDe(reponse) === contexte()) {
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
            retourApresPartie = contexte() === null;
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