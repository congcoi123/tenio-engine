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

package com.tenio.engine.examples;
import com.tenio.engine.ecs.system.ExecuteSystem;
import com.tenio.engine.ecs.system.implement.Systems;
import com.tenio.engine.fsm.EntityManager;
import com.tenio.engine.fsm.MessageDispatcher;
import com.tenio.engine.world.InputPrediction;
import com.tenio.engine.world.WorldEntity;
import com.tenio.engine.world.WorldFrame;
import com.tenio.engine.world.WorldReplica;
import com.tenio.engine.world.WorldZone;
import com.tenio.engine.world.ZoneConfig;
import com.tenio.engine.world.ZoneDirectory;
import com.tenio.engine.world.ZoneTransfer;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

/**
 * Demonstrates an ordered local transport, acknowledged replication and a portal move.
 */
public final class OpenWorldExample {

    /** Fixed simulation duration per test tick, in nanoseconds. */
    private static final long STEP = 50_000_000;

    private OpenWorldExample() {
    }

    /**
     * Runs the example with manual steps so output is reproducible.
     *
     * @param args unused command-line arguments
     */
    public static void main(String[] args) {
        var config = new ZoneConfig(STEP, 3, 64, 16, 1000, 100, 16, 64);
        var stream = new AtomicReference<UUID>();
        var outbound = new AtomicReference<WorldFrame>();
        var portal = new AtomicReference<ZoneTransfer.Request>();
        var systems = new Systems().add((ExecuteSystem) delta -> {
            // Run application-owned ECS systems here on the zone writer.
        });
        systems.initialize();
        var dispatcher = new MessageDispatcher(new EntityManager());
        try (var town = new WorldZone("town", config, WorldZone.useEngineSystems(systems, dispatcher),
                zone -> outbound.set(zone.frame(stream.get())));
             var forest = new WorldZone("forest", config, delta -> {
             }, zone -> {
             })) {
            var directory = new ZoneDirectory();
            directory.register(town);
            directory.register(forest);
            var player = new WorldEntity(1, 1, 0, 0, 0, 0, 0);
            submit(town, zone -> {
                zone.spawn(player);
                zone.spawn(new WorldEntity(2, 2, 5, 0, 0, 0, 0));
                stream.set(zone.observe(player.id(), 12));
            });
            town.advance(STEP);

            var replica = new WorldReplica(stream.get());
            var join = outbound.get();
            if (replica.apply(join) != WorldReplica.ApplyResult.APPLIED) {
                throw new IllegalStateException("Could not initialize the replica");
            }
            var prediction = new InputPrediction<Float>(replica.get(player.id()), 16,
                    OpenWorldExample::move);
            if (!prediction.predict(1, 2f)) {
                throw new IllegalStateException("Prediction buffer is full");
            }
            submit(town, zone -> {
                zone.acknowledge(stream.get(), join.revision());
                if (zone.inputSequence(stream.get()) == 0) {
                    zone.update(move(zone.get(player.id()), 2f));
                    zone.recordInput(stream.get(), 1);
                }
            });
            town.advance(STEP);
            if (replica.apply(outbound.get()) != WorldReplica.ApplyResult.APPLIED) {
                throw new IllegalStateException("Could not apply the movement delta");
            }
            var corrected = prediction.reconcile(replica.get(player.id()), replica.inputSequence());
            System.out.println("Town tick " + replica.tick() + ", player x=" + corrected.x());

            submit(town, zone -> portal.set(zone.prepareTransfer(player.id(), "forest", -10, 4)));
            town.advance(STEP);
            if (directory.tryTransfer(portal.get()) != ZoneTransfer.Result.TRANSFERRED) {
                throw new IllegalStateException("Portal transfer failed");
            }
            submit(forest, zone -> {
                var arrived = zone.get(player.id());
                var newStream = zone.observe(arrived.id(), 12);
                System.out.println("Forest x=" + arrived.x() + ", new stream " + newStream);
            });
            forest.advance(STEP);
        } finally {
            systems.tearDown();
        }
    }

    private static WorldEntity move(WorldEntity state, float distance) {
        return state.at(state.x() + distance, state.y());
    }

    private static void submit(WorldZone zone, Consumer<WorldZone> command) {
        if (!zone.submit(command)) {
            throw new IllegalStateException("Zone cannot accept more work");
        }
    }
}
