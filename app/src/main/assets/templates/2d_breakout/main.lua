local helpers = require("helpers")
local setColor, clamp, font, beep = helpers.setColor, helpers.clamp, helpers.font, helpers.beep

local ROWS, COLS = 5, 9
local START_LIVES = 3
local FIXED_STEP = 1 / 30

local BACKGROUND = { 0.05, 0.07, 0.11 }
local PADDLE = { 0.26, 0.83, 0.96 }
local BALL = { 0.98, 0.98, 1.0 }
local HUD = { 0.72, 0.78, 0.88 }
local WHITE = { 1, 1, 1 }
local INK = { 0.10, 0.13, 0.17 }
local BRICK_COLORS = {
    { 0.94, 0.35, 0.42 },
    { 0.98, 0.58, 0.30 },
    { 0.96, 0.83, 0.31 },
    { 0.40, 0.82, 0.52 },
    { 0.42, 0.65, 0.96 },
}

local state, bricks, bricksLeft, ball, paddleX, lives, score, best
local width, height, insetTop, paddleWidth, paddleHeight, paddleY, ballRadius
local brickWidth, brickHeight, brickGap, brickTop
local keyLeft, keyRight

local function layout()
    width, height = love.graphics.getDimensions()
    insetTop = helpers.safeTop()

    paddleWidth = math.max(width * 0.2, 64)
    paddleHeight = math.max(10, height * 0.02)
    paddleY = height * 0.9
    ballRadius = math.max(5, math.min(width, height) * 0.016)
    brickGap = math.max(3, width * 0.012)
    brickWidth = (width - brickGap * (COLS + 1)) / COLS
    brickHeight = math.max(14, height * 0.032)
    brickTop = insetTop + height * 0.105
end

local function ballSpeed()
    return math.min(width, height) * 1.15
end

local function buildBricks()
    bricks = {}
    bricksLeft = ROWS * COLS

    for row = 1, ROWS do
        for col = 1, COLS do
            bricks[#bricks + 1] = {
                x = brickGap + (col - 1) * (brickWidth + brickGap),
                y = brickTop + (row - 1) * (brickHeight + brickGap),
                color = BRICK_COLORS[(row - 1) % #BRICK_COLORS + 1],
            }
        end
    end
end

local function resetBall()
    ball = { x = paddleX, y = paddleY - ballRadius - 2, vx = 0, vy = 0, stuck = true }
end

local function reset()
    layout()
    state = "ready"
    lives = START_LIVES
    score = 0
    paddleX = width / 2
    buildBricks()
    resetBall()
end

local function launch()
    if not ball.stuck then
        return
    end

    local speed = ballSpeed()
    local angle = (love.math.random() - 0.5) * 0.8
    ball.vx = math.sin(angle) * speed
    ball.vy = -math.cos(angle) * speed
    ball.stuck = false
    state = "play"
    beep(520, 0.05)
end

local function primaryAction()
    if state == "over" or state == "won" then
        reset()
    end
    launch()
end

local function loseLife()
    lives = lives - 1

    if lives <= 0 then
        state = "over"
        best = math.max(best, score)
        beep(200, 0.25)
    else
        state = "ready"
        resetBall()
        beep(260, 0.12)
    end
end

local function hitBrick(brick)
    local left = ball.x - ballRadius
    local right = ball.x + ballRadius
    local top = ball.y - ballRadius
    local bottom = ball.y + ballRadius

    local overlapX = math.min(right - brick.x, brick.x + brickWidth - left)
    local overlapY = math.min(bottom - brick.y, brick.y + brickHeight - top)

    if overlapX < overlapY then
        ball.vx = -ball.vx
    else
        ball.vy = -ball.vy
    end
end

local function bounceOffPaddle()
    local speed = math.max(ballSpeed(), math.sqrt(ball.vx * ball.vx + ball.vy * ball.vy))
    local angle = (ball.x - paddleX) / (paddleWidth / 2)
    ball.vx = math.sin(angle) * speed
    ball.vy = -math.abs(math.cos(angle) * speed)
    ball.y = paddleY - ballRadius - 1
    beep(620, 0.04)
end

local function updateBall(dt)
    local travel = math.sqrt(ball.vx * ball.vx + ball.vy * ball.vy) * dt
    local steps = math.max(1, math.ceil(travel / math.max(4, ballRadius * 0.8)))
    local stepDt = dt / steps

    for _ = 1, steps do
        ball.x = ball.x + ball.vx * stepDt
        ball.y = ball.y + ball.vy * stepDt

        if ball.x - ballRadius < 0 then
            ball.x = ballRadius
            ball.vx = math.abs(ball.vx)
            beep(700, 0.03)
        elseif ball.x + ballRadius > width then
            ball.x = width - ballRadius
            ball.vx = -math.abs(ball.vx)
            beep(700, 0.03)
        end

        if ball.y - ballRadius < 0 then
            ball.y = ballRadius
            ball.vy = math.abs(ball.vy)
            beep(700, 0.03)
        end

        local hitPaddle = ball.vy > 0
            and ball.y + ballRadius >= paddleY
            and ball.y - ballRadius <= paddleY + paddleHeight
            and math.abs(ball.x - paddleX) <= paddleWidth / 2
        if hitPaddle then
            bounceOffPaddle()
        end

        for i = #bricks, 1, -1 do
            local brick = bricks[i]
            local overlaps = ball.x + ballRadius > brick.x
                and ball.x - ballRadius < brick.x + brickWidth
                and ball.y + ballRadius > brick.y
                and ball.y - ballRadius < brick.y + brickHeight
            if overlaps then
                hitBrick(brick)
                table.remove(bricks, i)
                bricksLeft = bricksLeft - 1
                score = score + 10
                beep(880, 0.04)

                if bricksLeft == 0 then
                    state = "won"
                    best = math.max(best, score)
                    beep(1200, 0.2)
                    return
                end
                break
            end
        end

        if ball.y - ballRadius > height then
            loseLife()
            return
        end
    end

    local minVertical = ballSpeed() * 0.32
    if math.abs(ball.vy) < minVertical then
        ball.vy = (ball.vy >= 0 and 1 or -1) * minVertical
    end
end

local function update(dt)
    layout()

    if keyLeft ~= keyRight then
        paddleX = paddleX + (keyRight and 1 or -1) * width * 0.9 * dt
    end
    paddleX = clamp(paddleX, paddleWidth / 2, width - paddleWidth / 2)

    if state == "play" then
        updateBall(dt)
    elseif ball.stuck then
        ball.x = paddleX
        ball.y = paddleY - ballRadius - 2
    end
end

local function drawBricks()
    local radius = math.min(brickHeight * 0.3, 8)
    for _, brick in ipairs(bricks) do
        setColor(brick.color)
        love.graphics.rectangle("fill", brick.x, brick.y, brickWidth, brickHeight, radius, radius)

        setColor(WHITE, 0.22)
        love.graphics.rectangle(
            "fill",
            brick.x + brickWidth * 0.08,
            brick.y + brickHeight * 0.12,
            brickWidth * 0.84,
            brickHeight * 0.22,
            radius * 0.6,
            radius * 0.6
        )
    end
end

local function drawPaddle()
    setColor(PADDLE)
    love.graphics.rectangle(
        "fill",
        paddleX - paddleWidth / 2,
        paddleY,
        paddleWidth,
        paddleHeight,
        paddleHeight / 2,
        paddleHeight / 2
    )
end

local function drawHud()
    local top = insetTop + height * 0.018
    love.graphics.setFont(font(height * 0.032))
    setColor(HUD)

    love.graphics.printf("SCORE " .. score, width * 0.05, top, width * 0.5, "left")
    love.graphics.printf("LIVES " .. math.max(lives, 0), 0, top, width * 0.95, "right")
end

local function drawOverlay()
    if state == "ready" then
        love.graphics.setFont(font(height * 0.03))
        setColor(HUD)
        love.graphics.printf("Tap or click to launch - drag to move", 0, paddleY - height * 0.09, width, "center")
    elseif state == "over" or state == "won" then
        setColor(INK, 0.6)
        love.graphics.rectangle("fill", 0, height * 0.34, width, height * 0.24)

        love.graphics.setFont(font(height * 0.055))
        setColor(WHITE)
        love.graphics.printf(state == "won" and "BOARD CLEARED" or "GAME OVER", 0, height * 0.36, width, "center")

        love.graphics.setFont(font(height * 0.03))
        love.graphics.printf("Score " .. score .. "    Best " .. best, 0, height * 0.45, width, "center")
        love.graphics.printf("Tap to play again", 0, height * 0.50, width, "center")
    end
end

local function draw()
    love.graphics.clear(BACKGROUND[1], BACKGROUND[2], BACKGROUND[3])

    drawBricks()
    drawPaddle()

    setColor(BALL)
    love.graphics.circle("fill", ball.x, ball.y, ballRadius)

    drawHud()
    drawOverlay()
end

function love.load()
    best = 0
    reset()
end

function love.resize()
    local relativePaddle = paddleX / math.max(width, 1)
    reset()
    paddleX = relativePaddle * width
end

function love.update(dt)
    update(math.min(dt, FIXED_STEP))
end

function love.draw()
    draw()
end

function love.mousepressed(x, y, button)
    if button ~= 1 then
        return
    end
    paddleX = clamp(x, paddleWidth / 2, width - paddleWidth / 2)
    primaryAction()
end

function love.mousemoved(x)
    paddleX = clamp(x, paddleWidth / 2, width - paddleWidth / 2)
end

function love.keypressed(key)
    if key == "left" or key == "a" then
        keyLeft = true
    elseif key == "right" or key == "d" then
        keyRight = true
    elseif key == "space" or key == "return" or key == "up" then
        primaryAction()
    elseif key == "escape" then
        love.event.quit()
    end
end

function love.keyreleased(key)
    if key == "left" or key == "a" then
        keyLeft = false
    elseif key == "right" or key == "d" then
        keyRight = false
    end
end
