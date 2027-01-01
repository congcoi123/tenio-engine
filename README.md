<p align="center">
  <a href="https://github.com/congcoi123/tenio">
    <img src="https://raw.githubusercontent.com/congcoi123/tenio/master/assets/tenio-github-logo.png" alt="TenIO — multiplayer game server framework">
  </a>
</p>

<h1 align="center">TenIO Engine</h1>

<p align="center">
  Game simulation, entity systems, and open-world zones for Java 21.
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
  <a href="#engine-features">Engine features</a> ·
  <a href="#installation">Installation</a> ·
  <a href="#quick-start">Quick start</a> ·
  <a href="#open-world-integration">Open-world integration</a> ·
  <a href="#build-and-benchmark">Build and benchmark</a> ·
  <a href="./docs/WORLD-REVIEW.md">World integration guide</a> ·
  <a href="https://javadoc.io/doc/io.github.congcoi123/tenio-engine">Published API reference</a>
</p>

TenIO Engine is the game simulation library in [TenIO](https://github.com/congcoi123/tenio).
Use its entity systems, state machines, and 2D physics in a room-based game, a real-time match,
or an authoritative open-world zone. It can run independently or alongside TenIO Core.

| Layer | Responsibility |
| --- | --- |
| [TenIO Core](https://github.com/congcoi123/tenio-core#readme) | Transport providers, players, rooms, command routing, and network operations |
| TenIO Engine | Game simulation, entity lifecycles, local visibility, and authoritative world-state frames |
| TenIO Open World (optional) | Durable checkpoints, cross-process entity handoff, and capacity-based zone placement |
| Game application | Game rules, command validation, game data schema, wire encoding, and player routing |

## Engine features

| Area | Support |
| --- | --- |
| Entity-component system (ECS) | Fresh entity identities, exact component ownership, bounded pools, and systems for initialization, execution, rendering, and teardown |
| Finite-state machines (FSM) | Entity states, transitions, and immediate or delayed messages |
| Heartbeat | Bounded game-loop ownership, delayed messages, and an ECS adapter |
| 2D physics and debugging | Vectors, geometry, movement and steering utilities, and optional desktop debug rendering |
| [Open-world simulation](#open-world-integration) | Fixed-step zones, bounded command queues, spatial-hash area of interest (AOI), snapshots, and acknowledged deltas |

## Open-world integration

The optional `com.tenio.engine.world` package gives each region a `WorldZone`. In a Core-backed
game, map players or rooms to zones and submit validated inputs from your command handlers.

| Feature | Release status | API and scope |
| --- | --- | --- |
| Area of interest | Implemented | `SpatialHash` and `WorldZone.observe` provide circular 2D interest queries and optional game-specific filtering. |
| Entity management | Implemented | `WorldZone` owns its registry. `WorldEntity` carries immutable replicated state, and the application owns gameplay components. |
| Fixed-timestep simulation | Implemented | `WorldZone` and `ZoneConfig` provide a single writer per zone, bounded command ingress, and capped catch-up. |
| State synchronization | Implemented | `WorldFrame`, `WorldReplica`, and `InputPrediction` support snapshots, acknowledged deltas, resynchronization, and local input replay. The application supplies the transport. |
| Persistent world state | Companion module | `tenio-open-world` checkpoints and restores application-defined entity snapshots. |
| Cross-zone player transfer | Same JVM in Engine | `ZoneDirectory` and `ZoneTransfer` move replicated entity ownership within one JVM. `tenio-open-world` adds durable cross-JVM handoff, with player routing and import handled by the application. |
| Dynamic zone allocation | Companion module | `tenio-open-world` assigns inactive zones based on live worker capacity and publishes routes after restore. |

1. Choose one clock per zone. Use `schedule(executor)`, drive `advance(nanos)` from an external
   monotonic clock, or add `asExecuteSystem()` to an ECS heartbeat.
2. Send immutable commands through `submit` and handle queue rejection. Each tick drains its
   command budget, runs simulation, then publishes frames. Use `useEngineSystems` to compose
   ECS and FSM, and `WorldEntity.at(BaseGameEntity)` to copy position from the 2D physics layer.
3. Use `observe` to open a stream. Pass immutable frames to a bounded outbound queue for transport
   outside the tick. Acknowledge applied revisions and request `resynchronize` on a missing
   baseline. Reconcile predicted inputs using the authoritative input sequence in the frame.
4. Validate portal entry on the source writer and call `prepareTransfer`. Submit the request
   through `ZoneTransfer` outside the simulation callback. After a successful transfer, route the
   player to the destination and open a fresh replication stream.

Keep authoritative mutations on the zone writer. Monitor command queue pressure, discarded
elapsed time, and slow observers. Cancel scheduled drivers before closing zones. The
[world guide](./docs/WORLD-REVIEW.md) details the failure boundaries and remaining limitations.

## Build and benchmark

Run correctness checks, tests, and package verification with Java 21 and Maven:

```sh
java verification/CheckClassDocumentation.java
mvn clean verify -Dgpg.skip=true
python verification/check-artifacts.py
```

The normal Maven suite enforces constructor-owned instance initialization and guarded Common
logger calls with `SourceConventionTest`. See [contributor checklist](./CHECKLIST.md).

Pressure tests are separate from regular unit tests. Run a quick benchmark (ECS ownership,
physics queries, and bounded scheduler), or extend it with distributed and dense AOI workloads:

```sh
bash benchmarks/run.sh --suite quick
bash benchmarks/run.sh --suite extended
```

Windows CMD:

```bat
benchmarks\run.cmd --suite quick
benchmarks\run.cmd --suite extended
```

See the [benchmark guide](./benchmarks/README.md) for scenario definitions, execution options,
measured metrics and interpretation. The workloads are local, headless simulation tests, not
network capacity guarantees.

## Project resources

- [TenIO Core guide](https://github.com/congcoi123/tenio-core#readme)
- [TenIO examples](https://github.com/congcoi123/tenio-examples#readme)

## Quick start

The [runnable example](./src/test/java/com/tenio/engine/examples/OpenWorldExample.java) starts
two zones in one JVM. It applies a join snapshot, reconciles predicted movement, and transfers the
player through a portal. Run from the Engine project root. The example uses no network service.

```sh
mvn test-compile org.apache.maven.plugins:maven-dependency-plugin:3.8.1:build-classpath -Dmdep.outputFile=target/classpath.txt
java -cp "target/classes:target/test-classes:$(cat target/classpath.txt)" \
  com.tenio.engine.examples.OpenWorldExample
```

On Windows PowerShell, use the same Maven command, then launch the compiled example.

```powershell
$dependencies = (Get-Content -Raw target/classpath.txt).Trim()
java -cp "target/classes;target/test-classes;$dependencies" com.tenio.engine.examples.OpenWorldExample
```

## Requirements

Java 21 or newer. Use Maven 3.9.x to build from source. Engine declares the following
direct dependencies.

| Dependency | Used for |
| --- | --- |
| TenIO Common | Shared logging, pooling, and math and time utilities |
| Guava | General-purpose Java utilities |
| JSR-305 | Thread-safety annotations |
| Log4j 2 | Logging API and implementation |

## License

TenIO Engine is available under the [MIT License](LICENSE).

## Changelog

See the [changelog](CHANGELOG.md) for the full release history.

## Contributing

See the [contributing guide](CONTRIBUTING.md) and [release checklist](CHECKLIST.md).

## Installation

Add the dependency to your Maven project.

```xml
<dependency>
    <groupId>io.github.congcoi123</groupId>
    <artifactId>tenio-engine</artifactId>
    <version>1.1.0</version>
</dependency>
```

To build from source and install Engine into your local Maven repository, clone the
repository and run the build from its root.

```sh
git clone https://github.com/congcoi123/tenio-engine.git
cd tenio-engine
mvn -Dgpg.skip=true clean install
```

See [Maven Central](https://central.sonatype.com/artifact/io.github.congcoi123/tenio-engine)
for published versions.`

> Happy Coding
