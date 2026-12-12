# Platformer

A small but complete side-scrolling platformer to build on.

```bash
main.lua      the game: physics, enemies, items, HUD, touch controls
helpers.lua   colours, cached fonts, safe-area insets, image/audio loading
level.lua     the level, as editable ASCII art
assets/       sprites and sound effects (see LICENSE.txt)
```

## Editing the level

`level.lua` is one character per tile, top row first. Rows do not have to be
the same length — anything past the end of a line is empty space, so you can
add or remove columns and rows freely.

| Char | Meaning | Char | Meaning |
| ---- | ------- | ---- | ------- |
| ` `  | empty | `#` | ground (grass on top, dirt below) |
| `=`  | brick platform | `X` | crate |
| `^`  | spikes | `S` | spring |
| `o`  | coin | `*` | gem |
| `s`  | slime | `n` | snail |
| `r`  | frog | `f` | fly |
| `P`  | player start | `F` | goal flag |
| `b`  | bush | `m` | mushroom |
| `p`  | plant | `k` | rock |
| `i`  | sign | | |

Ground tiles choose their own artwork: grass on exposed surfaces, plain dirt
underneath. `P` and `F` mark where the player starts and where the level ends.

Walkers patrol their platform and turn around at walls and at ledges. Flies
bob up and down instead. Stomp any enemy from above to squash it and bounce;
touching one from the side costs a life.

## Tuning the feel

The constants at the top of `main.lua` are the whole feel of the game:

```lua
local GRAVITY    = 2200   -- downward acceleration, units/s^2
local RUN_SPEED  = 260    -- top horizontal speed
local JUMP_SPEED = -820   -- upward kick when jumping
local JUMP_CUT   = 0.42   -- rise kept when jump is released early
local COYOTE_TIME = 0.10  -- grace period for jumping after leaving a ledge
local JUMP_BUFFER = 0.12  -- grace period for jumping before landing
```

A tile is 40 units, so a full jump rises about 3.8 tiles and covers about 4.9
tiles horizontally. Keep that in mind when spacing pits and platforms: a gap
wider than four tiles becomes very hard to clear.

## Controls

On a phone, use the on-screen left / right / jump buttons — they handle
multi-touch, so you can run and jump at the same time. On desktop, the arrow
keys or `A`/`D` move, `Space`/`W`/`Up` jumps, `R` restarts and `Esc` quits.

## Credits

All artwork and sound effects are by [Kenney](https://kenney.nl) and are
released under CC0. See `LICENSE.txt` for details.
