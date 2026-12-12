local helpers = {}

local fonts = {}
local pools = {}
local cursor = {}

function helpers.setColor(color, alpha)
    love.graphics.setColor(color[1], color[2], color[3], alpha or 1)
end

function helpers.clamp(value, low, high)
    if value < low then
        return low
    elseif value > high then
        return high
    end
    return value
end

function helpers.lerp(a, b, t)
    return a + (b - a) * t
end

function helpers.sign(value)
    if value > 0 then
        return 1
    elseif value < 0 then
        return -1
    end
    return 0
end

--- Frame-rate independent smoothing factor, i.e. `1 - math.exp(-rate * dt)`.
function helpers.smooth(rate, dt)
    return 1 - math.exp(-rate * dt)
end

function helpers.font(size)
    size = math.max(10, math.floor(size))
    local cached = fonts[size]
    if not cached then
        cached = love.graphics.newFont(size)
        fonts[size] = cached
    end
    return cached
end

--- Notch / cutout offsets reported by the host window, in pixels.
function helpers.safeInsets()
    if love.window and love.window.getSafeArea then
        local ok, x, y = pcall(love.window.getSafeArea)
        if ok and type(x) == "number" and type(y) == "number" then
            return x, y
        end
    end
    return 0, 0
end

function helpers.safeTop()
    local _, top = helpers.safeInsets()
    return math.max(top, love.graphics.getHeight() * 0.04)
end

--- Screen-edge insets (left, top, right, bottom) that UI must stay clear of:
--- notches, rounded corners and the system gesture bar.
function helpers.safeArea()
    local w, h = love.graphics.getDimensions()
    if love.window and love.window.getSafeArea then
        local ok, x, y, sw, sh = pcall(love.window.getSafeArea)
        if
            ok
            and type(x) == "number"
            and type(y) == "number"
            and type(sw) == "number"
            and type(sh) == "number"
        then
            return x, y, math.max(0, w - (x + sw)), math.max(0, h - (y + sh))
        end
    end
    return 0, 0, 0, 0
end

--- Loads an image, returning nil instead of crashing when it is missing.
function helpers.loadImage(path)
    local ok, image = pcall(love.graphics.newImage, path)
    if not ok or not image then
        return nil
    end
    image:setFilter("linear", "linear")
    return image
end

--- Loads `path` as a pool of `voices` copies so repeated plays can overlap.
function helpers.loadSound(name, path, voices)
    if pools[name] then
        return
    end

    local ok, first = pcall(love.audio.newSource, path, "static")
    if not ok or not first then
        return
    end

    first:setVolume(0.7)
    local pool = { first }
    for _ = 2, voices or 4 do
        local copied, copy = pcall(first.clone, first)
        if not copied or not copy then
            break
        end
        copy:setVolume(0.7)
        pool[#pool + 1] = copy
    end
    pools[name] = pool
end

function helpers.play(name, volume, pitch)
    local pool = pools[name]
    if not pool then
        return
    end

    cursor[name] = (cursor[name] or 0) % #pool + 1
    local source = pool[cursor[name]]
    pcall(function()
        source:stop()
        if volume then
            source:setVolume(volume)
        end
        if pitch then
            source:setPitch(pitch)
        end
        source:play()
    end)
end

return helpers
