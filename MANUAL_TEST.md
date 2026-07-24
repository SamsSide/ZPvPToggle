# Manual In-Game Test Script — ZPvPToggle 1.9.1-crafted

Run these on a Paper **26.2** server (Java 25). Watch the server console throughout: unless a case
says otherwise, **no exception or stack trace** should appear.

## Camels & tamed-but-ownerless mobs (the primary fix)

| # | Action | Expected result |
|---|--------|-----------------|
| 1 | Hit a **wild camel** with PvP on | Camel takes damage normally. **No console error.** |
| 2 | Hit a camel while **your PvP is off** | Camel still takes damage (camels are not pets). No error. |
| 3 | **Splash a harmful potion** near a camel | Camel is affected by the potion normally. No error. |
| 4 | Detonate **TNT** near a camel | Camel takes explosion damage. No error. |
| 5 | Use a **fishing rod** on a camel | Rod hooks the camel normally. No error. |
| 6 | Hit a **skeleton-trap horse** (tamed, ownerless) | Takes damage normally. No error. |

## Pet protection (behaviour change)

| # | Action | Expected result |
|---|--------|-----------------|
| 7 | Tamed **wolf**, owner online & nearby, **owner PvP off** — another player attacks it | Other player **cannot** hurt the wolf. |
| 8 | Same wolf, owner online but **>32 blocks away**, owner PvP off — another player attacks it | Still **protected**. *(Behaviour change: previously the pet was immune to everything once the owner was >32 blocks away; now it correctly follows the owner's PvP flag.)* |
| 9 | Tamed wolf, **owner offline**, owner PvP off — a **zombie** attacks it | Follows the owner's last-known PvP flag against players, **but a zombie can still damage it** (this is the regression fix — mob/environment damage always passes). |
| 10 | Both players **PvP on** | Players can damage each other **and** each other's pets. |
| 11 | Player with **`/pvp bypass`** active attacks anything | Damage goes through, as before. |
| 12 | Damage **yourself** (e.g. fall / self-inflicted) | Self-damage still works. |

## Indicators, performance, lifecycle

| # | Action | Expected result |
|---|--------|-----------------|
| 13 | Enable PvP and watch the particle ring on load/reload | Rings render, and **no `Invalid particle type: REDSTONE` warning** appears in the console. |
| 14 | Leave two PvP-enabled players near each other for **10+ minutes** | **TPS stays stable** (verifies the ring-task-leak fix — no accumulating scheduled tasks). |
| 15 | Run **`/pvp reload`** | Config reloads; enable/disable log lines are clean, no errors. |
| 16 | Start the server with **MCKotlin-Paper NOT installed** | Plugin still enables successfully on Paper 26.2 (Kotlin runtime is bundled). |

## Notes

- Cases 1–6 confirm the camel NPE / permanent-invulnerability bug is gone.
- Case 8 is the one deliberate behaviour change — call it out to players if the 32-block rule was
  relied upon.
- Case 13 confirms the legacy `REDSTONE` → `DUST` particle alias.
- Case 16 confirms the plugin is now self-contained.
