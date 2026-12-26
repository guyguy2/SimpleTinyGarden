package com.happypuppy.simpletinygarden.audio

import com.happypuppy.simpletinygarden.domain.model.PlantType
import com.happypuppy.simpletinygarden.sim.GamePhase
import com.happypuppy.simpletinygarden.sim.GardenEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeMusicTarget(
    private var playing: Boolean = false,
) : MusicPlaybackTarget {
    var isPlayingChecks = 0
    var playCalls = 0
    var pauseCalls = 0

    override val isPlaying: Boolean
        get() {
            isPlayingChecks++
            return playing
        }

    override fun play() {
        playCalls++
        playing = true
    }

    override fun pause() {
        pauseCalls++
        playing = false
    }
}

class GardenAudioPolicyTest {

    @Test
    fun musicCoordinatorSkipsIpcChecksOnUnchangedFramesAndResyncsOnInvalidate() {
        val coordinator = MusicPlaybackCoordinator()
        val target = FakeMusicTarget(playing = false)

        // Transition to PLAYING starts music once
        coordinator.sync(GamePhase.PLAYING, modalOpen = false, musicEnabled = true, target = target)
        assertEquals(1, target.isPlayingChecks)
        assertEquals(1, target.playCalls)
        assertEquals(0, target.pauseCalls)

        // 120 unchanged frames must perform zero isPlaying/play/pause calls
        repeat(120) {
            coordinator.sync(GamePhase.PLAYING, modalOpen = false, musicEnabled = true, target = target)
        }
        assertEquals(1, target.isPlayingChecks)
        assertEquals(1, target.playCalls)
        assertEquals(0, target.pauseCalls)

        // Opening a modal pauses once, repeated frames stay silent
        coordinator.sync(GamePhase.PLAYING, modalOpen = true, musicEnabled = true, target = target)
        repeat(60) {
            coordinator.sync(GamePhase.PLAYING, modalOpen = true, musicEnabled = true, target = target)
        }
        assertEquals(2, target.isPlayingChecks)
        assertEquals(1, target.pauseCalls)

        // Closing modal resumes once
        coordinator.sync(GamePhase.PLAYING, modalOpen = false, musicEnabled = true, target = target)
        assertEquals(3, target.isPlayingChecks)
        assertEquals(2, target.playCalls)

        // Invalidate forces re-check (e.g. after resume() or stopAll())
        coordinator.invalidate()
        coordinator.sync(GamePhase.PLAYING, modalOpen = false, musicEnabled = true, target = target)
        assertEquals(4, target.isPlayingChecks)
        assertEquals(2, target.playCalls) // already playing, no redundant play()
    }

    @Test
    fun harvestAllBatchCoalescesTenEventsIntoSingleHapticAndSingleTraumaImpulse() {
        val batch = EventFeedbackBatch()
        val gate = VibrateCooldownGate(cooldownMs = 50L)

        // 9 normal PlotHarvested + 1 HarvestAllTriggered (1 golden in summary)
        val regularBatch = buildList<GardenEvent> {
            repeat(9) { idx ->
                add(
                    GardenEvent.PlotHarvested(
                        plotIndex = idx,
                        plantType = PlantType.CARROT,
                        rewardCoins = 10,
                        isFirstDiscovery = false,
                        isGolden = false,
                    ),
                )
            }
            add(GardenEvent.HarvestAllTriggered(count = 9, totalCoins = 90, goldenCount = 0))
        }
        batch.accumulate(regularBatch)
        assertEquals(34, batch.maxVibrateMs)
        assertEquals(0.32f, batch.maxTrauma, 0.0001f)

        // Including a golden harvest caps at 36ms / 0.35f instead of stacking to 0.75f
        val goldenBatch = buildList<GardenEvent> {
            repeat(8) { idx ->
                add(
                    GardenEvent.PlotHarvested(
                        plotIndex = idx,
                        plantType = PlantType.CARROT,
                        rewardCoins = 10,
                        isFirstDiscovery = false,
                        isGolden = false,
                    ),
                )
            }
            add(
                GardenEvent.PlotHarvested(
                    plotIndex = 8,
                    plantType = PlantType.SUNFLOWER,
                    rewardCoins = 60,
                    isFirstDiscovery = true,
                    isGolden = true,
                ),
            )
            add(GardenEvent.HarvestAllTriggered(count = 9, totalCoins = 140, goldenCount = 1))
        }
        batch.accumulate(goldenBatch)
        assertEquals(36, batch.maxVibrateMs)
        assertEquals(0.35f, batch.maxTrauma, 0.0001f)

        // Cooldown gate fires once, blocks within 50ms, then allows after 50ms
        assertTrue(gate.tryAcquire(batch.maxVibrateMs, nowMs = 1_000L))
        assertFalse(gate.tryAcquire(batch.maxVibrateMs, nowMs = 1_016L))
        assertFalse(gate.tryAcquire(batch.maxVibrateMs, nowMs = 1_049L))
        assertTrue(gate.tryAcquire(batch.maxVibrateMs, nowMs = 1_050L))
    }

    @Test
    fun waterAllBatchCoalescesIntoSingle24msHapticAndZeroTrauma() {
        val batch = EventFeedbackBatch()
        val waterEvents = buildList<GardenEvent> {
            repeat(9) { idx ->
                add(GardenEvent.PlotWatered(plotIndex = idx, plantType = PlantType.CARROT))
            }
            add(GardenEvent.WaterAllTriggered(wateredPlotIndices = (0..8).toList()))
        }
        batch.accumulate(waterEvents)
        assertEquals(24, batch.maxVibrateMs)
        assertEquals(0f, batch.maxTrauma, 0f)
    }
}
