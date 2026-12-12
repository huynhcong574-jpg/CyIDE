package dev.cyide.love2d.template

import android.content.Context
import dev.cyide.utils.copyAssetFolder
import java.io.File

data class LoveProjectTemplate(
    val id: String,
    val title: String,
    val description: String,
    val assetFolder: String,
    val previewAsset: String? = null
) {
    fun createProject(context: Context, targetDir: File): File {
        targetDir.mkdirs()
        copyAssetFolder(context, "templates/$assetFolder", targetDir)
        return targetDir
    }

    companion object {
        val ALL: List<LoveProjectTemplate> = listOf(
            LoveProjectTemplate(
                id = "2d_empty",
                title = "Empty 2D Project",
                description = "Minimal LÖVE 2D project with main.lua and conf.lua",
                assetFolder = "2d_empty"
            ),
            LoveProjectTemplate(
                id = "2d_hello_world",
                title = "Hello World",
                description = "Basic LÖVE 2D hello world starter",
                assetFolder = "2d_hello_world"
            ),
            LoveProjectTemplate(
                id = "2d_game_loop",
                title = "Game Loop",
                description = "Standard load, update, and draw game loop",
                assetFolder = "2d_game_loop"
            ),
            LoveProjectTemplate(
                id = "2d_breakout",
                title = "Breakout",
                description = "Classic 2D brick-breaker arcade template",
                assetFolder = "2d_breakout",
                previewAsset = "template_previews/2d_breakout.png"
            ),
            LoveProjectTemplate(
                id = "2d_flappy_bird",
                title = "Flappy Bird",
                description = "Side-scrolling tap-to-fly game template",
                assetFolder = "2d_flappy_bird",
                previewAsset = "template_previews/2d_flappy_bird.png"
            ),
            LoveProjectTemplate(
                id = "2d_platformer",
                title = "Platformer",
                description = "2D platformer with player physics and tiles",
                assetFolder = "2d_platformer",
                previewAsset = "template_previews/2d_platformer.png"
            ),
            LoveProjectTemplate(
                id = "2d_pong",
                title = "Pong",
                description = "Two-paddle classic arcade Pong template",
                assetFolder = "2d_pong",
                previewAsset = "template_previews/2d_pong.png"
            ),
            LoveProjectTemplate(
                id = "2d_snake",
                title = "Snake",
                description = "Grid-based Snake game template",
                assetFolder = "2d_snake",
                previewAsset = "template_previews/2d_snake.png"
            ),
            LoveProjectTemplate(
                id = "3d_earth",
                title = "3D Earth",
                description = "3D rendering demo in LÖVE",
                assetFolder = "3d_earth",
                previewAsset = "template_previews/3d_earth.png"
            )
        )
    }
}
