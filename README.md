<p align="center">
  <a href="https://github.com/congcoi123/tenio">
    <img src="https://raw.githubusercontent.com/congcoi123/tenio/master/assets/tenio-github-logo.png" alt="TenIO — multiplayer game server framework">
  </a>
</p>

<h1 align="center">TenIO Engine</h1>

<p align="center">
  Java 21 game simulation, ECS, state machines, physics, and open-world zones.
</p>

<p align="center">
  <a href="https://github.com/congcoi123/tenio"><img src="https://img.shields.io/badge/Java-21%2B-ED8B00?style=flat&logo=openjdk&logoColor=white" alt="Java 21 or newer"></a>
  <a href="https://central.sonatype.com/artifact/io.github.congcoi123/tenio-engine"><img src="https://img.shields.io/maven-central/v/io.github.congcoi123/tenio-engine?style=flat&label=Maven%20Central" alt="Maven Central version"></a>
  <a href="https://javadoc.io/doc/io.github.congcoi123/tenio-engine"><img src="https://javadoc.io/badge2/io.github.congcoi123/tenio-engine/javadoc.svg" alt="API documentation"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-blue.svg?style=flat" alt="MIT license"></a>
</p>

<p align="center">
  <a href="https://github.com/congcoi123/tenio-engine/actions/workflows/maven.yml"><img src="https://github.com/congcoi123/tenio-engine/actions/workflows/maven.yml/badge.svg" alt="Maven build"></a>
  <a href="https://coveralls.io/github/congcoi123/tenio-engine?branch=master"><img src="https://coveralls.io/repos/github/congcoi123/tenio-engine/badge.svg?branch=master" alt="Test coverage"></a>
  <a href="https://github.com/congcoi123/tenio-engine/commits/master"><img src="https://img.shields.io/github/last-commit/congcoi123/tenio-engine?style=flat" alt="Latest commit"></a>
  <a href="https://github.com/congcoi123/tenio-engine/issues"><img src="https://img.shields.io/github/issues/congcoi123/tenio-engine?style=flat" alt="Open issues"></a>
  <a href="CONTRIBUTING.md"><img src="https://img.shields.io/badge/PRs-welcome-brightgreen.svg?style=flat" alt="Contributions welcome"></a>
  <a href="https://discord.gg/ybkNU87Psy"><img src="https://img.shields.io/discord/1146091189456613407?style=flat&logo=discord&logoColor=white&label=Discord" alt="Join the TenIO community"></a>
</p>

<p align="center">
  <a href="#installation">Installation</a> ·
  <a href="#quick-start">Quick start</a> ·
  <a href="#open-world-integration">Open-world integration</a> ·
  <a href="#build-and-benchmark">Build and benchmark</a> ·
  <a href="https://javadoc.io/doc/io.github.congcoi123/tenio-engine">Published API reference</a>
</p>

TenIO Engine supplies the game simulation layer for [TenIO](https://github.com/congcoi123/tenio).
Use it for room-based games, real-time matches or persistent 2D zones. Engine 1.1.0 adds an
optional world package to the existing ECS, FSM, heartbeat and physics APIs.

| Layer | Responsibility |
| --- | --- |
| [TenIO Core](https://github.com/congcoi123/tenio-core#readme) | Networking, sessions, rooms and generic command routing |
| TenIO Engine | ECS, FSM, heartbeat, 2D physics, fixed-step zones, area of interest and replication |
| Game application | Gameplay, entity schemas, protocol encoding, persistence and session-to-zone routing |

The [TenIO examples repository](https://github.com/congcoi123/tenio-examples#readme) covers the
broader framework. The [world example](examples/OpenWorldExample.java) in this repository runs
without a network service.

## Installation

Use a Java 21 JDK and Maven 3.9.x. Install the source version into your local Maven repository.

```sh
mvn -Dgpg.skip=true install
```

In the consuming application's POM, declare Engine 1.1.0.

```xml
<dependency>
    <groupId>io.github.congcoi123</groupId>
    <artifactId>tenio-engine</artifactId>
    <version>1.1.0</version>
</dependency>
```

See Maven Central for
[published versions](https://central.sonatype.com/artifact/io.github.congcoi123/tenio-engine).

## Quick start

The [runnable example](examples/OpenWorldExample.java) creates two zones, joins the first one,
applies a movement delta and prediction correction, then transfers to the second through a portal.
Run it from the project root.

```sh
mvn test-compile dependency:build-classpath -Dmdep.outputFile=target/classpath.txt
java -cp "target/classes:$(cat target/classpath.txt)" examples/OpenWorldExample.java
```

On Windows PowerShell, use the same Maven command and then run:

```powershell
java -cp "target/classes;$(Get-Content target/classpath.txt -Raw)" examples/OpenWorldExample.java
```

## Open-world integration

Map a persistent room or region to a `WorldZone` and route authorized commands from existing
session handlers. A standalone application can drive the same zone without Core.

| API | Use it to |
| --- | --- |
| `WorldZone`, `ZoneConfig` | Own simulation state and configure tick rate, ingress and catch-up limits |
| `WorldEntity`, `SpatialHash` | Represent immutable replicated state and query a circular area of interest (AOI) |
| `WorldFrame`, `WorldReplica` | Deliver snapshots, delta updates and visibility changes |
| `InputPrediction` | Reconcile local prediction by replaying inputs the server has yet to incorporate |
| `ZoneDirectory`, `ZoneTransfer` | Route zones and transfer replicated ownership through same-JVM portals |

1. Construct a `WorldZone` and choose one clock. Use `schedule(executor)`, drive `advance(nanos)`
   with an external monotonic clock, or install `asExecuteSystem()` in an existing ECS heartbeat.
2. Queue validated immutable inputs through `submit` and handle a full queue explicitly.
   Each tick consumes queued commands, advances gameplay at fixed delta, then runs replication.
   Use `useEngineSystems` to compose ECS and FSM. Use `WorldEntity.at(BaseGameEntity)` to copy a
   physics entity's position, then call `update` to move it in the spatial index.
3. Use `observe` to create a stream and send its ID over the application's control channel.
   `frame` returns the outstanding immutable frame until the application queues an acknowledgment.
   Acknowledge applied revisions and repeat the acknowledgment for a duplicate revision already
   applied by the replica. Queue `resynchronize` when the replica needs a fresh snapshot.
4. For local prediction, retain inputs in `InputPrediction` and reconcile only after accepting a
   frame. The authoritative input watermark is the last sequence whose effects are represented
   in simulation. Use timestamped authoritative samples and `interpolatePosition` for remote
   rendering.
5. After validating portal entry, create an ownership-bound request with `prepareTransfer`.
   Submit it to `ZoneTransfer` from the routing layer and retry `BUSY` with backoff.
   On success, switch the session route, coordinate game-specific state and inputs, and open
   a new replication stream.

Keep authoritative mutations on the zone writer. Send immutable frames to a bounded outbound
queue for serialization and transport outside the tick. Apply per-stream retransmit and timeout
policies, and monitor queue pressure and discarded elapsed time. Cancel scheduled drivers before
closing zones.

## Build and benchmark

```sh
mvn clean test checkstyle:check
mvn -Dtest=WorldPerformanceTest '-DargLine=-Xms256m -Xmx1g' test
```

The benchmark covers sparse AOI against brute force, spread-out visibility and a dense
hotspot. It reports tick percentiles, missed deadlines, allocation and GC time. The
[world audit and benchmark report](WORLD-REVIEW.md) documents the measured workloads, the
hotspot limit, and the remaining work for production and cross-process deployment.

## Project resources

- [Changelog](CHANGELOG.md)
- [Contribution guide](CONTRIBUTING.md) and [release checklist](CHECKLIST.md)
- [MIT license](LICENSE)
