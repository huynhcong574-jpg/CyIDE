local helpers = require("helpers")

local RADIUS = 30

local x, y
local dragging = false

function love.load()
    x = love.graphics.getWidth() / 2
    y = love.graphics.getHeight() / 2
end

function love.update()
    x = math.max(RADIUS, math.min(love.graphics.getWidth() - RADIUS, x))
    y = math.max(RADIUS, math.min(love.graphics.getHeight() - RADIUS, y))
end

function love.draw()
    love.graphics.circle("fill", x, y, RADIUS)
    helpers.drawStats()
end

local function startDrag(px, py)
    x, y = px, py
    dragging = true
end

local function moveDrag(px, py)
    if dragging then
        x, y = px, py
    end
end

-- Touch drag. LÖVE reports touch positions in screen pixels, exactly like the
-- mouse callbacks, so both inputs drive the same drag state.
function love.touchpressed(_, px, py)
    startDrag(px, py)
end

function love.touchmoved(_, px, py)
    moveDrag(px, py)
end

function love.touchreleased()
    dragging = false
end

function love.mousepressed(mx, my, button)
    if button == 1 then
        startDrag(mx, my)
    end
end

function love.mousemoved(mx, my)
    moveDrag(mx, my)
end

function love.mousereleased(_, _, button)
    if button == 1 then
        dragging = false
    end
end

function love.keypressed(key)
    if key == "escape" then
        love.event.quit()
    end
end
