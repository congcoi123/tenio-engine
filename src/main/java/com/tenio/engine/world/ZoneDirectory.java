/*
The MIT License

Copyright (c) 2016-2027 kong <congcoi123@gmail.com>

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in
all copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
THE SOFTWARE.
*/

package com.tenio.engine.world;

import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Concurrent directory of in-process zones and an atomic portal transfer implementation.
 * Register and remove zones from application lifecycle code and close removed zones separately.
 * Entity IDs that can cross zones should be globally unique and owned by the application.
 */
public final class ZoneDirectory implements ZoneTransfer {

    private final ConcurrentMap<String, WorldZone> zones;
    private final ReentrantReadWriteLock membership;

    /**
     * Creates an empty directory.
     */
    public ZoneDirectory() {
        this.zones = new ConcurrentHashMap<>();
        this.membership = new ReentrantReadWriteLock();
    }

    /**
     * Registers a zone name if it is free.
     *
     * @param zone zone to route to
     * @return true if newly registered
     */
    public boolean register(WorldZone zone) {
        membership.writeLock().lock();
        try {
            return zones.putIfAbsent(zone.id(), zone) == null;
        } finally {
            membership.writeLock().unlock();
        }
    }

    /**
     * Removes exactly this zone instance from routing.
     *
     * @param zone previously registered zone
     * @return true if removed
     */
    public boolean unregister(WorldZone zone) {
        membership.writeLock().lock();
        try {
            return zones.remove(zone.id(), zone);
        } finally {
            membership.writeLock().unlock();
        }
    }

    /**
     * Resolves a zone for command routing.
     *
     * @param id zone ID
     * @return the currently registered zone, or null if unavailable
     */
    public WorldZone get(String id) {
        return zones.get(id);
    }

    /**
     * Moves an entity between two idle zones with both writers excluded. Source observers attached
     * to that entity are detached on commit. The destination application must open a new stream.
     * Call from a routing thread, outside simulation callbacks. BUSY can be retried with backoff.
     *
     * @param request authorized transfer request
     * @return transfer outcome
     */
    @Override
    public Result tryTransfer(Request request) {
        Objects.requireNonNull(request, "request");
        var source = zones.get(request.source());
        var destination = zones.get(request.destination());
        if (source == null || destination == null) {
            return Result.ZONE_UNAVAILABLE;
        }

        boolean sourceFirst = source.id().compareTo(destination.id()) < 0;
        var first = sourceFirst ? source : destination;
        var second = sourceFirst ? destination : source;
        if (!first.tryTransferLock()) {
            return Result.BUSY;
        }
        try {
            if (!second.tryTransferLock()) {
                return Result.BUSY;
            }
            try {
                return commit(request, source, destination);
            } finally {
                second.unlockTransfer();
            }
        } finally {
            first.unlockTransfer();
        }
    }

    private Result commit(Request request, WorldZone source, WorldZone destination) {
        if (!membership.readLock().tryLock()) {
            return Result.BUSY;
        }
        try {
            if (zones.get(request.source()) != source || zones.get(request.destination()) != destination
                    || source.isClosed() || destination.isClosed()) {
                return Result.ZONE_UNAVAILABLE;
            }
            var entity = source.findForTransfer(request.entityId());
            if (entity == null) {
                return Result.ENTITY_ABSENT;
            }
            if (!source.matchesTransfer(request)) {
                return Result.STALE_REQUEST;
            }
            if (!destination.insert(entity.at(request.x(), request.y()))) {
                return Result.DESTINATION_REJECTED;
            }
            source.removeForTransfer(entity.id());
            return Result.TRANSFERRED;
        } finally {
            membership.readLock().unlock();
        }
    }
}
