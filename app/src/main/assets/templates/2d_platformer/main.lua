local helpers = require("helpers")
local LEVEL = require("level")

local setColor, clamp, font = helpers.setColor, helpers.clamp, helpers.font
local lerp, sign, smooth = helpers.lerp, helpers.sign, helpers.smooth

--------------------------------------------------------------------- tuning

local TILE = 40
local GRAVITY = 2200
local MAX_FALL = 1250
local RUN_SPEED = 260
local GROUND_ACCEL = 2600
local AIR_ACCEL = 1500
local GROUND_DRAG = 3200
local AIR_DRAG = 500
local JUMP_SPEED = -820
local JUMP_CUT = 0.42 -- releasing jump early clips the rest of the rise
local COYOTE_TIME = 0.10
local JUMP_BUFFER = 0.12
local SPRING_SPEED = -1300
local STOMP_BOUNCE = -700
local START_LIVES = 3
local RESPAWN_DELAY = 0.8
local INVULN_TIME = 1.5
local FIXED_STEP = 1 / 60
local MAX_STEPS = 5

local PLAYER_W, PLAYER_H = 28, 46
local PLAYER_SPRITE_H = TILE * 1.22

local SKY = { 0.816, 0.957, 0.969 }
local HUD_TEXT = { 1, 1, 1 }
local HUD_SHADOW = { 0.05, 0.09, 0.14 }
local PANEL = { 0.06, 0.09, 0.14 }
local BUTTON = { 1, 1, 1 }

---------------------------------------------------------------------- tiles

local T_GROUND, T_BRICK, T_CRATE, T_SPRING, T_SPIKE = "#", "=", "X", "S", "^"
local SOLID = { ["#"] = true, ["="] = true, ["X"] = true, ["S"] = true }
local TILE_IMAGE_KEY = {
    [T_BRICK] = "brick",
    [T_CRATE] = "crate",
    [T_SPRING] = "spring",
    [T_SPIKE] = "spikes",
}

local ENEMY_DEF = {
    slime = { image = "slime", w = 34, h = 22, speed = 55, walker = true },
    snail = { image = "snail", w = 36, h = 26, speed = 34, walker = true },
    frog = { image = "frog", w = 34, h = 30, speed = 74, walker = true },
    fly = { image = "fly", w = 34, h = 26, speed = 60, walker = false, bob = 26 },
}

local ENEMY_CHAR = { s = "slime", n = "snail", r = "frog", f = "fly" }
local DECOR_CHAR = { b = "bush", m = "mushroom", p = "plant", k = "rock", i = "sign" }

----------------------------------------------------------------------- state

local world = {
    cols = 0,
    rows = 0,
    width = 0,
    height = 0,
    groundY = 0,
    tiles = {},
    decor = {},
    items = {},
    enemies = {},
    spawn = { x = 0, y = 0, row = 0 },
    goal = { x = 0, bottom = 0 },
    totalCoins = 0,
    totalGems = 0,
}

local player = {
    x = 0,
    y = 0,
    w = PLAYER_W,
    h = PLAYER_H,
    vx = 0,
    vy = 0,
    onGround = false,
    facing = 1,
    coyote = 0,
    jumpBuffer = 0,
    jumping = false,
}

local cam = { x = 0, y = 0 }

local game = {
    state = "play",
    lives = START_LIVES,
    coins = 0,
    gems = 0,
    score = 0,
    time = 0,
    animTime = 0,
    respawn = 0,
    invuln = 0,
    zoom = 2,
    viewW = 0,
    viewH = 0,
    bgQuad = nil,
    checkpoint = { x = 0, y = 0 },
    checkpointTimer = 0,
}

local controls = { left = false, right = false, jump = false, jumpPrev = false }
local keys = { left = false, right = false, jump = false }
local touches = {}
local buttons = {}
local images = {}

----------------------------------------------------------------- level parsing

local function tileAt(col, row)
    local column = world.tiles[col]
    return column and column[row]
end

local function isSolidTile(col, row)
    local ch = tileAt(col, row)
    return ch ~= nil and SOLID[ch] == true
end

--- Like [isSolidTile], but the left and right edges of the level count as
--- walls so nothing can run or get knocked out of the world sideways.
local function isSolid(col, row)
    if col < 0 or col >= world.cols then
        return true
    end
    return isSolidTile(col, row)
end

local function newEnemy(kind, col, row)
    local def = ENEMY_DEF[kind]
    local enemy = {
        kind = kind,
        def = def,
        w = def.w,
        h = def.h,
        vx = -def.speed,
        vy = 0,
        alive = true,
        squash = 0,
        phase = love.math.random() * math.pi * 2,
        homeX = col * TILE + (TILE - def.w) / 2,
    }

    if def.walker then
        enemy.x = enemy.homeX
        enemy.y = (row + 1) * TILE - def.h
    else
        enemy.x = enemy.homeX
        enemy.baseY = row * TILE + (TILE - def.h) / 2
        enemy.y = enemy.baseY
    end

    return enemy
end

local function parseLevel()
    local rows = #LEVEL
    local cols = 0
    for row = 1, rows do
        cols = math.max(cols, #LEVEL[row])
    end

    world.cols, world.rows = cols, rows
    world.width, world.height = cols * TILE, rows * TILE

    for row = 1, rows do
        local line = LEVEL[row]
        for col = 1, cols do
            local ch = line:sub(col, col)
            if ch ~= "" and ch ~= " " then
                local c, r = col - 1, row - 1
                local kind = ENEMY_CHAR[ch]

                if ch == "P" then
                    world.spawn.x = c * TILE + (TILE - PLAYER_W) / 2
                    world.spawn.y = (r + 1) * TILE - PLAYER_H
                    world.spawn.row = r
                elseif ch == "F" then
                    world.goal.x = c * TILE + TILE / 2
                    world.goal.bottom = (r + 1) * TILE
                elseif ch == "o" or ch == "*" then
                    world.items[#world.items + 1] = {
                        x = c * TILE + TILE / 2,
                        y = r * TILE + TILE / 2,
                        kind = ch,
                        taken = false,
                        phase = love.math.random() * math.pi * 2,
                    }
                    if ch == "o" then
                        world.totalCoins = world.totalCoins + 1
                    else
                        world.totalGems = world.totalGems + 1
                    end
                elseif kind then
                    world.enemies[#world.enemies + 1] = newEnemy(kind, c, r)
                elseif DECOR_CHAR[ch] then
                    world.decor[#world.decor + 1] = {
                        x = c * TILE + TILE / 2,
                        bottom = (r + 1) * TILE,
                        key = DECOR_CHAR[ch],
                    }
                elseif SOLID[ch] or ch == T_SPIKE then
                    world.tiles[c] = world.tiles[c] or {}
                    world.tiles[c][r] = ch
                end
            end
        end
    end

    world.groundY = (world.spawn.row + 1) * TILE
end

------------------------------------------------------------------- collisions

--- Moves `box` by (dx, dy), resolving against solid tiles one axis at a time.
--
-- Tile spans are derived with `ceil(edge / TILE) - 1` rather than a `-1`
-- epsilon: a box resting exactly on a tile boundary must not count that tile,
-- while a box a fraction of a unit into it must. Using an epsilon makes the
-- result depend on how deep the penetration happens to be.
local function moveBox(box, dx, dy)
    local hitX, hitY, landed, spring = false, false, false, false

    if dx ~= 0 then
        box.x = box.x + dx
        local top = math.floor(box.y / TILE)
        local bottom = math.ceil((box.y + box.h) / TILE) - 1
        local left = math.floor(box.x / TILE)
        local right = math.ceil((box.x + box.w) / TILE) - 1

        for row = top, bottom do
            for col = left, right do
                if isSolid(col, row) then
                    if dx > 0 then
                        box.x = col * TILE - box.w
                    else
                        box.x = (col + 1) * TILE
                    end
                    hitX = true
                    break
                end
            end
            if hitX then
                break
            end
        end
    end

    if dy ~= 0 then
        box.y = box.y + dy
        local left = math.floor(box.x / TILE)
        local right = math.ceil((box.x + box.w) / TILE) - 1
        local top = math.floor(box.y / TILE)
        local bottom = math.ceil((box.y + box.h) / TILE) - 1

        for row = top, bottom do
            for col = left, right do
                local ch = tileAt(col, row)
                if ch and SOLID[ch] then
                    if dy > 0 then
                        box.y = row * TILE - box.h
                        landed = true
                        spring = ch == T_SPRING
                    else
                        box.y = (row + 1) * TILE
                    end
                    hitY = true
                    break
                end
            end
            if hitY then
                break
            end
        end
    end

    return hitX, hitY, landed, spring
end

local function overlaps(a, b)
    return a.x < b.x + b.w and a.x + a.w > b.x and a.y < b.y + b.h and a.y + a.h > b.y
end

--- The player's AABB, tightened so spikes only hurt on a real touch.
local function playerHurtBox()
    return {
        x = player.x + 7,
        y = player.y + 12,
        w = player.w - 14,
        h = player.h - 12,
    }
end

local function overlapsHazard(box)
    local left = math.floor(box.x / TILE)
    local right = math.floor((box.x + box.w - 1) / TILE)
    local top = math.floor(box.y / TILE)
    local bottom = math.floor((box.y + box.h - 1) / TILE)

    for col = left, right do
        for row = top, bottom do
            if tileAt(col, row) == T_SPIKE then
                return true
            end
        end
    end
    return false
end

---------------------------------------------------------------------- assets

local function loadAssets()
    local base = "assets/"

    images.background = helpers.loadImage(base .. "background.png")

    images.grass_mid = helpers.loadImage(base .. "tiles/grass_mid.png")
    images.grass_left = helpers.loadImage(base .. "tiles/grass_left.png")
    images.grass_right = helpers.loadImage(base .. "tiles/grass_right.png")
    images.dirt = helpers.loadImage(base .. "tiles/dirt.png")
    images.brick = helpers.loadImage(base .. "tiles/brick.png")
    images.crate = helpers.loadImage(base .. "tiles/crate.png")
    images.spikes = helpers.loadImage(base .. "tiles/spikes.png")
    images.spring = helpers.loadImage(base .. "tiles/spring.png")
    images.bush = helpers.loadImage(base .. "tiles/bush.png")
    images.mushroom = helpers.loadImage(base .. "tiles/mushroom.png")
    images.plant = helpers.loadImage(base .. "tiles/plant.png")
    images.rock = helpers.loadImage(base .. "tiles/rock.png")
    images.sign = helpers.loadImage(base .. "tiles/sign.png")

    images.coin = helpers.loadImage(base .. "items/coin.png")
    images.gem = helpers.loadImage(base .. "items/gem.png")
    images.flag = helpers.loadImage(base .. "items/flag1.png")

    images.slime = helpers.loadImage(base .. "enemies/slime.png")
    images.snail = helpers.loadImage(base .. "enemies/snail.png")
    images.frog = helpers.loadImage(base .. "enemies/frog.png")
    images.fly = helpers.loadImage(base .. "enemies/fly.png")

    images.player_stand = helpers.loadImage(base .. "player/stand.png")
    images.player_walk1 = helpers.loadImage(base .. "player/walk1.png")
    images.player_walk2 = helpers.loadImage(base .. "player/walk2.png")
    images.player_jump = helpers.loadImage(base .. "player/jump.png")
    images.player_hit = helpers.loadImage(base .. "player/hit.png")

    images.hud_coin = helpers.loadImage(base .. "hud/coin.png")
    images.hud_heart_full = helpers.loadImage(base .. "hud/heart_full.png")
    images.hud_heart_empty = helpers.loadImage(base .. "hud/heart_empty.png")

    helpers.loadSound("jump", base .. "sounds/jump.ogg", 3)
    helpers.loadSound("coin", base .. "sounds/coin.ogg", 3)
    helpers.loadSound("hurt", base .. "sounds/hurt.ogg", 2)
    helpers.loadSound("stomp", base .. "sounds/stomp.ogg", 3)
    helpers.loadSound("land", base .. "sounds/land.ogg", 2)

    if images.background then
        local iw, ih = images.background:getDimensions()
        game.bgQuad = love.graphics.newQuad(0, 0, iw, math.floor(ih * 0.625), iw, ih)
    end
end

------------------------------------------------------------------ view / camera

local function layoutButtons(w, h)
    local safeLeft, _, safeRight, safeBottom = helpers.safeArea()

    local size = clamp(math.min(w, h) * 0.18, 62, 140)
    local radius = size / 2
    local inset = math.max(size * 0.8, math.min(w, h) * 0.09)
    local pad = size * 0.6

    local leftX = safeLeft + inset + radius
    local rightX = w - safeRight - inset - radius
    local centreY = h - safeBottom - inset - radius

    buttons.left = { cx = leftX, cy = centreY, r = radius }
    buttons.right = { cx = leftX + size + pad, cy = centreY, r = radius }
    buttons.jump = { cx = rightX, cy = centreY, r = radius }
end

local function clampCamera()
    if world.width <= game.viewW then
        cam.x = (world.width - game.viewW) / 2
    else
        cam.x = clamp(cam.x, 0, world.width - game.viewW)
    end

    -- When the level is shorter than the view (a tall phone in portrait) pin it
    -- to the bottom of the screen, so the ground stays put and the spare room
    -- becomes sky above rather than a void below.
    local maxCamY = world.height - game.viewH
    if maxCamY < 0 then
        cam.y = maxCamY
    else
        cam.y = clamp(cam.y, 0, maxCamY)
    end
end

--- Where the camera wants to be to keep the player centred, clamped to the level.
local function cameraTarget()
    local targetX = player.x + player.w / 2 - game.viewW / 2
    local targetY = player.y + player.h / 2 - game.viewH / 2

    if world.width <= game.viewW then
        targetX = (world.width - game.viewW) / 2
    else
        targetX = clamp(targetX, 0, world.width - game.viewW)
    end

    local maxCamY = world.height - game.viewH
    if maxCamY < 0 then
        targetY = maxCamY
    else
        targetY = clamp(targetY, 0, maxCamY)
    end

    return targetX, targetY
end

local function snapCamera()
    cam.x, cam.y = cameraTarget()
end

local function recomputeView()
    local w, h = love.graphics.getDimensions()
    -- Keep at least 14 tiles wide and 9 tiles tall visible, whatever the
    -- device aspect ratio happens to be.
    game.zoom = math.max(0.5, math.min(w / 560, h / 360))
    game.viewW = w / game.zoom
    game.viewH = h / game.zoom

    layoutButtons(w, h)
    clampCamera()
end

local function updateCamera(dt)
    local targetX, targetY = cameraTarget()
    cam.x = lerp(cam.x, targetX, smooth(10, dt))
    cam.y = lerp(cam.y, targetY, smooth(7, dt))
    clampCamera()
end

--------------------------------------------------------------------- lifecycle

local function respawnPlayer()
    player.x, player.y = game.checkpoint.x, game.checkpoint.y
    player.vx, player.vy = 0, 0
    player.onGround = false
    player.facing = 1
    player.coyote, player.jumpBuffer, player.jumping = 0, 0, false
    game.invuln = INVULN_TIME
end

local function restart()
    game.state = "play"
    game.lives = START_LIVES
    game.coins, game.gems, game.score, game.time = 0, 0, 0, 0
    game.invuln = 0
    game.respawn = 0

    for _, item in ipairs(world.items) do
        item.taken = false
    end
    for _, enemy in ipairs(world.enemies) do
        enemy.alive = true
        enemy.squash = 0
        enemy.x = enemy.homeX
        enemy.vx = -enemy.def.speed
    end

    game.checkpoint.x, game.checkpoint.y = world.spawn.x, world.spawn.y
    respawnPlayer()
    game.invuln = 0
    snapCamera()
end

--- Costs a life. `ignoreInvulnerability` is used for falling out of the world,
--- which should never be swallowed by the post-respawn mercy window.
local function hurtPlayer(ignoreInvulnerability)
    if game.state ~= "play" then
        return
    end
    if not ignoreInvulnerability and game.invuln > 0 then
        return
    end

    game.lives = game.lives - 1
    helpers.play("hurt", 0.85)

    if game.lives <= 0 then
        game.state = "over"
    else
        game.state = "dying"
        game.respawn = RESPAWN_DELAY
    end
end

local function winLevel()
    if game.state ~= "play" then
        return
    end
    game.state = "won"
    game.score = game.score + game.lives * 100 + math.max(0, 300 - math.floor(game.time) * 2)
    helpers.play("coin", 0.9, 1.2)
end

-------------------------------------------------------------------- game logic

local function updatePlayer(dt)
    local dir = 0
    if controls.left then
        dir = dir - 1
    end
    if controls.right then
        dir = dir + 1
    end

    local accel = player.onGround and GROUND_ACCEL or AIR_ACCEL
    if dir ~= 0 then
        player.vx = clamp(player.vx + dir * accel * dt, -RUN_SPEED, RUN_SPEED)
        player.facing = dir
    else
        local drag = (player.onGround and GROUND_DRAG or AIR_DRAG) * dt
        if math.abs(player.vx) <= drag then
            player.vx = 0
        else
            player.vx = player.vx - sign(player.vx) * drag
        end
    end

    player.coyote = player.onGround and COYOTE_TIME or math.max(0, player.coyote - dt)
    player.jumpBuffer = math.max(0, player.jumpBuffer - dt)

    if player.jumpBuffer > 0 and player.coyote > 0 then
        player.vy = JUMP_SPEED
        player.onGround = false
        player.coyote = 0
        player.jumpBuffer = 0
        player.jumping = true
        helpers.play("jump", 0.6, 1 + (love.math.random() - 0.5) * 0.08)
    end

    if player.jumping and not controls.jump and player.vy < 0 then
        player.vy = player.vy * JUMP_CUT
        player.jumping = false
    end

    player.vy = math.min(player.vy + GRAVITY * dt, MAX_FALL)

    local impact = player.vy
    local wasOnGround = player.onGround
    player.onGround = false

    local hitX, _, landed, spring = moveBox(player, player.vx * dt, player.vy * dt)
    if hitX then
        player.vx = 0
    end

    if spring then
        -- A spring is not a jump: never let the jump-cut logic clip it.
        player.vy = SPRING_SPEED
        player.onGround = false
        player.jumping = false
        helpers.play("jump", 0.85, 1.45)
        return
    end

    if landed then
        if player.vy > 0 then
            player.vy = 0
        end
        player.onGround = true
        player.jumping = false
        if not wasOnGround and impact > 300 then
            helpers.play("land", 0.5)
        end
    end
end

local function updateEnemy(enemy, dt)
    local def = enemy.def

    if not def.walker then
        enemy.phase = enemy.phase + dt * 1.9
        enemy.x = enemy.homeX + math.sin(enemy.phase * 0.65) * TILE * 1.7
        enemy.y = enemy.baseY + math.sin(enemy.phase) * def.bob
        return
    end

    enemy.vy = math.min(enemy.vy + GRAVITY * dt, MAX_FALL)

    local hitX, _, landed = moveBox(enemy, enemy.vx * dt, enemy.vy * dt)

    if hitX then
        enemy.vx = -enemy.vx
    elseif landed then
        enemy.vy = 0
        -- Turn around at the edge of a platform instead of walking off it.
        local aheadX = enemy.vx > 0 and (enemy.x + enemy.w + 2) or (enemy.x - 2)
        local col = math.floor(aheadX / TILE)
        local row = math.floor((enemy.y + enemy.h + 2) / TILE)
        if not isSolid(col, row) then
            enemy.vx = -enemy.vx
        end
    end
end

local function updateEnemies(dt)
    local box = { x = player.x, y = player.y, w = player.w, h = player.h }

    for _, enemy in ipairs(world.enemies) do
        if enemy.alive then
            if enemy.squash > 0 then
                enemy.squash = enemy.squash - dt
                if enemy.squash <= 0 then
                    enemy.alive = false
                end
            else
                updateEnemy(enemy, dt)

                if game.invuln <= 0 and overlaps(box, enemy) then
                    local playerBottom = player.y + player.h
                    if player.vy > 0 and playerBottom - enemy.y <= enemy.h * 0.7 then
                        enemy.squash = 0.25
                        player.vy = STOMP_BOUNCE
                        player.jumping = false
                        game.score = game.score + 25
                        helpers.play("stomp", 0.8)
                    else
                        hurtPlayer()
                    end
                end
            end
        end
    end
end

local function updateItems()
    local box = { x = player.x, y = player.y, w = player.w, h = player.h }

    for _, item in ipairs(world.items) do
        if not item.taken then
            local half = 14
            local rect = { x = item.x - half, y = item.y - half, w = half * 2, h = half * 2 }
            if overlaps(box, rect) then
                item.taken = true
                if item.kind == "o" then
                    game.coins = game.coins + 1
                    game.score = game.score + 10
                    helpers.play("coin", 0.65, 1 + (love.math.random() - 0.5) * 0.1)
                else
                    game.gems = game.gems + 1
                    game.score = game.score + 50
                    helpers.play("coin", 0.7, 1.3)
                end
            end
        end
    end
end

local function updateGoal()
    -- Finishing is decided by reaching the flag's column rather than by a
    -- tight overlap box, so a well-timed jump can never sail past the goal.
    if player.x + player.w >= world.goal.x - TILE * 0.5 then
        winLevel()
    end
end

local function updateCheckpoint(dt)
    game.checkpointTimer = game.checkpointTimer - dt
    if game.checkpointTimer > 0 or not player.onGround or overlapsHazard(playerHurtBox()) then
        return
    end

    -- Do not bank a respawn point right next to something still alive.
    for _, enemy in ipairs(world.enemies) do
        if enemy.alive and math.abs(enemy.x - player.x) < TILE * 2.5 then
            return
        end
    end

    game.checkpoint.x, game.checkpoint.y = player.x, player.y
    game.checkpointTimer = 0.3
end

local function stepGame(dt)
    if game.state == "play" then
        game.time = game.time + dt
        game.animTime = game.animTime + dt

        updatePlayer(dt)
        updateEnemies(dt)
        updateItems()
        updateGoal()
        updateCheckpoint(dt)

        if player.y > world.height + TILE * 2 then
            hurtPlayer(true)
        elseif overlapsHazard(playerHurtBox()) then
            hurtPlayer()
        end
    elseif game.state == "dying" then
        game.respawn = game.respawn - dt
        if game.respawn <= 0 then
            game.state = "play"
            respawnPlayer()
        end
    end

    if game.invuln > 0 then
        game.invuln = math.max(0, game.invuln - dt)
    end
end

------------------------------------------------------------------------- input

local function buttonAt(x, y)
    for name, button in pairs(buttons) do
        local dx, dy = x - button.cx, y - button.cy
        if dx * dx + dy * dy <= button.r * button.r then
            return name
        end
    end
end

local function syncControls()
    local left, right, jump = keys.left, keys.right, keys.jump
    for _, name in pairs(touches) do
        if name == "left" then
            left = true
        elseif name == "right" then
            right = true
        elseif name == "jump" then
            jump = true
        end
    end
    controls.left, controls.right, controls.jump = left, right, jump
end

local function anyPress()
    if game.state == "won" or game.state == "over" then
        restart()
        return true
    end
    if game.state == "dying" then
        game.respawn = math.min(game.respawn, 0.15)
        return true
    end
    return false
end

--------------------------------------------------------------- bg / world draw

local function drawBackground()
    local w, h = love.graphics.getDimensions()
    setColor(SKY)
    love.graphics.rectangle("fill", 0, 0, w, h)

    local image, quad = images.background, game.bgQuad
    if not image or not quad then
        return
    end

    local iw, ih = image:getDimensions()
    local cropH = ih * 0.625
    local scale = (h * 1.15) / cropH
    local tileW = iw * scale

    -- The crop ends exactly where the artwork's own ground begins, so pinning
    -- that edge to the world's ground line keeps the hills resting on the
    -- floor: the backdrop rises and falls with the level instead of sliding
    -- against it and exposing bare sky whenever the player jumps.
    local horizon = (world.groundY - cam.y) * game.zoom
    local y = horizon - cropH * scale
    local x = -((cam.x * game.zoom * 0.3) % tileW)

    while x < w do
        love.graphics.draw(image, quad, x, y, 0, scale, scale)
        x = x + tileW
    end
end

local function groundImage(col, row)
    if isSolidTile(col, row - 1) then
        return images.dirt
    end
    if not isSolidTile(col - 1, row) and isSolidTile(col + 1, row) then
        return images.grass_left or images.grass_mid
    end
    if not isSolidTile(col + 1, row) and isSolidTile(col - 1, row) then
        return images.grass_right or images.grass_mid
    end
    return images.grass_mid
end

--- Scaled so it is `targetH` tall, anchored bottom-centre at (cx, bottomY).
local function drawSprite(image, cx, bottomY, targetH, flip)
    if not image then
        return
    end
    local iw, ih = image:getDimensions()
    local scale = targetH / ih
    love.graphics.draw(image, cx, bottomY, 0, flip and -scale or scale, scale, iw / 2, ih)
end

--- Scaled so it is `targetH` tall, anchored centre at (cx, cy).
local function drawSpriteCentered(image, cx, cy, targetH, flip)
    if not image then
        return
    end
    local iw, ih = image:getDimensions()
    local scale = targetH / ih
    love.graphics.draw(image, cx, cy, 0, flip and -scale or scale, scale, iw / 2, ih / 2)
end

local function drawTiles(x0, x1, y0, y1)
    for row = y0, y1 do
        for col = x0, x1 do
            local ch = tileAt(col, row)
            if ch then
                local image
                if ch == T_GROUND then
                    image = groundImage(col, row)
                else
                    image = images[TILE_IMAGE_KEY[ch]]
                end
                drawSprite(image, col * TILE + TILE / 2, (row + 1) * TILE, TILE)
            end
        end
    end
end

local function drawDecor(x0, x1, y0, y1)
    for _, decor in ipairs(world.decor) do
        local col = math.floor(decor.x / TILE)
        local row = math.floor((decor.bottom - 1) / TILE)
        if col >= x0 - 1 and col <= x1 + 1 and row >= y0 - 2 and row <= y1 + 1 then
            drawSprite(images[decor.key], decor.x, decor.bottom, TILE)
        end
    end
end

local function drawItems()
    for _, item in ipairs(world.items) do
        if not item.taken then
            local bob = math.sin(game.animTime * 2.4 + item.phase) * 4
            local image = item.kind == "o" and images.coin or images.gem
            drawSpriteCentered(image, item.x, item.y + bob, TILE * 0.7)
        end
    end
end

local function drawEnemies()
    for _, enemy in ipairs(world.enemies) do
        if enemy.alive then
            local image = images[enemy.def.image]
            local centreX = enemy.x + enemy.w / 2
            if enemy.squash > 0 then
                drawSpriteCentered(image, centreX, enemy.y + enemy.h / 2, TILE * (1 - 0.6 * (enemy.squash / 0.25)))
            elseif enemy.def.walker then
                drawSprite(image, centreX, enemy.y + enemy.h, TILE, enemy.vx > 0)
            else
                drawSpriteCentered(image, centreX, enemy.y + enemy.h / 2, TILE, enemy.vx > 0)
            end
        end
    end
end

local function playerImage()
    if game.invuln > 0 and math.floor(game.invuln * 14) % 2 == 0 then
        return images.player_hit
    end
    if not player.onGround then
        return images.player_jump
    end
    if math.abs(player.vx) > 14 then
        if math.floor(game.animTime * 9) % 2 == 0 then
            return images.player_walk1
        end
        return images.player_walk2
    end
    return images.player_stand
end

local function drawPlayer()
    if game.state == "dying" and math.floor(game.respawn * 16) % 2 == 0 then
        return
    end
    drawSprite(
        playerImage(),
        player.x + player.w / 2,
        player.y + player.h,
        PLAYER_SPRITE_H,
        player.facing < 0
    )
end

local function drawWorld()
    local x0 = math.max(0, math.floor(cam.x / TILE) - 1)
    local x1 = math.min(world.cols - 1, math.floor((cam.x + game.viewW) / TILE) + 1)
    local y0 = math.max(0, math.floor(cam.y / TILE) - 1)
    local y1 = math.min(world.rows - 1, math.floor((cam.y + game.viewH) / TILE) + 1)

    drawTiles(x0, x1, y0, y1)
    drawDecor(x0, x1, y0, y1)
    drawSprite(images.flag, world.goal.x, world.goal.bottom, TILE * 1.5)
    drawItems()
    drawEnemies()
    drawPlayer()
end

------------------------------------------------------------------ hud / overlay

local function shadowText(text, x, y, width)
    setColor(HUD_SHADOW, 0.55)
    love.graphics.printf(text, x + 2, y + 2, width, "left")
    setColor(HUD_TEXT)
    love.graphics.printf(text, x, y, width, "left")
end

local function drawHud()
    local w = love.graphics.getWidth()
    local safeLeft, _, safeRight = helpers.safeArea()
    local top = helpers.safeTop()
    local size = clamp(w * 0.042, 20, 42)
    local left = safeLeft + w * 0.025

    love.graphics.setFont(font(size * 0.85))

    drawSpriteCentered(images.hud_coin, left + size / 2, top + size / 2, size)
    shadowText(
        string.format("%d/%d", game.coins, world.totalCoins),
        left + size * 0.85,
        top + size * 0.14,
        w * 0.3
    )

    local gemsX = left + size * 0.85 + w * 0.115
    drawSpriteCentered(images.gem, gemsX + size / 2, top + size / 2, size * 0.9)
    shadowText(
        string.format("%d/%d", game.gems, world.totalGems),
        gemsX + size * 0.85,
        top + size * 0.14,
        w * 0.3
    )

    -- Lives, top right.
    local heartSize = size * 0.95
    local hx = w - safeRight - w * 0.025 - heartSize / 2
    for i = 1, math.max(START_LIVES, game.lives) do
        local image = i <= game.lives and images.hud_heart_full or images.hud_heart_empty
        drawSpriteCentered(image, hx, top + heartSize / 2, heartSize)
        hx = hx - heartSize * 0.85
    end

    love.graphics.setFont(font(size * 0.6))
    shadowText(
        string.format("SCORE %d   TIME %ds", game.score, math.floor(game.time)),
        left,
        top + size * 1.18,
        w * 0.7
    )
end

local function drawButtons()
    local alpha = game.state == "play" and 0.20 or 0.10

    for name, button in pairs(buttons) do
        local held = false
        for _, active in pairs(touches) do
            if active == name then
                held = true
            end
        end

        setColor(BUTTON, held and alpha * 2.4 or alpha)
        love.graphics.circle("fill", button.cx, button.cy, button.r)
        setColor(BUTTON, held and 0.85 or 0.45)
        love.graphics.setLineWidth(math.max(2, button.r * 0.07))
        love.graphics.circle("line", button.cx, button.cy, button.r)

        local r = button.r * 0.32
        if name == "left" then
            love.graphics.polygon(
                "fill",
                button.cx - r * 0.8,
                button.cy,
                button.cx + r * 0.6,
                button.cy - r,
                button.cx + r * 0.6,
                button.cy + r
            )
        elseif name == "right" then
            love.graphics.polygon(
                "fill",
                button.cx + r * 0.8,
                button.cy,
                button.cx - r * 0.6,
                button.cy - r,
                button.cx - r * 0.6,
                button.cy + r
            )
        else
            love.graphics.polygon(
                "fill",
                button.cx,
                button.cy - r,
                button.cx - r,
                button.cy + r * 0.6,
                button.cx + r,
                button.cy + r * 0.6
            )
        end
    end

    love.graphics.setLineWidth(1)
end

local function drawPanel(title, lines)
    local w, h = love.graphics.getDimensions()
    local panelW = math.min(w * 0.84, 560)
    local panelH = math.min(h * 0.5, 300)
    local x, y = (w - panelW) / 2, (h - panelH) / 2

    setColor(PANEL, 0.85)
    love.graphics.rectangle("fill", x, y, panelW, panelH, 18, 18)

    setColor(HUD_TEXT)
    love.graphics.setFont(font(panelH * 0.15))
    love.graphics.printf(title, x, y + panelH * 0.13, panelW, "center")

    love.graphics.setFont(font(panelH * 0.082))
    for i, line in ipairs(lines) do
        love.graphics.printf(line, x, y + panelH * 0.4 + (i - 1) * panelH * 0.115, panelW, "center")
    end
end

local function drawOverlay()
    if game.state == "over" then
        drawPanel("GAME OVER", {
            string.format("Coins %d/%d    Gems %d/%d", game.coins, world.totalCoins, game.gems, world.totalGems),
            string.format("Score %d", game.score),
            "Tap to try again",
        })
    elseif game.state == "won" then
        drawPanel("LEVEL COMPLETE", {
            string.format("Coins %d/%d    Gems %d/%d", game.coins, world.totalCoins, game.gems, world.totalGems),
            string.format("Time %ds    Score %d", math.floor(game.time), game.score),
            "Tap to play again",
        })
    end
end

-------------------------------------------------------------------- callbacks

function love.load()
    love.graphics.setDefaultFilter("linear", "linear")
    love.graphics.setBackgroundColor(SKY)

    parseLevel()
    loadAssets()

    game.checkpoint.x, game.checkpoint.y = world.spawn.x, world.spawn.y
    respawnPlayer()
    game.invuln = 0

    recomputeView()
    snapCamera()
end

function love.resize()
    recomputeView()
end

function love.update(dt)
    dt = math.min(dt, 0.25)
    syncControls()

    if controls.jump and not controls.jumpPrev then
        player.jumpBuffer = JUMP_BUFFER
    end
    controls.jumpPrev = controls.jump

    local remaining = dt
    local steps = 0
    while remaining > 0 and steps < MAX_STEPS do
        local step = math.min(FIXED_STEP, remaining)
        stepGame(step)
        remaining = remaining - step
        steps = steps + 1
    end

    updateCamera(dt)
end

function love.draw()
    drawBackground()

    love.graphics.push()
    love.graphics.translate(-cam.x * game.zoom, -cam.y * game.zoom)
    love.graphics.scale(game.zoom)
    drawWorld()
    love.graphics.pop()

    drawButtons()
    drawHud()
    drawOverlay()
end

function love.touchpressed(id, x, y)
    if anyPress() then
        return
    end
    local name = buttonAt(x, y)
    if name then
        touches[id] = name
        syncControls()
    end
end

function love.touchmoved(id, x, y)
    if touches[id] then
        local name = buttonAt(x, y)
        if name ~= touches[id] then
            touches[id] = name
            syncControls()
        end
    end
end

function love.touchreleased(id)
    touches[id] = nil
    syncControls()
end

function love.mousepressed(x, y, button)
    if button ~= 1 then
        return
    end
    if anyPress() then
        return
    end
    local name = buttonAt(x, y)
    if name then
        touches.mouse = name
        syncControls()
    end
end

function love.mousemoved(x, y)
    if touches.mouse then
        local name = buttonAt(x, y)
        if name ~= touches.mouse then
            touches.mouse = name
            syncControls()
        end
    end
end

function love.mousereleased(_, _, button)
    if button == 1 and touches.mouse then
        touches.mouse = nil
        syncControls()
    end
end

function love.keypressed(key)
    if key == "escape" then
        love.event.quit()
        return
    end

    if game.state == "won" or game.state == "over" then
        if key == "space" or key == "return" or key == "r" then
            restart()
        end
        return
    end

    if key == "left" or key == "a" then
        keys.left = true
    elseif key == "right" or key == "d" then
        keys.right = true
    elseif key == "space" or key == "up" or key == "w" then
        keys.jump = true
    elseif key == "r" then
        restart()
    end
    syncControls()
end

function love.keyreleased(key)
    if key == "left" or key == "a" then
        keys.left = false
    elseif key == "right" or key == "d" then
        keys.right = false
    elseif key == "space" or key == "up" or key == "w" then
        keys.jump = false
    end
    syncControls()
end
