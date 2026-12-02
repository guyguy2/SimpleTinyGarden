package com.happypuppy.simpletinygarden.render

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Texture
import com.happypuppy.simpletinygarden.domain.model.PlantType
import com.happypuppy.simpletinygarden.domain.model.PlotStage

/**
 * Owns and disposes all 16-bit pixel-art textures and studio badge assets.
 */
class GardenSprites {
    val backdrop: Texture = loadTexture("sprites/bg_garden_meadow.png")
    val soilDry: Texture = loadTexture("sprites/tile_soil_dry.png")
    val soilWet: Texture = loadTexture("sprites/tile_soil_wet.png")
    val seeds: Texture = loadTexture("sprites/prop_seeds.png")
    val sprout: Texture = loadTexture("sprites/prop_sprout.png")
    val wateringCan: Texture = loadTexture("sprites/prop_watering_can.png")
    val goldCan: Texture = loadTexture("sprites/prop_gold_can.png")
    val compost: Texture = loadTexture("sprites/prop_compost.png")
    val coin: Texture = loadTexture("sprites/prop_coin.png")
    val butterfly: Texture = loadTexture("sprites/prop_butterfly.png")
    val happyPuppyLogo: Texture = loadTexture("images/happy_puppy_logo.png")

    private val growingTextures: Map<PlantType, Texture> = mapOf(
        PlantType.CARROT to loadTexture("sprites/carrot_growing.png"),
        PlantType.RADISH to loadTexture("sprites/radish_growing.png"),
        PlantType.STRAWBERRY to loadTexture("sprites/strawberry_growing.png"),
        PlantType.BLUEBERRY to loadTexture("sprites/blueberry_growing.png"),
        PlantType.SUNFLOWER to loadTexture("sprites/sunflower_growing.png"),
        PlantType.TOMATO to loadTexture("sprites/tomato_growing.png"),
        PlantType.PUMPKIN to loadTexture("sprites/pumpkin_growing.png"),
        PlantType.WATERMELON to loadTexture("sprites/watermelon_growing.png"),
    )

    private val readyTextures: Map<PlantType, Texture> = mapOf(
        PlantType.CARROT to loadTexture("sprites/carrot_ready.png"),
        PlantType.RADISH to loadTexture("sprites/radish_ready.png"),
        PlantType.STRAWBERRY to loadTexture("sprites/strawberry_ready.png"),
        PlantType.BLUEBERRY to loadTexture("sprites/blueberry_ready.png"),
        PlantType.SUNFLOWER to loadTexture("sprites/sunflower_ready.png"),
        PlantType.TOMATO to loadTexture("sprites/tomato_ready.png"),
        PlantType.PUMPKIN to loadTexture("sprites/pumpkin_ready.png"),
        PlantType.WATERMELON to loadTexture("sprites/watermelon_ready.png"),
    )

    fun soil(isWatered: Boolean): Texture = if (isWatered) soilWet else soilDry

    fun readyIcon(type: PlantType): Texture = readyTextures.getValue(type)

    fun plantSprite(type: PlantType, stage: PlotStage): Texture? = when (stage) {
        PlotStage.EMPTY -> null
        PlotStage.PLANTED_SEED -> seeds
        PlotStage.SPROUT -> sprout
        PlotStage.GROWING -> growingTextures.getValue(type)
        PlotStage.MATURE -> readyTextures.getValue(type)
        PlotStage.READY_TO_HARVEST -> readyTextures.getValue(type)
    }

    private fun loadTexture(path: String): Texture =
        Texture(Gdx.files.internal(path)).apply {
            setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
        }

    fun dispose() {
        backdrop.dispose()
        soilDry.dispose()
        soilWet.dispose()
        seeds.dispose()
        sprout.dispose()
        wateringCan.dispose()
        goldCan.dispose()
        compost.dispose()
        coin.dispose()
        butterfly.dispose()
        happyPuppyLogo.dispose()
        for (tex in growingTextures.values) tex.dispose()
        for (tex in readyTextures.values) tex.dispose()
    }
}
