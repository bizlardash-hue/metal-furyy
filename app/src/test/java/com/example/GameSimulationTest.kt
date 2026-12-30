package com.example

import com.example.game.engine.GameSimulation
import com.example.game.model.GamePhase
import com.example.game.model.InputState
import com.example.game.model.WeaponType
import com.example.game.model.WorldConstants.GROUND_Y
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameSimulationTest {

  @Test
  fun playerMovesAndJumpsWithGravity() {
    val sim = GameSimulation()
    val startX = sim.player.x
    val startY = sim.player.y

    // Run right and jump
    sim.step(0.016f, InputState(moveX = 1f, jumpHeld = true))
    assertTrue("Player should move right", sim.player.x > startX)
    assertTrue("Player should be airborne after jump", sim.player.y < startY || sim.player.vy < 0f)

    // Step forward until landed back on ground
    repeat(80) {
      sim.step(0.016f, InputState(moveX = 0f, jumpHeld = false))
    }
    assertTrue("Player should land back on ground", sim.player.onGround)
    assertEquals(GROUND_Y - sim.player.height, sim.player.y, 0.5f)
  }

  @Test
  fun shootingCrateDropsWeaponPickupAndEquipsHeavyMg() {
    val sim = GameSimulation()
    val firstCrate = sim.crates.first()
    val initialScore = sim.score

    // Position player facing the first crate and fire
    sim.player.x = firstCrate.x - 40f
    sim.player.y = GROUND_Y - sim.player.height
    sim.player.facingRight = true

    repeat(40) {
      sim.step(0.016f, InputState(fireHeld = true))
    }

    assertTrue("First crate should be destroyed", firstCrate.hp <= 0)
    assertTrue("Score should increase on crate destruction", sim.score > initialScore)
    assertTrue("Pickup should spawn from crate", sim.pickups.isNotEmpty())

    // Walk into pickup
    repeat(60) {
      sim.step(0.016f, InputState(moveX = 1f))
    }
    assertEquals(WeaponType.HEAVY_MG, sim.player.weapon)
    assertTrue(sim.player.ammo > 0)
  }

  @Test
  fun playerBoardsAndEjectsFromSv01Tank() {
    val sim = GameSimulation()
    val tank = sim.tank
    assertNotNull("Mission 1 should provide an SV-01 Tank", tank)
    tank!!

    // Move player directly onto parked tank
    sim.player.x = tank.x
    sim.player.y = tank.y
    sim.step(0.016f, InputState())

    assertTrue("Player should board tank on overlap", tank.occupied)
    assertTrue(sim.toHudSnapshot().inTank)

    // Eject from tank
    sim.step(0.016f, InputState(ejectPressed = true))
    assertFalse("Tank should be unoccupied after eject", tank.occupied)
    assertFalse(sim.toHudSnapshot().inTank)
  }

  @Test
  fun grenadeExplosionDamagesNearbyEnemies() {
    val sim = GameSimulation()
    val target = sim.enemies.first { !it.type.isBoss }
    target.spawned = true
    val startHp = target.hp

    sim.player.x = target.x - 36f
    sim.player.y = GROUND_Y - sim.player.height
    sim.player.facingRight = true

    val startGrenades = sim.player.grenades
    sim.step(0.016f, InputState(grenadePressed = true))
    assertEquals(startGrenades - 1, sim.player.grenades)

    repeat(100) {
      sim.step(0.016f, InputState())
    }
    assertTrue("Enemy should take damage or die from grenade blast", target.hp < startHp || !target.active)
  }

  @Test
  fun defeatingBossMarksMissionClearedAndCompletesStage() {
    var cleared = 0
    val spoken = mutableListOf<com.example.game.audio.VoiceCue>()
    val sim = GameSimulation(
      onVoice = { spoken.add(it) },
      onMissionUnlocked = { cleared = it },
    )
    val boss = sim.enemies.first { it.type.isBoss }
    boss.spawned = true
    boss.hp = 1

    sim.player.x = boss.x - 60f
    sim.player.y = boss.y + 8f
    sim.player.facingRight = true

    // Crossing bossTriggerX triggers BOSS_WARNING first, then resumes PLAYING after 1.9s
    sim.step(0.016f, InputState())
    assertEquals(GamePhase.BOSS_WARNING, sim.phase)

    repeat(150) {
      sim.step(0.016f, InputState(fireHeld = true))
    }

    assertFalse("Boss should be defeated", boss.active)
    assertEquals(GamePhase.MISSION_COMPLETE, sim.phase)
    assertEquals(1, cleared)
    assertTrue(spoken.contains(com.example.game.audio.VoiceCue.BOSS_WARNING))
    assertTrue(spoken.contains(com.example.game.audio.VoiceCue.MISSION_COMPLETE))
  }

  @Test
  fun horrorMission4TriggersHorrorAudioAndVoiceCue() {
    val sfxPlayed = mutableListOf<com.example.game.audio.GameSfx>()
    val spoken = mutableListOf<com.example.game.audio.VoiceCue>()
    val sim = GameSimulation(
      onSfx = { sfxPlayed.add(it) },
      onVoice = { spoken.add(it) },
    )
    sim.startMission(4, keepScore = false)

    assertTrue(sim.missionConfig.isHorror)
    assertEquals("CURSED BAYOU", sim.missionConfig.title)
    assertTrue(sfxPlayed.contains(com.example.game.audio.GameSfx.HORROR_STINGER))
    assertTrue(spoken.contains(com.example.game.audio.VoiceCue.MISSION_4))
  }

  @Test
  fun defeatingFinalMission6BossTriggersVictory() {
    val spoken = mutableListOf<com.example.game.audio.VoiceCue>()
    val sim = GameSimulation(onVoice = { spoken.add(it) })
    sim.startMission(6, keepScore = true)
    val boss = sim.enemies.first { it.type.isBoss }
    boss.spawned = true
    boss.hp = 1

    sim.player.x = boss.x - 50f
    sim.player.y = boss.y + 16f
    sim.player.facingRight = true

    repeat(160) {
      sim.step(0.016f, InputState(fireHeld = true))
    }

    assertEquals(GamePhase.VICTORY, sim.phase)
    assertTrue(spoken.contains(com.example.game.audio.VoiceCue.VICTORY))
  }
}
