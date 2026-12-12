local helpers = require("helpers")
local setColor, font, beep = helpers.setColor, helpers.font, helpers.beep

local BASE_STEP = 0.16
local MIN_STEP = 0.07
local FIXED_STEP = 1 / 30

local BOARD = { 0.06, 0.08, 0.12 }
local BOARD_ALT = { 0.08, 0.10, 0.15 }
local SNAKE = { 0.29, 0.87, 0.50 }
local SNAKE_HEAD = { 0.13, 0.71, 0.36 }
local FOOD = { 0.94, 0.27, 0.27 }
local LEAF = { 0.35, 0.78, 0.35 }
local WHITE = { 1, 1, 1 }
local INK = { 0.12, 0.15, 0.19 }

local state, snake, direction, queued, food, score, best
local stepTimer, stepInterval, cols, rows, cell, originX, originY, hudY, hudSize
local pressStart

local function layout()
    local w, h = love.graphics.getDimensions()
    local insetLeft, insetTop = helpers.safeInsets()
    local margin = math.min(w, h) * 0.03
    local left = margin + insetLeft
    local right = w - margin - insetLeft
    local top = helpers.safeTop() + h * 0.045
    local bottom = h - margin

    cell = math.max(10, math.floor(math.min((right - left) / 14, (bottom - top) / 18)))
    cols = math.max(8, math.floor((right - left) / cell))
    rows = math.max(8, math.floor((bottom - top) / cell))
    originX = math.floor((w - cols * cell) / 2)
    originY = math.floor(top + ((bottom - top) - rows * cell) / 2)

    hudY = insetTop
    hudSize = h * 0.032
end

local function cellCenterX(column)
    return originX + (column - 0.5) * cell
end

local function cellCenterY(row)
    return originY + (row - 0.5) * cell
end

local function occupied(x, y)
    for _, part in ipairs(snake) do
        if part.x == x and part.y == y then
            return true
        end
    end
    return false
end

local function placeFood()
    local free = {}
    for x = 1, cols do
        for y = 1, rows do
            if not occupied(x, y) then
                free[#free + 1] = { x = x, y = y }
            end
        end
    end

    if #free == 0 then
        state = "won"
        best = math.max(best, score)
        return
    end

    local pick = free[love.math.random(#free)]
    food = { x = pick.x, y = pick.y }
end

local function reset()
    layout()
    state = "ready"
    score = 0
    stepTimer = 0
    stepInterval = BASE_STEP
    direction = { x = 1, y = 0 }
    queued = nil
    pressStart = nil

    local centerX, centerY = math.floor(cols / 2), math.floor(rows / 2)
    snake = {}
    for i = 1, 3 do
        snake[i] = { x = centerX - (i - 1), y = centerY }
    end

    placeFood()
end

local function gameOver()
    state = "over"
    best = math.max(best, score)
    beep(180, 0.2)
end

local function turn(stepX, stepY)
    if state ~= "play" then
        return
    end

    local base = queued or direction
    local reversing = base.x == -stepX and base.y == -stepY
    local repeating = base.x == stepX and base.y == stepY
    if reversing or repeating then
        return
    end

    queued = { x = stepX, y = stepY }
end

local function step()
    if queued then
        direction = queued
        queued = nil
    end

    local head = { x = snake[1].x + direction.x, y = snake[1].y + direction.y }

    if head.x < 1 or head.x > cols or head.y < 1 or head.y > rows then
        gameOver()
        return
    end

    for i = 1, #snake - 1 do
        if snake[i].x == head.x and snake[i].y == head.y then
            gameOver()
            return
        end
    end

    local ate = head.x == food.x and head.y == food.y
    table.insert(snake, 1, head)

    if ate then
        score = score + 1
        best = math.max(best, score)
        stepInterval = math.max(MIN_STEP, BASE_STEP - score * 0.004)
        beep(920, 0.05)
        placeFood()
    else
        table.remove(snake)
    end
end

local function update(dt)
    if state ~= "play" then
        return
    end

    stepTimer = stepTimer + dt
    while stepTimer >= stepInterval do
        stepTimer = stepTimer - stepInterval
        step()
        if state ~= "play" then
            return
        end
    end
end

local function start()
    if state == "ready" then
        state = "play"
    elseif state == "over" or state == "won" then
        reset()
        state = "play"
    end
end

local function drawBoard()
    local w, h = love.graphics.getDimensions()

    setColor(BOARD)
    love.graphics.rectangle("fill", 0, 0, w, h)

    setColor(BOARD_ALT)
    for x = 1, cols do
        for y = 1, rows do
            if (x + y) % 2 == 0 then
                love.graphics.rectangle("fill", originX + (x - 1) * cell, originY + (y - 1) * cell, cell, cell)
            end
        end
    end
end

local function drawFood()
    if not food then
        return
    end

    local cx, cy = cellCenterX(food.x), cellCenterY(food.y)

    setColor(FOOD)
    love.graphics.circle("fill", cx, cy, cell * 0.34)

    setColor(WHITE, 0.35)
    love.graphics.circle("fill", cx - cell * 0.1, cy - cell * 0.12, cell * 0.09)

    setColor(LEAF)
    love.graphics.ellipse("fill", cx + cell * 0.14, cy - cell * 0.34, cell * 0.16, cell * 0.08)
end

local function drawSnake()
    local pad = math.max(1, cell * 0.08)

    for i = #snake, 1, -1 do
        local part = snake[i]
        setColor(i == 1 and SNAKE_HEAD or SNAKE)
        love.graphics.rectangle(
            "fill",
            originX + (part.x - 1) * cell + pad,
            originY + (part.y - 1) * cell + pad,
            cell - pad * 2,
            cell - pad * 2,
            cell * 0.28,
            cell * 0.28
        )
    end

    local cx, cy = cellCenterX(snake[1].x), cellCenterY(snake[1].y)
    local eye = math.max(1.2, cell * 0.09)
    local forwardX, forwardY = direction.x * cell * 0.16, direction.y * cell * 0.16
    local sideX, sideY = direction.y * cell * 0.17, direction.x * cell * 0.17

    setColor(WHITE)
    love.graphics.circle("fill", cx + forwardX - sideX, cy + forwardY - sideY, eye)
    love.graphics.circle("fill", cx + forwardX + sideX, cy + forwardY + sideY, eye)

    setColor(INK)
    love.graphics.circle("fill", cx + forwardX * 1.5 - sideX * 1.1, cy + forwardY * 1.5 - sideY * 1.1, eye * 0.55)
    love.graphics.circle("fill", cx + forwardX * 1.5 + sideX * 1.1, cy + forwardY * 1.5 + sideY * 1.1, eye * 0.55)
end

local function drawStatus()
    local w, h = love.graphics.getDimensions()

    love.graphics.setFont(font(hudSize))
    setColor(WHITE)
    love.graphics.printf("Score " .. score, 0, hudY, w, "center")

    setColor(WHITE, 0.55)
    love.graphics.printf("Best " .. best, 0, hudY + hudSize * 1.35, w, "center")
end

local function drawOverlay()
    if state == "play" then
        return
    end

    local w, h = love.graphics.getDimensions()
    local middle = originY + rows * cell / 2

    setColor(INK, 0.6)
    love.graphics.rectangle("fill", 0, middle - h * 0.1, w, h * 0.2)

    love.graphics.setFont(font(h * 0.055))
    setColor(WHITE)

    local title = "SNAKE"
    if state == "won" then
        title = "BOARD CLEARED"
    elseif state == "over" then
        title = "GAME OVER"
    end
    love.graphics.printf(title, 0, middle - h * 0.085, w, "center")

    love.graphics.setFont(font(h * 0.028))
    local hint = state == "ready" and "Swipe to steer - tap to start" or "Tap to play again"
    love.graphics.printf(hint, 0, middle + h * 0.01, w, "center")
end

local function draw()
    drawBoard()
    drawFood()
    drawSnake()
    drawStatus()
    drawOverlay()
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

function love.mousepressed(x, y, button)
    if button ~= 1 then
        return
    end

    if state == "over" or state == "won" then
        reset()
        state = "play"
        return
    end

    state = "play"
    pressStart = { x = x, y = y }
end

function love.mousemoved(x, y)
    if not pressStart then
        return
    end

    local dx, dy = x - pressStart.x, y - pressStart.y
    local threshold = math.max(16, cell)
    if math.abs(dx) < threshold and math.abs(dy) < threshold then
        return
    end

    if math.abs(dx) > math.abs(dy) then
        turn(dx > 0 and 1 or -1, 0)
    else
        turn(0, dy > 0 and 1 or -1)
    end

    pressStart = { x = x, y = y }
end

function love.mousereleased(_, _, button)
    if button ~= 1 then
        return
    end

    if pressStart then
        pressStart = nil
        start()
    end
end

function love.keypressed(key)
    if key == "up" or key == "w" then
        start()
        turn(0, -1)
    elseif key == "down" or key == "s" then
        start()
        turn(0, 1)
    elseif key == "left" or key == "a" then
        start()
        turn(-1, 0)
    elseif key == "right" or key == "d" then
        start()
        turn(1, 0)
    elseif key == "space" or key == "return" then
        start()
    elseif key == "escape" then
        love.event.quit()
    end
end
