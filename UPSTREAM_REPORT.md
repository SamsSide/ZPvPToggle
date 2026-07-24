# ZPvPToggle — Bug Report (v1.9)

## Summary

Camels are permanently invulnerable, and every attempt to hit one throws a `NullPointerException`
that spams the server console with `Could not pass event EntityDamageByEntityEvent to ZPvPToggle`.

## Reproduction

1. Run ZPvPToggle 1.9 on a Paper/Folia server.
2. Hit any camel (a wild one is enough).
3. The camel takes no damage, and the console logs an NPE for every hit.

## Root cause

In vanilla Minecraft, **camels are always spawned tamed but never have an owner**. `Camel`
implements `Tameable` via `AbstractHorse`, so `isTamed()` returns `true` while `getOwner()` /
`getOwnerUniqueId()` return `null`. The code assumes *tamed ⇒ has an owner*, which is false for
camels.

The failing chain in `listeners/PvpListener.kt`:

1. `PvpListener.kt:68` — `if (victim is Tameable && !victim.ownerNearby()) return false`.
2. `ownerNearby()` (`PvpListener.kt:102-106`) — the camel is tamed, so the method skips its early
   return and evaluates `this.location.getNearbyPlayers(32.0).contains(this.owner)`. With
   `owner == null` this is `false`, so `ownerNearby()` returns `false` for **every camel**, and
   `isPvpValid` returns `false`.
3. `onEntityDamaged` (`PvpListener.kt:136-138`) — because `isPvpValid` returned `false`, the handler
   runs `event.isCancelled = true` on `:137`, **then** calls `makeAndSendMessage` on `:138`.
4. `makeAndSendMessage` (`PvpListener.kt:121`) — builds the message with
   `Bukkit.getOfflinePlayer(victim.ownerUniqueId!!)`. The `!!` on the null `ownerUniqueId` throws an
   NPE.

## Why the mob stays invulnerable

The cancel on `:137` executes **before** the throw on `:138`. Bukkit catches the exception with the
cancellation already applied, so the damage is suppressed *and* an error is logged — every camel
becomes permanently invulnerable.

## Affected entities

- **All camels** (tamed with a `null` owner by default).
- **Any `Tameable` that is tamed with a null owner** — e.g. skeleton-trap horses and plugin-spawned
  tamed mobs.
- Separately: **any tamed pet whose owner is offline or more than 32 blocks away** is immune to
  **all** entity damage, including damage from hostile mobs. This is caused by the same
  `ownerNearby()` 32-block proximity rule and is a distinct bug from the camel NPE.

## Affected handlers

Any handler that routes through `isPvpValid` and/or `makeAndSendMessage` on a tamed, ownerless (or
distant-owner) entity is affected:

- `onEntityDamaged`
- `onEntityPushed`
- `onEntityFished`
- `onPotionSplash`
- `onExplosionDamage`

## Suggested patch

Replace the `isTamed`/`ownerNearby` logic with a single "responsible player" resolution rule:

1. Resolve each side to a responsible player:
   - a `Player` resolves to itself;
   - a `Tameable` whose owner is a `Player` (and only when pet protection is enabled) resolves to
     that owner;
   - anything else resolves to `null`.
2. If **either** side resolves to `null`, return `true` (do not interfere). A camel resolves to
   `null` because it is tamed with no owner, so it is treated as an ordinary mob.
3. Keep the existing bypass check (an attacker with bypass permission may damage anything).
4. If both sides resolve to the **same** player, return `true` (self-damage).
5. Otherwise gate on `isPvpEnabled(attacker) && isPvpEnabled(victim)`.

Delete `ownerNearby()` and the 32-block proximity rule entirely: pets then inherit their owner's
PvP flag regardless of distance or whether the owner is online, and mob/environmental damage against
pets always passes.

Additionally, `makeAndSendMessage` should not use `!!` on `ownerUniqueId`, should not perform a
blocking `Bukkit.getOfflinePlayer(...).name` lookup on the main thread inside a damage event, and
should never throw. Handlers should also apply `event.isCancelled = true` **after** all fallible
work, so that a cancel and a later throw can never disagree about whether the handler succeeded.

## Secondary findings

While investigating the above, three further issues were found:

- **`ParticleIndicatorTask` task leak** (`indicator/ParticleIndicatorTask.kt:89-118`): the
  per-observer ring task created in `showParticleRing` never cancels itself. When the ring is
  finished it does `if (curr >= end) return@Consumer`, which returns from the callback but leaves
  the fixed-rate task scheduled forever. A new task is created every indicator cycle for every
  (PvP-enabled player × nearby observer), so live scheduled tasks accumulate and progressively
  degrade TPS. Fix: bind the `ScheduledTask` parameter and call `task.cancel()` instead of merely
  returning.

- **Strong-reference cache leaks** (`listeners/PvpListener.kt:52-54`): `lastRespawnAnchorInteraction`
  and `lastBedInteraction` are keyed by live `Player` objects, and `tntOwners` is keyed by a live
  `Entity` with a live `Player` value. These hold strong references that keep players, entities and
  their worlds from being garbage-collected, and cleanup relies solely on a `regionScheduler`
  delayed task that may never fire if the region unloads. Fix: key all three maps by `UUID`, resolve
  back to live objects only when needed, and clear them on plugin disable.

- **`PvpManager` initialisation-order race** (`managers/PvpManager.kt:30-54`): the constructor
  registers a `PlayerJoinEvent` listener that calls `databaseManager.loadPlayerData(...)` **before**
  `lateinit var databaseManager` is assigned. A player joining in that window throws
  `UninitializedPropertyAccessException`. Fix: assign `databaseManager` before registering the
  listener.
