package com.example.panalsuite.repository

import android.content.Context
import com.example.panalsuite.model.Commentary
import com.example.panalsuite.model.DevelopmentHistory
import com.example.panalsuite.model.Evidences
import com.example.panalsuite.model.Location
import com.example.panalsuite.model.Permissions
import com.example.panalsuite.model.Role
import com.example.panalsuite.model.RolePermissions
import com.example.panalsuite.model.Team
import com.example.panalsuite.model.Ticket
import com.example.panalsuite.model.TicketStatus
import com.example.panalsuite.model.Urgency
import com.example.panalsuite.util.adminUser
import com.example.panalsuite.util.commonUser
import com.example.panalsuite.util.operatorUser
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.time.LocalDateTime

// Usa una carpeta temporal como filesDir y archivos JSON reales (org.json real, ver build.gradle.kts).
class PersistenceTest {

    companion object {
        private val base: File = Files.createTempDirectory("panalsuite-test").toFile()
        private val dataDir = File(base, "panalsuite")
        private val context: Context = mockk<Context>(relaxed = true).also {
            every { it.applicationContext } returns it
            every { it.filesDir } returns base
        }
    }

    private val users = listOf(
        adminUser.copy(password = "a1"),
        operatorUser.copy(password = "o1"),
        commonUser.copy(password = "c1", active = false)
    )

    @Before
    fun setUp() {
        Persistence.init(context)
        dataDir.listFiles()?.forEach { it.delete() }
        resetRepositories()
    }

    @After
    fun tearDown() {
        Session.currentUser = null
        DemoData.loaded = false
        dataDir.listFiles()?.forEach { it.delete() }
        resetRepositories()
    }

    private fun resetRepositories() {
        UserRepository.replaceAll(users)
        TicketRepository.restore(emptyList())
        TeamRepository.restore(emptyList())
        RolePermissions.restore(emptyMap())
        ParametersRepository.restore(listOf("Hardware", "Software"), listOf(Location(1, "Centro")))
    }

    private fun sampleTicket(): Ticket {
        val date = LocalDateTime.of(2026, 11, 1, 10, 30)
        return Ticket(
            idTicket = 5, idUser = 1, title = "Impresora", description = "No imprime",
            category = "Hardware", type = "Incident", priority = Urgency.High, impact = "Alto",
            status = TicketStatus.InProgress, createdAt = date, lastUpdate = date.plusHours(2),
            branch = Location(1, "Centro"), team = "Soporte", peopleInCharge = 10,
            commentary = mutableListOf(Commentary(3, 5, 10, "Revisando", date.plusHours(1))),
            developmentHistory = mutableListOf(DevelopmentHistory(4, "Status", "Pending", "In Progress", 10, date.plusHours(1))),
            evidences = mutableListOf(
                Evidences(1, 5, 1, "http://x/foto.png", "Foto", date),
                Evidences(2, 5, 1, "http://x/otra.png", null, date)
            ),
            pinned = true
        )
    }

    // ---------- sesion y metadatos ----------

    @Test
    fun `the saved session is restored when the user exists and is active`() {
        Persistence.saveSession(30)

        Persistence.restoreAll(context)

        assertEquals(30L, Session.currentUser?.idUser)
    }

    @Test
    fun `the saved session is not restored for an inactive user`() {
        Persistence.saveSession(1)

        Persistence.restoreAll(context)

        assertNull(Session.currentUser)
    }

    @Test
    fun `an empty session leaves the current user untouched`() {
        Persistence.saveSession(null)

        Persistence.restoreAll(context)

        assertNull(Session.currentUser)
    }

    @Test
    fun `the demo loaded flag is saved and restored`() {
        Persistence.saveDemoLoaded(true)
        Persistence.restoreAll(context)
        assertTrue(DemoData.loaded)

        Persistence.saveDemoLoaded(false)
        Persistence.restoreAll(context)
        assertFalse(DemoData.loaded)
    }

    // ---------- lectura de archivos ----------

    @Test
    fun `loadUsers returns null when there is no file or it is corrupt`() {
        assertNull(Persistence.loadUsers())

        File(dataDir, "users.json").writeText("esto no es json")
        assertNull(Persistence.loadUsers())
    }

    @Test
    fun `loadUsers reads the saved users`() {
        File(dataDir, "users.json").writeText(
            """[{"idUser":8,"name":"Eva","lastName":"Rojas","email":"e@x.cl","password":"p","role":"Supervisor","active":true}]"""
        )

        val loaded = Persistence.loadUsers()!!

        assertEquals(8L, loaded.single().idUser)
        assertEquals(Role.Supervisor, loaded.single().role)
    }

    @Test
    fun `restoreAll reads tickets, teams, parameters and permissions from the files`() {
        File(dataDir, "tickets.json").writeText(
            """[{"idTicket":5,"idUser":1,"title":"Impresora","description":"No imprime","category":"Hardware","type":"Incident",
            "priority":"High","impact":"Alto","status":"InProgress","createdAt":"2026-11-01T10:30","lastUpdate":"2026-11-01T12:30",
            "branchId":1,"branchName":"Centro","pinned":true,"team":"Soporte","peopleInCharge":10,
            "commentary":[{"id":3,"idTicket":5,"idUser":10,"text":"Revisando","date":"2026-11-01T11:30"}],
            "history":[{"id":4,"field":"Status","prev":"Pending","new":"In Progress","idUser":10,"date":"2026-11-01T11:30"}],
            "evidences":[{"id":1,"idTicket":5,"idUser":1,"url":"http://x/foto.png","description":"Foto","date":"2026-11-01T10:30"},
                         {"id":2,"idTicket":5,"idUser":1,"url":"http://x/otra.png","date":"2026-11-01T10:30"}]}]"""
        )
        File(dataDir, "teams.json").writeText("""[{"idTeam":2,"name":"Soporte","memberIds":[10,11]}]""")
        File(dataDir, "parameters.json").writeText(
            """{"categories":["Redes","Otros"],"locations":[{"id":4,"name":"Sur"}]}"""
        )
        File(dataDir, "permissions.json").writeText("""{"CommonUser":["OpenTicket"]}""")

        Persistence.restoreAll(context)

        assertEquals(sampleTicket(), TicketRepository.snapshot().single())
        assertEquals(Team(2, "Soporte", listOf(10, 11)), TeamRepository.snapshot().single())
        assertEquals(listOf("Redes", "Otros"), ParametersRepository.getCategories())
        assertEquals(listOf(Location(4, "Sur")), ParametersRepository.getLocations())
        assertEquals(setOf(Permissions.OpenTicket), RolePermissions.of(Role.CommonUser))
    }

    @Test
    fun `corrupt files are ignored and the current data is kept`() {
        TicketRepository.restore(listOf(sampleTicket()))
        TeamRepository.restore(listOf(Team(1, "Actual", emptyList())))
        File(dataDir, "tickets.json").writeText("{")
        File(dataDir, "teams.json").writeText("[ {")
        File(dataDir, "parameters.json").writeText("no")
        File(dataDir, "permissions.json").writeText("[")

        Persistence.restoreAll(context)

        assertEquals(1, TicketRepository.snapshot().size)
        assertEquals("Actual", TeamRepository.snapshot().single().name)
        assertEquals(listOf("Hardware", "Software"), ParametersRepository.getCategories())
        assertEquals(Role.CommonUser.defaultPermits, RolePermissions.of(Role.CommonUser))
    }

    // ---------- guardado automatico ----------

    @Test
    fun `startAutoSave writes every file and restoreAll brings the same data back`() {
        val ticket = sampleTicket()
        TicketRepository.restore(listOf(ticket))
        TeamRepository.restore(listOf(Team(2, "Soporte", listOf(10, 11))))
        RolePermissions.restore(mapOf(Role.CommonUser to setOf(Permissions.OpenTicket)))

        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            Persistence.startAutoSave(scope, context)
            val files = listOf("tickets.json", "teams.json", "users.json", "parameters.json", "permissions.json")
            waitUntil { files.all { File(dataDir, it).exists() } }
            assertTrue(files.all { File(dataDir, it).exists() })
        } finally {
            scope.cancel()
        }

        TicketRepository.restore(emptyList())
        TeamRepository.restore(emptyList())
        RolePermissions.restore(emptyMap())
        ParametersRepository.restore(listOf("Otra"), listOf(Location(9, "Otra")))

        Persistence.restoreAll(context)

        assertEquals(ticket, TicketRepository.snapshot().single())
        assertEquals(Team(2, "Soporte", listOf(10, 11)), TeamRepository.snapshot().single())
        assertEquals(listOf("Hardware", "Software"), ParametersRepository.getCategories())
        assertEquals(listOf(Location(1, "Centro")), ParametersRepository.getLocations())
        assertEquals(setOf(Permissions.OpenTicket), RolePermissions.of(Role.CommonUser))
        assertNotNull(Persistence.loadUsers())
        assertEquals(users, Persistence.loadUsers())
    }

    private fun waitUntil(timeoutMs: Long = 5_000, condition: () -> Boolean) {
        val end = System.currentTimeMillis() + timeoutMs
        while (!condition() && System.currentTimeMillis() < end) Thread.sleep(50)
    }
}
