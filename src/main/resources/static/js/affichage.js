(function () {
    var ECHECS_MAX = 3;
    var echecs = 0;
    var minuteur = null;
    var zoneCourante = null;
    var changerOrientation = null;
    var actualiserVeille = null;
    var redemarrerRotation = null;

    // Session Cloudflare expirée ou réseau coupé : on recharge la page entière pour que Cloudflare redemande la connexion
    document.addEventListener('htmx:afterRequest', function (evenement) {
        if (evenement.detail.successful) {
            echecs = 0;
            return;
        }
        echecs += 1;
        if (echecs >= ECHECS_MAX) {
            window.location.reload();
        }
    });

    function demarrerAffichage() {
        var zone = document.getElementById('zone-affichage');
        if (zone === zoneCourante) {
            return;
        }
        zoneCourante = zone;
        if (minuteur !== null) {
            clearInterval(minuteur);
            minuteur = null;
        }
        changerOrientation = null;
        actualiserVeille = null;
        redemarrerRotation = null;
        var conteneur = document.getElementById('diaporama');
        if (!conteneur) {
            return;
        }
        var images = (conteneur.dataset.images || '').split('|').filter(Boolean);
        var couches = conteneur.querySelectorAll('.couche');
        var vide = conteneur.querySelector('.veille-vide');
        var indexes = { portrait: null, paysage: null };
        var active = 0;
        var suivante = null;
        var rotation = document.getElementById('rotation');
        var veille = document.getElementById('veille-rotation');
        var racine = rotation || veille;
        var vues = racine ? Array.from(racine.querySelectorAll('[data-vue]')) : [];
        var qrLancement = veille ? veille.querySelector('.qr-lancement') : null;
        var ordre = [];
        var position = 0;
        var imagesAffichees = 1;
        var imagesDepuisGalerie = 1;
        var prochainRecapitulatif = 2 + Math.floor(Math.random() * 4);
        var vueVeille = 'image';

        function sansImages() {
            return !!racine && racine.dataset.videos === 'true' && racine.dataset.repliImages !== 'true';
        }

        // Rotation de partie : une image du diaporama entre chaque vue, sauf quand une vidéo est lisible
        function construireOrdre() {
            var liste = [];
            ['combat', 'jeu', 'global'].forEach(function (nom) {
                if (nom === 'combat' || rotation.querySelector('[data-vue="' + nom + '"]')) {
                    liste.push(nom);
                    if (!sansImages()) {
                        liste.push('image');
                    }
                }
            });
            return liste;
        }
        if (rotation) {
            ordre = construireOrdre();
        }

        function actualiserRotation() {
            var courante = ordre[position];
            ordre = construireOrdre();
            var index = ordre.indexOf(courante);
            if (index >= 0) {
                position = index;
            } else {
                position = Math.min(position, ordre.length - 1);
                afficherVue(ordre[position]);
            }
        }

        // Veille entre deux extraits vidéo : statistiques et QR de lancement permanent, sans image
        function appliquerStatistiques() {
            var galerie = veille.querySelector('[data-vue="global"]');
            veille.classList.add('stats-seules');
            couches.forEach(function (couche) {
                couche.classList.remove('visible');
                couche.style.backgroundImage = '';
            });
            suivante = null;
            vues.forEach(function (vue) {
                vue.hidden = vue.dataset.vue !== (galerie ? 'global' : 'image');
            });
            vide.hidden = !!galerie;
            if (qrLancement) {
                qrLancement.hidden = false;
            }
        }

        function actualiserMode() {
            if (rotation) {
                actualiserRotation();
                return;
            }
            if (!veille) {
                return;
            }
            if (sansImages()) {
                appliquerStatistiques();
            } else if (veille.classList.contains('stats-seules')) {
                veille.classList.remove('stats-seules');
                vueVeille = 'image';
                afficherVue('image');
            }
        }

        function afficherImage(avancer, changement) {
            if (sansImages()) {
                return;
            }
            var mode = window.matchMedia('(orientation: portrait)').matches ? 'portrait' : 'paysage';
            var selection = images.filter(function (url) {
                var nom = url.substring(url.lastIndexOf('/') + 1);
                return (nom.indexOf('portrait_') === 0) === (mode === 'portrait');
            });
            if (changement) {
                couches.forEach(function (couche) {
                    couche.classList.remove('visible');
                    couche.style.backgroundImage = '';
                });
            }
            vide.hidden = selection.length > 0;
            if (selection.length === 0) {
                couches.forEach(function (couche) { couche.classList.remove('visible'); });
                suivante = null;
                return;
            }
            if (indexes[mode] === null) {
                indexes[mode] = Math.floor(Math.random() * selection.length);
            } else if (avancer) {
                indexes[mode] = (indexes[mode] + 1) % selection.length;
            }
            var cible = 1 - active;
            couches[cible].style.backgroundImage = 'url("' + selection[indexes[mode]] + '")';
            couches[cible].classList.add('visible');
            couches[active].classList.remove('visible');
            active = cible;
            suivante = new Image();
            suivante.src = selection[(indexes[mode] + 1) % selection.length];
        }

        function afficherVue(nom) {
            vues.forEach(function (vue) {
                vue.hidden = vue.dataset.vue !== nom;
                vue.classList.toggle('revele-podium', !vue.hidden && nom === 'jeu');
            });
            if (nom === 'image') {
                afficherImage(true, false);
            }
            if (qrLancement) {
                qrLancement.hidden = nom !== 'image' || imagesAffichees % 2 === 0;
            }
        }

        changerOrientation = function () {
            if ((veille && vueVeille === 'image') || (rotation && ordre[position] === 'image')) {
                afficherImage(false, true);
            } else {
                couches.forEach(function (couche) {
                    couche.classList.remove('visible');
                    couche.style.backgroundImage = '';
                });
                suivante = null;
            }
        };
        if (veille) {
            afficherImage(false, false);
            actualiserMode();
        }
        actualiserVeille = actualiserMode;
        function avancer() {
            if (veille) {
                actualiserMode();
                if (sansImages()) {
                    return;
                }
            }
            if (rotation) {
                position = (position + 1) % ordre.length;
                afficherVue(ordre[position]);
            } else if (veille && vueVeille === 'global') {
                vueVeille = 'image';
                imagesAffichees += 1;
                imagesDepuisGalerie = 1;
                prochainRecapitulatif = 2 + Math.floor(Math.random() * 4);
                afficherVue('image');
            } else if (veille && veille.querySelector('[data-vue="global"]')
                    && imagesDepuisGalerie >= prochainRecapitulatif) {
                vueVeille = 'global';
                afficherVue('global');
            } else if (veille) {
                imagesAffichees += 1;
                imagesDepuisGalerie += 1;
                afficherImage(true, false);
                if (qrLancement) {
                    qrLancement.hidden = imagesAffichees % 2 === 0;
                }
            }
        }

        function demarrerMinuteur() {
            if (minuteur !== null) {
                clearInterval(minuteur);
            }
            minuteur = setInterval(avancer, 10000);
        }
        demarrerMinuteur();

        // Début d'un intermède de partie : la rotation repart de la confrontation, au rythme des tours comptés
        redemarrerRotation = function () {
            if (!rotation) {
                return;
            }
            position = 0;
            afficherVue(ordre[0]);
            demarrerMinuteur();
        };
    }

    document.addEventListener('DOMContentLoaded', demarrerAffichage);
    document.addEventListener('htmx:afterSettle', demarrerAffichage);
    document.addEventListener('ludalex:veille-modifiee', function () {
        if (actualiserVeille) {
            actualiserVeille();
        }
    });
    document.addEventListener('ludalex:intermede', function () {
        if (redemarrerRotation) {
            redemarrerRotation();
        }
    });
    window.matchMedia('(orientation: portrait)').addEventListener('change', function () {
        if (changerOrientation) {
            changerOrientation();
        }
    });

    // Écran maintenu allumé quand le navigateur le permet (HTTPS)
    var verrou = null;
    function garderAllume() {
        if (!('wakeLock' in navigator)) {
            return;
        }
        navigator.wakeLock.request('screen').then(function (obtenu) { verrou = obtenu; }).catch(function () { /* facultatif */ });
    }
    document.addEventListener('DOMContentLoaded', garderAllume);
    document.addEventListener('visibilitychange', function () {
        if (document.visibilityState === 'visible' && (verrou === null || verrou.released)) {
            garderAllume();
        }
    });
})();
