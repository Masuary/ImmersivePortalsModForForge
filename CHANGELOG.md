# Changelog: Immersive Portals for Vault Hunters

Unofficial fork of [Immersive Portals for Forge](https://github.com/iPortalTeam/ImmersivePortalsModForForge) (1.18
branch, 1.4.20) by qouteall, maintained on Forge by Nick1st, made compatible with Vault Hunters 3 (Remastered 4.0.4 and
3.0.1, 3rd Edition 3.22.2 and 3.21.7, and Wold's Vaults 0.34.2). Changes below are relative to upstream 1.4.20.

## 1.4.20-vh3r.9

Updated for Vault Hunters 3rd Edition 3.22.2 and Vault Hunters 3rd Edition - Remastered 4.0.4, keeping compatibility
with 3.21.7, Remastered 3.0.1 and Wold's Vaults 0.34.2. Update both server and client.

### Fixed

- Vault Hunters' new modern portal surface and particle effects (sparks, bursts, drips and motes) no longer render over
  see-through vault windows. Frames switched off with glowstone dust, floor frames, Raid frames and Rebirth frames keep
  Vault Hunters' full modern portal look and effects.
- Unwindowed Vault Hunters portals seen through another Immersive Portals portal now fall back cleanly to Vault
  Hunters' block model instead of tearing down and recreating the shared modern portal surface layer across dimension
  swaps.
- Raid and Rebirth crystals no longer create preview vaults or poll for a start-room entrance portal that those arenas
  do not have; they keep Vault Hunters' own first-touch creation and portal.
- Vault preview clock recovery now leaves intentionally hidden clocks alone on infinite-clock vaults (Raid, Rebirth)
  and Personal vaults.
- Opening or closing another dynamic vault dimension no longer unloads and blanks already-open see-through vault windows
  on the client during dimension sync.
- See-through vault portal windows now apply the vault theme's lighting, fog color and distance, ambient particles,
  biome tints, time and dimension effects before entry, so looking through an open portal matches standing inside
  (both with and without shaders).
- See-through vault portal windows now recess inside the far wall or frame block (both entry and exit), eliminating
  mismatched-size hairline seams. Oversized hub frames clamp the see-through window to the start-room doorway and fill
  the surrounding border solidly with start-room masonry (preventing side entry and sideways peeking), while smaller
  hub frames show their own frame bars from inside the vault, all with far-room lighting fallback.
- Same-dimension portal and mirror render passes now skip Vault Hunters' modern portal surface layer so unwindowed
  modern portals do not draw over fallback models or disappear in the main world.
- Cross-portal block actions, vehicle teleport checks, global portal sync and nearby portal lookup now consistently
  enforce `portalDisabledDimensions`, chunk-loaded checks, interaction permissions and portal visibility.
- Vault portal crossings, plain-frame toggles and preview cleanup now reject dead or riding players, finished vaults,
  reassigned frames, Raid/Rebirth vaults linked after creation and cross-chunk frame toggles without permission, and
  preserve grace timers across relogs.
- Fixed random dark 16x16 chunk spots, smooth grass color gradients and post-vault-exit shading checkerboards caused by
  Vault Hunters' biome-color and dimension-effect hooks reading the active client world while Immersive Portals
  temporarily switched it to a preview vault dimension during chunk meshing.

## 1.4.20-vh3r.8

The mod now tells you when a newer version is out. Nothing else changes; vh3r.7 and vh3r.8 servers and players can
join each other.

- Once per start it looks for a newer release (it reads a small file on GitHub). Players get one chat line when they
  enter a world, once per game launch; on a dedicated server, operators get one when they join, about the server's
  version. Hover over the line for what changed, click Download for the CurseForge page. The server log names it too.
- The Vault Hunters packs switch Forge's own update check off, so it has its own: new config `checkForUpdates`
  (default `true`) turns it off.
- The Mods list now links to this mod's CurseForge page instead of the original Immersive Portals site.

## 1.4.20-vh3r.7

A server fix; nothing changes on the client.

- Fixed: the vault timer did not start until someone completed the vault. A vault made when its frame is lit waits
  for its first runner, and while it waited Vault Hunters' objectives counted the empty vault as completed and paused
  and hid the timer for good. The objectives now wait for the first runner too, so the timer stays paused in the
  start room and starts once a runner leaves it, as in Vault Hunters. A frame lit with an earlier version gets its
  timer back when its first runner enters; vaults already being run with a frozen timer stay frozen until someone
  completes them.

## 1.4.20-vh3r.6

Vault windows can be switched off per frame, for builds that use Vault Hunters' own portal texture (a server change),
and the world no longer disappears behind Vault Hunters' screens (a client change). Update both.

### Fixed

- With shaders off, the world behind Vault Hunters' H menu (and its other screens built the same way) was mostly
  missing: only the sky, clouds and a few block faces were drawn. Those screens clip their panels with the stencil
  buffer and leave its settings changed, and Immersive Portals started its next frame with them, so most of the world
  failed the stencil test. It now resets the stencil settings at the start of each frame.

### Vault windows off per frame

- Sneak and use glowstone dust on a lit hub frame to switch its vault window off: the action bar says "Vault window
  off", and every player sees Vault Hunters' own portal on that frame and goes in and out through Vault Hunters'
  teleport, as without this mod. The vault's window over its exit portal goes too. Do the same again for "Vault window
  on": the windows come back for its current vault, or with the next vault started from it. The glowstone dust is not
  used up.
- Only a player who could break the frame (claims, spawn protection) may switch it; others get "You may not change
  this frame".
- A frame stays switched off through vault runs, going out and relighting and server restarts. Breaking a frame block
  resets it, so a rebuilt frame gets windows again.
- New config `vaultWindowToggleItem` (`imm_ptl_core-common.toml`): the item for the switch, as an item id
  (`minecraft:glowstone_dust`, the default) or an item tag (`#forge:dusts/glowstone`); empty turns the switch off. A
  value that names no item is reset to the default with a warning in the log.
- To turn vault windows off for the whole server, add `"the_vault"` to `portalDisabledDimensions`.

## 1.4.20-vh3r.5

A client-side fix: vh3r.4 and vh3r.5 servers and players can join each other.

- Fixed: with the game's frame rate limit at 30 (or any limit the game keeps reaching), Immersive Portals took the
  client for a slow one and drew and loaded much less through portals. Through a vault window the start room's far
  doorway then showed a flat sky-blue rectangle instead of the dark vault wall behind it, and the room looked dim. A
  client running at its own frame rate limit now counts as fast enough; a client that stays well below its limit, or
  is short on memory, still gets the reduced portal view.

## 1.4.20-vh3r.4

vh3r.3 and vh3r.4 servers and players can join each other; update both for the fixes below.

### Shaders

- Fixed: with an Oculus shader pack on, the screen turned red as soon as a vault window (or any Immersive Portals
  portal) was rendered. It happened after Vault Hunters or Immersive Engineering switched on the stencil buffer of the
  game's main framebuffer (Vault Hunters does it for some of its screens, Immersive Engineering at startup), so Wold's
  Vaults, which ships with shaders on, had it from the first frame. Portal buffers now follow the main framebuffer's
  depth format, and in that case the shader-compatible portal renderer is used.

### Wold's Vaults 0.34.2

- Now also runs with the Wold's Vaults modpack.
- A Corrupted vault breaks its start-room portal once a runner walks away from the start; the window over it now
  goes away too, instead of showing the hub over an empty frame.
- Corrupted and Hyper crystals keep Vault Hunters' own portal when the frame is lit (their vault logic starts as soon
  as the vault exists), and get their windows once someone enters.
- Floor frames from Better Vault Portals keep Vault Hunters' portal, like Remastered's floor frames, and frames built
  from Wold's Vaults' extra frame blocks (slabs, bricks, ...) get windows like vault stone frames.

## 1.4.20-vh3r.3

Nothing changes on Remastered 3.0.1, and vh3r.2 and vh3r.3 servers and players can join each other.

### Vault Hunters 3rd Edition 3.21.7

- Now also runs with the regular Vault Hunters 3rd Edition 3.21.7 pack (`the_vault` 1.18.2-3.21.6.6884), on servers
  and in singleplayer. Before, the game crashed while loading mods there.
- Vault windows, entering and leaving through them and the vault rules work the same as on Remastered. Floor
  (horizontal) frames only exist in Remastered and keep Vault Hunters' own portal there.

## 1.4.20-vh3r.2

Servers and players can update separately: a vh3r.1 player can still join a vh3r.2 server and the other way round.
Update both anyway. The server gets the vault speedup and the freeze fix, and each player's game gets the memory fix.

### Vaults tick in parallel again

- Vault levels tick on Vault Hunters' own threads again, next to the rest of the server, as they do without Immersive
  Portals. In 1.4.20-vh3r.1 every vault ticked on the main server thread: each busy vault cost about 3 to 4 ms of the
  50 ms tick budget, so a server ran out of tick time at roughly 8 to 10 busy vaults.
- Fixed the deadlock that 1.4.20-vh3r.1 avoided that way: something pushed into a portal inside a vault (an item flying
  into a portal made with a command, or a player shoved into a vault window by a piston) could freeze the whole server.
  Portal collision inside a vault never waits for another dimension any more: such an entity stops at the portal, as at
  a portal whose other side is not loaded. Crossings into and out of vaults were already refused for everything except
  players walking through.
- Chunk loading, portal and teleport bookkeeping are safe for dimensions that tick on other threads; work that touches
  another dimension (bound portal clusters, breakable portal pairs, the End platform) runs on the main thread at the end
  of the tick.

### Client

- Fixed: chunk mesh buffers leaked whenever a dimension was unloaded (for example a vault after leaving it). Over a
  session fewer and fewer buffers were left, chunk updates slowed down, and every dimension seen through a portal kept a
  CPU thread busy waiting for one (several cores on a test PC). Buffers now return to the shared pool, and a renderer
  waiting for one sleeps until one is free.

## 1.4.20-vh3r.1

Built for Minecraft 1.18.2, Forge 40.2, Vault Hunters 3 Remastered 3.0.1 (`the_vault` 1.18.2-21.6.1-remastered.6956).
Server and clients must run this same build: its network protocol (`1.0-vh3r1`) does not accept stock Immersive
Portals on the other side.

### Vault portals you can see through

- A lit Vault Hunters portal frame in the hub becomes a window into its vault's start room, and the start-room portal
  shows the hub back.
- Walking through the window runs Vault Hunters' own join (party, crystal and every other check); Immersive Portals
  only does the teleport. Walking out through the start-room portal runs Vault Hunters' own exit and bail rules. A
  refused crossing leaves you standing where you were.
- Works for every framed crystal type (classic, Personal, Paradox, PvP, Royale), including rotated start rooms. Both
  windows cover their whole opening and show the other side one to one, bottom-aligned so the floors line up: a hub
  frame of any size shows the start room and the walls around its portal, and inside the vault the whole start-room
  portal shows the hub frame with whatever stands in front of it (a player, the stones of an arch) at its real place.
  Blocks seen through a window are solid, so you can only walk through where the other side is open.
- Works for a player who enters alone: the hub frame stays loaded until its window is made.
- Lighting a frame creates its vault at once (made by Vault Hunters itself, with the lighter as its owner), so the frame
  shows the vault before anyone enters, and the first player walks in through the window too. The vault timer still
  only starts once a runner leaves the start room. An unentered vault is dropped when its frame is broken; config
  `vaultPreview` (`untilBroken` by default, or `untilRestart`, `timeout` with `vaultPreviewTimeoutMinutes`, or `off`
  for Vault Hunters' own behaviour) decides whether a restart or a timeout drops it too. A dropped vault's frame stays
  lit and makes a fresh vault on the next touch.
- Floor (horizontal) frames and Greed challenge crystals keep the normal Vault Hunters portal. Completion, death, kick
  and timeout keep Vault Hunters' own teleport.

### Vault rules

- No other Immersive Portals crossing can enter or leave a vault (players, spectators, items, projectiles, pearls,
  mobs).
- No remote block actions into or out of a vault level through a portal. With Vault Hunters installed, remote reach
  through portals is capped at 7 blocks.
- A player who ends up in a vault without being one of its runners (and is not a spectator or operator) is sent out
  after 2 seconds through Vault Hunters' own paths. Players still inside a vault that is being deleted are moved out.
- Fixed a crash in Vault Hunters' spirit handling when such a player died in a vault.

### Engine fixes for the Remastered pack

- Fixed: the game crashed at startup next to Vault Hunters (packet size limit change). Immersive Portals' change is now
  optional, so Vault Hunters keeps its own.
- Fixed: every multiplayer join was kicked with Connectivity installed.
- Fixed: a deadlock between vault ticking and portals. Vault levels now tick on the server thread (about 2.8 ms per
  active vault per tick, measured on a test server).
- Fixed: vault rooms placed by Vault Hunters did not show for players watching from another dimension.
- Fixed: a crash on server stop; servers with players in vaults stop cleanly.
- Fixed: dimension types that are not registered (vault levels) failed to sync to clients.
- Fixed: removed levels (closed vaults) left Immersive Portals state behind on server and client; portals into a
  removed level are removed at once.
- Portal crossings now post Forge's `EntityTravelToDimensionEvent`, so other mods can veto them.
- New config `restoreMissingVanillaDimensions` (off by default): Immersive Portals no longer recreates the Nether and
  the End on servers that removed them.
- New config `portalDisabledDimensions`: dimension ids or whole namespaces where portals are not shown, loaded or
  crossed.
- New configs `vaultPreview` and `vaultPreviewTimeoutMinutes` (see the vault portals above).
- Compatibility warnings are off by default (`enableWarning = false`); an admin can turn them back on.

### Mod compatibility and other fixes

- Nether portals: a new frame on the other side is placed the way vanilla places it (the closest spot within 16 blocks
  that stands on solid ground with room in front and behind, else an obsidian ledge at a safe height) instead of inside
  solid rock when no open space was found.
- Portal entities have English names (Nether Portal, End Portal, Vault Portal and the others) in tooltips such as
  Jade's.
- Fixed: Vault Hunters' "Missing Backpack" notice stayed on screen after walking into a vault through a window (the
  client kept an old time for the vault; a crossing now sends the new dimension's time and weather like a normal
  dimension change).
- Fixed: Vault Hunters' end-of-vault screen showed empty tabs (no stats, no vault map) on a client with Immersive
  Portals. Immersive Portals changed the stencil state behind Minecraft's back, which broke the clipping Vault Hunters
  uses for its scrolling panels.
- Steam 'n' Rails: the conductor camera now loads and tracks chunks around the conductor.
- Taterzens: NPCs spawn without client errors and show up; Taterzens is no longer listed as incompatible.
- Fixed: a player sent out of a vault could land at the vault's coordinates in the hub ("Entity moves too fast" errors).
- Fixed: a player whose crossing was refused was put 1.62 blocks too low.
- Remote block breaking through a portal needs real mining progress, as in vanilla.
- Fixed: the Create World screen hook never applied in production.
- Fixed: a duplicate world generator registration error in the log.
- Backported shutdown and chunk-loading fixes from the Fabric versions.
- Fixed: cross-portal collision crashed when the portal's destination level had been removed.

### Build

- All dependencies resolve from CurseMaven or public Maven repositories; the project builds from a clean clone with
  JDK 17.
- Zero compiler warnings.
