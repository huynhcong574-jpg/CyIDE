local helpers = require("helpers")
local setColor, clamp, font, beep = helpers.setColor, helpers.clamp, helpers.font, helpers.beep

local WIN_SCORE = 7
local FIXED_STEP = 1 / 30

local BACKGROUND = { 0.06, 0.07, 0.11 }
local LINE = { 1, 1, 1 }
local PLAYER = { 0.26, 0.83, 0.96 }
local RIVAL = { 0.96, 0.45, 0.45 }
local BALL = { 0.98, 0.98, 1.0 }
local HUD = { 0.72, 0.78, 0.88 }
local WHITE = { 1, 1, 1 }
local INK = { 0.10, 0.13, 0.17 }

local state, ball, playerY, rivalY, playerScore, rivalScore, serveDelay, serveToPlayer
local width, height, insetTop, paddleWidth, paddleHeight, playerX, rivalX, ballRadius
local keyUp, keyDown

local function layout()
    width, height = love.graphics.getDimensions()
    insetTop = helpers.safeTop()

    paddleWidth = math.max(10, width * 0.022)
    paddleHeight = math.max(60, height * 0.16)
    playerX = width * 0.06
    rivalX = width * 0.94 - paddleWidth
    ballRadius = math.max(6, math.min(width, height) * 0.018)
end

local function ballSpeed()
    return math.min(width, height) * 0.95
end

local function resetBall(towardsPlayer)
    ball = { x = width / 2, y = height / 2, vx = 0, vy = 0 }
    serveToPlayer = towardsPlayer
    serveDelay = 0.8
    state = "ready"
end

local function reset()
    layout()
    playerScore = 0
    rivalScore = 0
    playerY = height / 2
    rivalY = height / 2
    resetBall(love.math.random(2) == 1)
end

local function serve()
    if state ~= "ready" then
        return
    end

    local speed = ballSpeed()
    local angle = (love.math.random() - 0.5) * 0.7
    ball.vx = (serveToPlayer and -1 or 1) * math.abs(math.cos(angle)) * speed
    ball.vy = math.sin(angle) * speed
    state = "play"
    beep(560, 0.05)
end

local function primaryAction()
    if state == "over" then
        reset()
    else
        serve()
    end
end

local function scorePoint(playerScored)
    if playerScored then
        playerScore = playerScore + 1
    else
        rivalScore = rivalScore + 1
    end
    beep(playerScored and 880 or 240, 0.12)

    if playerScore >= WIN_SCORE or rivalScore >= WIN_SCORE then
        state = "over"
    else
        resetBall(not playerScored)
    end
end

local function updatePlayer(dt)
    if keyUp ~= keyDown then
        playerY = playerY + (keyDown and 1 or -1) * height * 0.95 * dt
    end
    playerY = clamp(playerY, paddleHeight / 2, height - paddleHeight / 2)
end

local function updateRival(dt)
    local target = ball.y
    if ball.vx > 0 then
        target = ball.y + ball.vy * 0.12
    end

    local step = clamp(target - rivalY, -height * 0.62 * dt, height * 0.62 * dt)
    rivalY = clamp(rivalY + step, paddleHeight / 2, height - paddleHeight / 2)
end

local function paddleBounce(paddleCenter)
    local offset = clamp((ball.y - paddleCenter) / (paddleHeight / 2), -1, 1)
    local speed = math.max(ballSpeed(), math.sqrt(ball.vx * ball.vx + ball.vy * ball.vy))
    local angle = offset * 0.9

    ball.vx = (ball.vx > 0 and -1 or 1) * math.abs(math.cos(angle)) * speed
    ball.vy = math.sin(angle) * speed
    beep(660, 0.04)
end

local function updateBall(dt)
    local travel = math.sqrt(ball.vx * ball.vx + ball.vy * ball.vy) * dt
    local steps = math.max(1, math.ceil(travel / math.max(4, ballRadius)))
    local stepDt = dt / steps

    for _ = 1, steps do
        ball.x = ball.x + ball.vx * stepDt
        ball.y = ball.y + ball.vy * stepDt

        if ball.y - ballRadius < 0 then
            ball.y = ballRadius
            ball.vy = math.abs(ball.vy)
            beep(720, 0.03)
        elseif ball.y + ballRadius > height then
            ball.y = height - ballRadius
            ball.vy = -math.abs(ball.vy)
            beep(720, 0.03)
        end

        if ball.vx < 0 and ball.x - ballRadius <= playerX + paddleWidth then
            if math.abs(ball.y - playerY) <= paddleHeight / 2 then
                ball.x = playerX + paddleWidth + ballRadius
                paddleBounce(playerY)
            end
        elseif ball.vx > 0 and ball.x + ballRadius >= rivalX then
            if math.abs(ball.y - rivalY) <= paddleHeight / 2 then
                ball.x = rivalX - ballRadius
                paddleBounce(rivalY)
            end
        end

        if ball.x + ballRadius < 0 then
            scorePoint(false)
            return
        elseif ball.x - ballRadius > width then
            scorePoint(true)
            return
        end
    end
end

local function update(dt)
    layout()
    updatePlayer(dt)

    if state == "over" then
        return
    end

    updateRival(dt)

    if state == "ready" then
        serveDelay = serveDelay - dt
        if serveDelay <= 0 then
            serve()
        end
    else
        updateBall(dt)
    end
end

local function drawPaddle(x, centerY, color)
    setColor(color)
    love.graphics.rectangle(
        "fill",
        x,
        centerY - paddleHeight / 2,
        paddleWidth,
        paddleHeight,
        paddleWidth / 2,
        paddleWidth / 2
    )
end

local function drawCourt()
    setColor(LINE, 0.12)
    local dashHeight = height * 0.035
    local y = height * 0.04
    while y < height do
        love.graphics.rectangle("fill", width / 2 - 2, y, 4, dashHeight)
        y = y + dashHeight * 2
    end

    setColor(LINE, 0.08)
    love.graphics.rectangle("fill", 0, 0, width, 3)
    love.graphics.rectangle("fill", 0, height - 3, width, 3)
end

local function drawHud()
    local top = insetTop + height * 0.015
    love.graphics.setFont(font(height * 0.07))

    setColor(PLAYER, 0.85)
    love.graphics.printf(tostring(playerScore), 0, top, width * 0.5 - 20, "right")
    setColor(RIVAL, 0.85)
    love.graphics.printf(tostring(rivalScore), width * 0.5 + 20, top, width * 0.5 - 20, "left")
end

local function drawOverlay()
    if state == "over" then
        setColor(INK, 0.6)
        love.graphics.rectangle("fill", 0, height * 0.36, width, height * 0.22)

        love.graphics.setFont(font(height * 0.05))
        setColor(WHITE)
        love.graphics.printf(playerScore > rivalScore and "YOU WIN" or "AI WINS", 0, height * 0.38, width, "center")

        love.graphics.setFont(font(height * 0.03))
        love.graphics.printf("Tap to play again", 0, height * 0.47, width, "center")
    elseif state == "ready" then
        love.graphics.setFont(font(height * 0.03))
        setColor(HUD)
        love.graphics.printf("Slide to move - tap to serve", 0, height * 0.8, width, "center")
    end
end

local function draw()
    love.graphics.clear(BACKGROUND[1], BACKGROUND[2], BACKGROUND[3])

    drawCourt()
    drawPaddle(playerX, playerY, PLAYER)
    drawPaddle(rivalX, rivalY, RIVAL)

    if state ~= "over" then
        setColor(BALL)
        love.graphics.circle("fill", ball.x, ball.y, ballRadius)
    end

    drawHud()
    drawOverlay()
end

function love.load()
    reset()
end

function love.resize()
    local relativePlayer = playerY / math.max(height, 1)
    reset()
    playerY = clamp(relativePlayer * height, paddleHeight / 2, height - paddleHeight / 2)
end

function love.update(dt)
    update(math.min(dt, FIXED_STEP))
end

function love.draw()
    draw()
end

function love.mousepressed(_, y, button)
    if button ~= 1 then
        return
    end
    playerY = clamp(y, paddleHeight / 2, height - paddleHeight / 2)
    primaryAction()
end

function love.mousemoved(_, y)
    playerY = clamp(y, paddleHeight / 2, height - paddleHeight / 2)
end

function love.keypressed(key)
    if key == "up" or key == "w" then
        keyUp = true
    elseif key == "down" or key == "s" then
        keyDown = true
    elseif key == "space" or key == "return" then
        primaryAction()
    elseif key == "escape" then
        love.event.quit()
    end
end

function love.keyreleased(key)
    if key == "up" or key == "w" then
        keyUp = false
    elseif key == "down" or key == "s" then
        keyDown = false
    end
end
