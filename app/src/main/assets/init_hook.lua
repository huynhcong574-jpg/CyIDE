-- Default init_hook.lua
-- This script runs automatically before loading the game's main.lua.

-- Load the raw JNI reflection bridge
local raw_api = require("engineapi")

-- Create the transparent proxy wrapper for EngineAPI
local EngineAPI = {}
setmetatable(EngineAPI, {
    __index = function(t, key)
        local f = function(...)
            return raw_api._invoke(key, ...)
        end
        t[key] = f -- Cache the resolved function
        return f
    end
})

-- Expose EngineAPI globally so games can use other Java methods if needed
_G.EngineAPI = EngineAPI