package com.alexgit95.ludalex.sauvegarde;

import java.io.IOException;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class AccesRestauration extends OncePerRequestFilter {
    private final ReentrantReadWriteLock verrou = new ReentrantReadWriteLock(true);
    private volatile boolean disponible;

    public Lock exclusif() {
        return verrou.writeLock();
    }

    public boolean estDisponible() {
        return disponible;
    }

    public void ouvrir() {
        disponible = true;
    }

    public void fermer() {
        disponible = false;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest requete, HttpServletResponse reponse, FilterChain chaine)
            throws ServletException, IOException {
        if (!disponible) {
            reponse.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            return;
        }
        String chemin = requete.getServletPath();
        if (chemin == null || chemin.isEmpty()) {
            chemin = requete.getRequestURI().substring(requete.getContextPath().length());
        }
        if ("POST".equals(requete.getMethod()) && "/admin/sauvegarde/restaurer".equals(chemin)) {
            chaine.doFilter(requete, reponse);
            return;
        }
        verrou.readLock().lock();
        try {
            if (!disponible) {
                reponse.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
                return;
            }
            chaine.doFilter(requete, reponse);
        } finally {
            verrou.readLock().unlock();
        }
    }
}