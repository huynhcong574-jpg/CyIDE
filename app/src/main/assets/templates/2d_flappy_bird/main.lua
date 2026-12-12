local helpers = require("helpers")
local setColor, clamp, font, beep = helpers.setColor, helpers.clamp, helpers.font, helpers.beep

local PIPE_INTERVAL = 1.45
local FIXED_STEP = 1 / 30

local SKY_TOP = { 0.35, 0.74, 0.92 }
local SKY_BOTTOM = { 0.72, 0.93, 0.98 }
local PIPE = { 0.30, 0.72, 0.35 }
local PIPE_DARK = { 0.19, 0.53, 0.25 }
local GROUND = { 0.87, 0.80, 0.52 }
local GROUND_DARK = { 0.78, 0.68, 0.38 }
local BIRD = { 0.98, 0.85, 0.20 }
local BIRD_WING = { 0.95, 0.68, 0.14 }
local BEAK = { 0.96, 0.51, 0.15 }
local WHITE = { 1, 1, 1 }
local INK = { 0.12, 0.15, 0.19 }

local layout = {}
local state, bird, pipes, score, best, spawnTimer, elapsed, groundScroll
local sky, skyWidth, skyHeight

local function measure()
    local w, h = love.graphics.getDimensions()

    layout.width, layout.height = w, h
    layout.ground = h * 0.14
    layout.gap = h * 0.27
    layout.pipeWidth = math.min(w * 0.17, h * 0.16)
    layout.speed = w * 0.42
    layout.gravity = h * 2.3
    layout.flap = -h * 0.64
    layout.radius = h * 0.028
    layout.insetTop = helpers.safeTop()
end

local function reset()
    measure()

    state = "ready"
    score = 0
    spawnTimer = 0
    elapsed = 0
    groundScroll = 0
    bird = { x = layout.width * 0.30, y = layout.height * 0.42, vy = 0, wing = 0 }
    pipes = {}
end

local function spawnPipe()
    local margin = layout.height * 0.08
    local range = math.max(1, layout.height - layout.ground - layout.gap - margin * 2)

    pipes[#pipes + 1] = {
        x = layout.width + layout.pipeWidth * 0.1,
        top = margin + love.math.random() * range,
        scored = false,
    }
end

local function gameOver()
    if state ~= "play" then
        return
    end

    state = "over"
    elapsed = 0
    best = math.max(best, score)
    bird.vy = -layout.height * 0.18
    beep(220, 0.18)
end

local function flap()
    if state == "ready" then
        state = "play"
        spawnTimer = 0
        bird.vy = layout.flap
        beep(760, 0.06)
    elseif state == "play" then
        bird.vy = layout.flap
        beep(760, 0.05)
    elseif elapsed > 0.7 then
        reset()
    end
end

local function update(dt)
    measure()

    local h = layout.height
    elapsed = elapsed + dt

    if state == "ready" then
        bird.y = h * 0.42 + math.sin(elapsed * 5) * h * 0.012
        bird.wing = bird.wing + dt * 16
        groundScroll = (groundScroll + layout.speed * dt) % (layout.width * 0.12)
        return
    end

    if state == "over" then
        bird.vy = bird.vy + layout.gravity * dt
        bird.y = math.min(bird.y + bird.vy * dt, h - layout.ground - layout.radius)
        return
    end

    bird.vy = bird.vy + layout.gravity * dt
    bird.y = bird.y + bird.vy * dt
    bird.wing = bird.wing + dt * 16
    groundScroll = (groundScroll + layout.speed * dt) % (layout.width * 0.12)

    if bird.y - layout.radius < 0 then
        bird.y = layout.radius
        bird.vy = 0
    end

    spawnTimer = spawnTimer + dt
    while spawnTimer >= PIPE_INTERVAL do
        spawnTimer = spawnTimer - PIPE_INTERVAL
        spawnPipe()
    end

    for i = #pipes, 1, -1 do
        local pipe = pipes[i]
        pipe.x = pipe.x - layout.speed * dt

        if not pipe.scored and pipe.x + layout.pipeWidth < bird.x then
            pipe.scored = true
            score = score + 1
            beep(1040, 0.05)
        end

        if pipe.x + layout.pipeWidth < -10 then
            table.remove(pipes, i)
        end
    end

    for _, pipe in ipairs(pipes) do
        local insidePipe = bird.x + layout.radius > pipe.x and bird.x - layout.radius < pipe.x + layout.pipeWidth
        local outsideGap = bird.y - layout.radius < pipe.top or bird.y + layout.radius > pipe.top + layout.gap
        if insidePipe and outsideGap then
            gameOver()
            return
        end
    end

    if bird.y + layout.radius >= h - layout.ground then
        bird.y = h - layout.ground - layout.radius
        gameOver()
    end
end

local function drawSky()
    local w, h = layout.width, layout.height
    if not sky or skyWidth ~= w or skyHeight ~= h then
        sky = love.graphics.newMesh({
            { 0, 0, 0, 0, SKY_TOP[1], SKY_TOP[2], SKY_TOP[3], 1 },
            { w, 0, 1, 0, SKY_TOP[1], SKY_TOP[2], SKY_TOP[3], 1 },
            { w, h, 1, 1, SKY_BOTTOM[1], SKY_BOTTOM[2], SKY_BOTTOM[3], 1 },
            { 0, h, 0, 1, SKY_BOTTOM[1], SKY_BOTTOM[2], SKY_BOTTOM[3], 1 },
        }, "fan", "static")
        skyWidth, skyHeight = w, h
    end

    love.graphics.setColor(1, 1, 1, 1)
    love.graphics.draw(sky)
end

local function drawBird()
    local radius = layout.radius

    love.graphics.push()
    love.graphics.translate(bird.x, bird.y)
    love.graphics.rotate(clamp(bird.vy / (layout.height * 0.9), -0.5, 1.0))

    setColor(BIRD)
    love.graphics.circle("fill", 0, 0, radius)

    setColor(BIRD_WING)
    love.graphics.ellipse(
        "fill",
        -radius * 0.3,
        radius * 0.1 + math.sin(bird.wing) * radius * 0.25,
        radius * 0.6,
        radius * 0.4
    )

    setColor(WHITE)
    love.graphics.circle("fill", radius * 0.42, -radius * 0.36, radius * 0.32)

    setColor(INK)
    love.graphics.circle("fill", radius * 0.52, -radius * 0.36, radius * 0.16)

    setColor(BEAK)
    love.graphics.polygon("fill", radius * 0.75, 0, radius * 1.5, radius * 0.25, radius * 0.75, radius * 0.6)

    setColor(INK, 0.15)
    love.graphics.circle("line", 0, 0, radius)

    love.graphics.pop()
end

local function drawPipes()
    local width = layout.pipeWidth
    local gap = layout.gap
    local ground = layout.height - layout.ground
    local capHeight = math.min(width * 0.34, layout.height * 0.045)
    local overhang = width * 0.09

    for _, pipe in ipairs(pipes) do
        setColor(PIPE)
        love.graphics.rectangle("fill", pipe.x, 0, width, pipe.top)
        love.graphics.rectangle("fill", pipe.x, pipe.top + gap, width, ground - pipe.top - gap)

        setColor(PIPE_DARK)
        love.graphics.rectangle("fill", pipe.x - overhang, pipe.top - capHeight, width + overhang * 2, capHeight)
        love.graphics.rectangle("fill", pipe.x - overhang, pipe.top + gap, width + overhang * 2, capHeight)

        setColor(WHITE, 0.18)
        love.graphics.rectangle("fill", pipe.x + width * 0.12, 0, width * 0.16, pipe.top)
        love.graphics.rectangle("fill", pipe.x + width * 0.12, pipe.top + gap, width * 0.16, ground - pipe.top - gap)
    end
end

local function drawGround()
    local w = layout.width
    local height = layout.ground
    local top = layout.height - height
    local stripe = w * 0.12

    setColor(GROUND)
    love.graphics.rectangle("fill", 0, top, w, height)

    setColor(GROUND_DARK)
    local x = -groundScroll
    while x < w do
        love.graphics.rectangle("fill", x, top + height * 0.28, stripe * 0.5, height * 0.2)
        x = x + stripe
    end
    love.graphics.rectangle("fill", 0, top, w, math.max(2, height * 0.05))
end

local function drawCenteredText(text, y, size, color, shadow)
    local w = layout.width
    love.graphics.setFont(font(size))

    if shadow then
        setColor(INK, 0.35)
        love.graphics.printf(text, 1.5, y + 1.5, w, "center")
    end

    setColor(color)
    love.graphics.printf(text, 0, y, w, "center")
end

local function draw()
    local h = layout.height

    drawSky()
    drawPipes()
    drawGround()
    drawBird()

    if state == "ready" then
        drawCenteredText("FLAPPY", h * 0.14 + layout.insetTop, h * 0.075, WHITE, true)
        drawCenteredText("Tap anywhere to flap", h * 0.70, h * 0.032, WHITE, true)
    elseif state == "play" then
        drawCenteredText(tostring(score), h * 0.07 + layout.insetTop, h * 0.085, WHITE, true)
    else
        setColor(INK, 0.45)
        love.graphics.rectangle("fill", 0, h * 0.3, layout.width, h * 0.34)

        drawCenteredText("GAME OVER", h * 0.34, h * 0.06, WHITE, true)
        drawCenteredText("Score " .. score .. "    Best " .. best, h * 0.44, h * 0.034, WHITE, false)
        drawCenteredText("Tap to play again", h * 0.52, h * 0.03, WHITE, false)
    end
end

function love.load()
    best = 0
    reset()
end

function love.resize()
    reset()
end

function love.update(dt)
    update(math.min(dt, FIXED_STEP))
end

function love.draw()
    draw()
end

function love.mousepressed(_, _, button)
    if button == 1 then
        flap()
    end
end

function love.keypressed(key)
    if key == "space" or key == "up" or key == "w" or key == "return" then
        flap()
    elseif key == "escape" then
        love.event.quit()
    end
end
