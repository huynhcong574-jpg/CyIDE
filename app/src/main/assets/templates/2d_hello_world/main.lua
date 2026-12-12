function love.draw()
    local font = love.graphics.getFont()
    local width, height = love.graphics.getDimensions()
    local text = "Hello World from LÖVE!"

    love.graphics.printf(text, 0, (height - font:getHeight()) / 2, width, "center")
end

function love.keypressed(key)
    if key == "escape" then
        love.event.quit()
    end
end
