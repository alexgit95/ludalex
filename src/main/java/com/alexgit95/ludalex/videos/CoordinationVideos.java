package com.alexgit95.ludalex.videos;

import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

import org.springframework.stereotype.Component;

@Component
public class CoordinationVideos {
    private final ReentrantReadWriteLock verrou = new ReentrantReadWriteLock(true);

    public Lock lecture() {
        return verrou.readLock();
    }

    public Lock restauration() {
        return verrou.writeLock();
    }
}