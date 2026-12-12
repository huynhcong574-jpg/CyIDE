local helpers = {}

local fonts = {}
local beeps = {}
local audioReady = true

function helpers.setColor(color, alpha)
    love.graphics.setColor(color[1], color[2], color[3], alpha or 1)
end

function helpers.clamp(value, low, high)
    return math.max(low, math.min(high, value))
end

function helpers.font(size)
    size = math.max(10, math.floor(size))
    fonts[size] = fonts[size] or love.graphics.newFont(size)
    return fonts[size]
end

function helpers.safeTop()
    if love.window and love.window.getSafeArea then
        local _, inset = love.window.getSafeArea()
        return math.max(inset or 0, love.graphics.getHeight() * 0.04)
    end
    return love.graphics.getHeight() * 0.04
end

local function newBeep(frequency, duration)
    local rate = 22050
    local samples = math.floor(rate * duration)
    local data = love.sound.newSoundData(samples, rate, 16, 1)
    for i = 0, samples - 1 do
        local fade = 1 - i / samples
        data:setSample(i, math.sin(i / rate * frequency * 2 * math.pi) * fade * 0.25)
    end
    return love.audio.newSource(data, "static")
end

function helpers.beep(frequency, duration)
    if not audioReady then
        return
    end

    local key = frequency .. ":" .. duration
    if not beeps[key] then
        local ok, source = pcall(newBeep, frequency, duration)
        if not ok then
            audioReady = false
            return
        end
        beeps[key] = source
    end

    pcall(function()
        beeps[key]:stop()
        beeps[key]:play()
    end)
end

return helpers
