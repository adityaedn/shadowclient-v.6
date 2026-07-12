# Shadow Client server-safety design

No third-party client can honestly promise that it is approved by every server or immune to every anti-cheat. Server owners decide their own rules, and those rules can change. Shadow therefore uses a conservative design rather than trying to hide behavior from anti-cheat systems.

## What Shadow does not do

- No reach extension or hitbox expansion
- No aim assistance or automatic attacking
- No packet modification, spoofing or delay manipulation
- No movement-speed, knockback or timer changes
- No macros, inventory automation or automatic chat
- No anti-cheat detection or bypass logic
- No attempt to conceal installed modules from a server

## SAFE modules

Read-only HUD elements and reversible graphics settings are labelled SAFE. They use local client data or normal Minecraft settings and do not change client-server communication.

Examples: FPS, ping, coordinates, CPS, armor HUD, potion HUD, keystrokes, memory display, graphics preset, particle reduction and render-distance settings.

## RULES modules

Some purely client-side visual or convenience features can still be restricted by individual servers. Fullbright, custom crosshair, client-side time/weather, zoom, toggle sprint, reach measurement and combo display are therefore labelled RULES.

With Multiplayer Safe Mode enabled, all RULES modules are automatically suppressed online. Their saved choices remain intact for singleplayer.

## LOCAL or unavailable modules

Freelook and Auto GG are not implemented. Shadow does not attempt to make them undetectable or bypass rules. Renderer-heavy features are delegated to dedicated mods to reduce crashes and duplicate hooks.

## Practical rule

Before using any third-party client on a server, read that server's current allowed-modifications page. When uncertain, leave Multiplayer Safe Mode enabled or use a vanilla client.
