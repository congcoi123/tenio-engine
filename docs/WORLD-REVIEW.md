# TenIO Engine 1.1.0 world package review

## Baseline and compatibility

The supplied ZIP identifies itself as Engine 1.0.0. It contains 50 production Java files and
no world package. The pasted open-world discussion defines the scope and the implementation
adds the world API on top of that ZIP. Existing production types and method signatures are
preserved. TenIO Common stays at 1.0.0, Core is outside the patch, and the world package adds
no dependencies. The Engine artifact version is 1.1.0.

## Audit result

| Area | Finding or risk | Implementation and verification |
| --- | --- | --- |
| Entity lifecycle | Registry and cell membership can diverge during cross-cell movement or removal. | One spatial registry owns each state and cell slot. Swap removal updates the displaced slot. Seeded brute-force comparison covers negative coordinates, cell boundaries, repeated movement, removals and large sparse queries. |
| Ownership | Multiple producers must queue work without mutating zone state. | Bounded FIFO ingress, capped per-tick drain and one active step at a time. Tests cover simultaneous producers and a concurrently draining writer, command order, overflow, lifecycle failure and independent zone scheduling. |
| Clock | Variable deltas and unbounded catch-up can destabilize gameplay under load. | Fixed period, bounded catch-up, monotonic scheduled mode and discarded-time accounting. Tests check fractional elapsed time, overload, empty-zone progress and callback order. |
| AOI | Global broadcast and all-grid scans scale poorly. | Sparse cells with exact circular filtering and an occupied-cell fallback. An application predicate can filter visible entities. Test coverage includes both query paths. |
| Replication | A missing delta can corrupt later state. Lagging clients can accumulate frame history. | Per-stream revisions, exact acknowledgment, one pending immutable frame, explicit snapshot recovery and incarnation checks for reused anchor IDs. Tests cover retransmit, gap, stale messages, visibility exits and filtering. |
| Client simulation | Replaying every historical input duplicates processed movement. | Bounded input replay uses the server watermark. Position interpolation works from explicitly supplied authoritative samples. |
| Transfer | A target rejection or stale retry can duplicate or move the wrong owner. | In-process transfer locks both affected zones, checks current directory membership and fences requests by source ownership. Tests cover contention, rejection, successful handoff and a replay after the entity returns to its former zone. |
| Allocation | Visibility maps originally allocated a boxed key and node per visible entity per tick. | Two reusable dense state tables per observer, immutable reference comparisons and an allocation-free result-list path for the spatial visitor. The performance test reports per-thread allocation and dense visibility cost. |

### Prior audit follow-up on legacy subsystems

The supplied baseline already corrects the object-pool expansion slot, fail-fast pool construction,
heartbeat pause, fixed heartbeat delta, telegram comparison contracts, missing delayed receivers,
movement heading writeback, speed checks, circle intersections, and smoothing failure at reflection.
It also reclaims pooled components when a context destroys an entity and returns defensive
collection copies from several APIs.

The legacy pools still scan for free and returned objects. ECS entities and mutable physics
objects should remain simulation-thread confined. Legacy delayed FSM telegrams use wall time.
The Swing heartbeat still uses yield and sleep, and the legacy paint singleton is shared.
The physics base entity's scale-from-zero path still needs a separate compatibility-reviewed fix.
The world runtime uses circular AOI and an independent clock, and avoids the mutable paint and
scale paths. The old APIs remain available for existing callers.

## Production readiness and remaining limits

- The world kernel is a candidate for application integration tests. Dense AOI remains a release
  gate for a 20 Hz hotspot at the measured size. A smaller visibility radius, lower per-observer
  replication cadence, or separate gameplay visibility policies can change the workload.
- Acknowledgment permits one outstanding frame per observer. This is straightforward to recover
  and bounds frame history, while sustained high RTT reduces update frequency. The application
  owns retransmit cadence, timeout, snapshot rate limiting, packet sizing and outbound
  backpressure. AOI is recomputed per published observer and degrades with crowd density.
- Entities track point positions in 2D and use circle queries. View hysteresis, priority or
  byte-budgeted replication, occlusion, cross-zone visibility, 3D and adaptive grid subdivision
  are outside this implementation. Visibility tables retain peak capacity until detached or reset.
- The replicated record carries transform, type and an application property revision.
  Custom payloads, despawn side effects, movement validation, global ID allocation, persistence,
  wire encoding, packet fragmentation and connection recovery policy belong to the application.
  The application also owns server authority and protects the stream/ownership control plane.
- Portal commits cover Engine entity state within a single directory and process. Session routing,
  custom ECS/FSM objects and input handover need application coordination. The ownership token
  prevents retries from moving a new ownership incarnation but does not expire or revoke a
  prepared portal during the same ownership. Distributed transfer requires durable fencing,
  recovery, and a cross-process protocol. Cross-JVM load balancing and dynamic placement are open.
- Prediction replays a user-supplied deterministic reducer. Remote interpolation requires an
  application buffer and render clock. Latency compensation, rollback, collision prediction, and a
  playable LibGDX open-world demo require application work.
- Zone ticks are serialized, and different zones can run concurrently. The executor may move a
  zone between threads over time. In-process transfer uses short locks across the participating
  zones. Stop the scheduled driver before closing the zone, keep callbacks bounded and nonblocking,
  and supervise failed zones. An unexpected callback error is fail-stop with no transactional
  replay for application state. Catch-up shedding makes long-term simulation time lag wall time.
- Benchmark numbers measure in-process work only. Network throughput, concurrent connected users,
  combat or real physics, multi-zone contention, recovery and 5,000/10,000-client deployment
  targets require representative integration and soak tests.

## Reproduce

The full suite includes the synthetic benchmark. The focused run is useful when comparing machines.

```sh
mvn clean test checkstyle:check
mvn -Dtest=WorldPerformanceTest '-DargLine=-Xms256m -Xmx1g' test
```

Surefire uses the JUnit Platform provider explicitly so Maven discovers the world tests along
with the existing Jupiter tests. The baseline's JUnit 4 aggregate suite lists legacy packages
only. Source and JavaDoc archives are generated at `package`; the normal test lifecycle
includes Checkstyle and JaCoCo instrumentation.

Maven 3.9.11 on Java 21 passed all 454 tests, with zero failures, errors or skips.
This includes 18 world tests across six classes, with both benchmark methods executed.
JaCoCo passed the existing 80% module line-coverage gate. It reported 92.53% line coverage
overall, 95.17% world line coverage, and 77.88% world branch coverage.

The expanded Checkstyle scan compared first-party production, test and example Java sources
with the original ZIP. It reported the same 89 legacy production and 71 legacy test warnings,
and zero warnings in the new world code, tests or example. Java 21 JavaDoc doclint passed for
the new world package. The first direct Maven run exposed a flaky legacy `PathTest` assertion:
a randomized radius multiplied by the single-precision sine of pi can place the point just off
the centerline. The test now compares within a small floating-point tolerance. All pre-existing
production Java sources were preserved byte for byte.

### Measurements

The measurements below are from an uninstrumented Java 21.0.13.1 run on Linux x86-64 on a
shared Intel Xeon Platinum 8573C host, using a 256 MiB initial heap and a 1 GiB heap limit.
Each scenario used a 50 ms simulation step, 200 warmup ticks, and 300 measured ticks.
Every tick moved each player, acknowledged the previous frame, and built a frame for every
observer. Terrain width was 512, 1,152, 1,600 and 96 world units respectively, with a radius
of 32 and cell width of 24. Static entities used the same seeded uniform distribution.
GC time is the JVM collector's cumulative collection time for each measurement window.
Allocation rate is sampled on the benchmark thread, in MiB per tick.

| Scenario | Observers / entities | p50 ms | p95 ms | p99 ms | Max ms | Ticks over 50 ms | MiB allocated / tick | GC ms |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Spread out, 100 | 100 / 1,000 | 0.259 | 0.754 | 1.662 | 6.812 | 0 / 300 | 0.057 | 0 |
| Spread out, 500 | 500 / 5,000 | 0.941 | 1.284 | 2.084 | 3.475 | 0 / 300 | 0.319 | 0 |
| Spread out, 1,000 | 1,000 / 10,000 | 2.620 | 3.965 | 6.873 | 25.369 | 0 / 300 | 0.652 | 26 |
| Hotspot, 500 | 500 / 5,000 | 43.541 | 66.981 | 76.663 | 80.411 | 45 / 300 | 2.645 | 21 |

The spatial-only benchmark ran 2,000 queries against 10,000 entities and matched the brute-force
result of 26,831 hits. Across seven measured batches, median query batch time was 2.258 ms for the
index and 108.336 ms for brute force. The hotspot produced approximately 78,162 upserts and
13,805 removals per tick, versus 2,427 upserts and 222 removals in the spread-out
1,000-observer scenario. These counts are logical replication operations.

The full Maven suite used the default JVM heap and JaCoCo instrumentation. Its benchmark also
completed, with a 2.919 ms p95 and zero budget misses for the spread-out 1,000-observer
scenario. The 500-observer hotspot had a 58.021 ms p95 and 114 of 300 ticks above 50 ms.
This second run illustrates variability across execution settings and reinforces the hotspot limit.
