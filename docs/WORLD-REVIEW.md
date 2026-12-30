# World simulation integration

[Engine](../README.md) | [Benchmarks](../benchmarks/README.md)

## Ownership and ticking

- `WorldZone` owns its registry, spatial membership, fixed-step clock and replication streams.
  Submit immutable commands from producer threads. One serialized writer drains a bounded FIFO
  command budget, runs simulation, then publishes state.
- Drive a zone from a monotonic clock or its scheduled driver. Catch-up steps are capped and
  discarded elapsed time is observable. Keep callbacks bounded and nonblocking. If a callback
  fails, supervise the failed zone; application changes are not transactionally replayed.
- ECS, FSM and mutable physics models should remain simulation-owner confined. Distinct zones
  may run concurrently. Cancel scheduled drivers before closing zones.

## Interest and replication

- `SpatialHash` indexes point positions in sparse cells and exactly filters circular queries.
  Game-specific visibility predicates may narrow results.
- Each observer stream retains one immutable pending frame and has an independent revision
  baseline. Acknowledge exact frames; request resynchronization when a baseline is missing.
  A stale acknowledgment must not advance another observer or ownership incarnation.
- `WorldReplica` applies frames and `InputPrediction` replays bounded unprocessed local input
  using the authoritative watermark. Remote interpolation needs application samples and a
  render clock.
- Visibility tables retain peak capacity until detached or reset. Crowds can create a high
  per-observer replication cost. Measure representative populations with the benchmark suite.

## Transfers and application responsibilities

- `ZoneDirectory` and `ZoneTransfer` coordinate same-process ownership changes. Transfer
  validates both zones and the entity incarnation, preventing stale retries from moving
  a newly-owned entity. A prepared request has no built-in expiry within one incarnation.
- The application coordinates player routing, custom ECS/FSM objects and input handover.
  Distributed ownership, durable checkpoints and placement belong to a companion module
  or application protocol, not an in-process transfer.
- The application supplies wire encoding, packet budgets, authentication, retransmission
  cadence, rate limits, gameplay rules, movement validation, global IDs and transport
  backpressure. View hysteresis, 3D, occlusion and adaptive subdivision are outside the kernel.
- The [headless benchmark catalogue](../benchmarks/README.md) measures local workloads; real
  network integration, distinct-host capacity and application soak tests are separate gates.

> Happy Coding
