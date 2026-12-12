local g3d = require("g3d")
local helpers = require("helpers")

local earth = g3d.newModel("assets/sphere.obj", "assets/earth.png", { 4, 0, 0 })
local moon = g3d.newModel("assets/sphere.obj", "assets/moon.png", { 4, 5, 0 }, nil, 0.5)
local background = g3d.newModel("assets/sphere.obj", "assets/starfield.png", nil, nil, 500)
local timer = 0

function love.update(dt)
    timer = timer + dt
    moon:setTranslation(math.cos(timer) * 5 + 4, math.sin(timer) * 5, 0)
    moon:setRotation(0, 0, timer - math.pi / 2)
    earth:setRotation(0, 0, timer * 2 - math.pi / 2)
    g3d.camera.firstPersonMovement(dt)
end

function love.draw()
    earth:draw()
    moon:draw()
    background:draw()
    helpers.drawStats()
end

-- input processing

-- Touch look: drag anywhere on screen. LÖVE hands touch movement to the
-- callback as screen-pixel deltas, the same units love.mousemoved uses, so
-- both inputs can share one camera path.
function love.touchmoved(_, _, _, dx, dy)
    g3d.camera.firstPersonLook(dx, dy)
end

-- Mouse look. Android also synthesises mouse motion from a finger, so the
-- synthetic events (istouch) are skipped: love.touchmoved already handled
-- them, and running both would rotate the camera twice as fast.
function love.mousemoved(_, _, dx, dy, istouch)
    if istouch then
        return
    end
    g3d.camera.firstPersonLook(dx, dy)
end

function love.keypressed(key)
    if key == "escape" then
        love.event.quit()
    end
end
