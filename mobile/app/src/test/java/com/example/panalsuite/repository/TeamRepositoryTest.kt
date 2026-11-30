package com.example.panalsuite.repository

import com.example.panalsuite.model.RolePermissions
import com.example.panalsuite.util.commonUser
import com.example.panalsuite.util.supervisorUser
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class TeamRepositoryTest {

    @Before
    @After
    fun reset() {
        TeamRepository.restore(emptyList())
        RolePermissions.restore(emptyMap())
    }

    @Test
    fun `createTeam trims the name, removes duplicated members and increments ids`() {
        val first = TeamRepository.createTeam(supervisorUser, "  Soporte ", listOf(1, 1, 2))
        val second = TeamRepository.createTeam(supervisorUser, "Redes", emptyList())

        assertNotNull(first)
        assertEquals("Soporte", first!!.name)
        assertEquals(listOf(1L, 2L), first.memberIds)
        assertEquals(first.idTeam + 1, second!!.idTeam)
    }

    @Test
    fun `createTeam requires the ManageTeams permission`() {
        assertNull(TeamRepository.createTeam(commonUser, "Soporte", emptyList()))
        assertTrue(TeamRepository.snapshot().isEmpty())
    }

    @Test
    fun `createTeam rejects blank and duplicated names ignoring case`() {
        TeamRepository.createTeam(supervisorUser, "Soporte", emptyList())

        assertNull(TeamRepository.createTeam(supervisorUser, "   ", emptyList()))
        assertNull(TeamRepository.createTeam(supervisorUser, "SOPORTE", emptyList()))
        assertEquals(1, TeamRepository.snapshot().size)
    }

    @Test
    fun `importTeam does not check permissions but still validates the name`() {
        assertNotNull(TeamRepository.importTeam(" Team 1 ", listOf(4, 4, 5)))
        assertNull(TeamRepository.importTeam("team 1", emptyList()))
        assertNull(TeamRepository.importTeam("", emptyList()))
        assertEquals(listOf(4L, 5L), TeamRepository.getTeams().single().memberIds)
    }

    @Test
    fun `updateTeam changes name and members`() {
        val team = TeamRepository.createTeam(supervisorUser, "Soporte", listOf(1))!!

        assertTrue(TeamRepository.updateTeam(supervisorUser, team.idTeam, " Mesa de ayuda ", listOf(2, 2, 3)))

        val updated = TeamRepository.getTeam(team.idTeam)!!
        assertEquals("Mesa de ayuda", updated.name)
        assertEquals(listOf(2L, 3L), updated.memberIds)
    }

    @Test
    fun `updateTeam allows keeping its own name`() {
        val team = TeamRepository.createTeam(supervisorUser, "Soporte", listOf(1))!!
        assertTrue(TeamRepository.updateTeam(supervisorUser, team.idTeam, "soporte", listOf(5)))
    }

    @Test
    fun `updateTeam fails without permission, unknown id, blank or taken name`() {
        val a = TeamRepository.createTeam(supervisorUser, "Soporte", emptyList())!!
        TeamRepository.createTeam(supervisorUser, "Redes", emptyList())

        assertFalse(TeamRepository.updateTeam(commonUser, a.idTeam, "X", emptyList()))
        assertFalse(TeamRepository.updateTeam(supervisorUser, 999, "X", emptyList()))
        assertFalse(TeamRepository.updateTeam(supervisorUser, a.idTeam, " ", emptyList()))
        assertFalse(TeamRepository.updateTeam(supervisorUser, a.idTeam, "redes", emptyList()))
        assertEquals("Soporte", TeamRepository.getTeam(a.idTeam)!!.name)
    }

    @Test
    fun `deleteTeam removes the team only for allowed users`() {
        val team = TeamRepository.createTeam(supervisorUser, "Soporte", emptyList())!!

        assertFalse(TeamRepository.deleteTeam(commonUser, team.idTeam))
        assertFalse(TeamRepository.deleteTeam(supervisorUser, 999))
        assertTrue(TeamRepository.deleteTeam(supervisorUser, team.idTeam))
        assertNull(TeamRepository.getTeam(team.idTeam))
    }

    @Test
    fun `getTeams is sorted by name ignoring case`() {
        TeamRepository.createTeam(supervisorUser, "beta", emptyList())
        TeamRepository.createTeam(supervisorUser, "Alfa", emptyList())
        TeamRepository.createTeam(supervisorUser, "Gamma", emptyList())

        assertEquals(listOf("Alfa", "beta", "Gamma"), TeamRepository.getTeams().map { it.name })
    }

    @Test
    fun `restore replaces the teams and continues the id sequence`() {
        TeamRepository.restore(listOf(com.example.panalsuite.model.Team(7, "Guardado", listOf(1))))

        val next = TeamRepository.createTeam(supervisorUser, "Nuevo", emptyList())!!

        assertEquals(8L, next.idTeam)
        assertEquals(2, TeamRepository.snapshot().size)
    }
}
