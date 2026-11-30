package com.example.panalsuite.repository

import android.content.Context
import com.example.panalsuite.model.Location
import com.example.panalsuite.model.Role
import com.example.panalsuite.model.RolePermissions
import com.example.panalsuite.model.TicketStatus
import com.example.panalsuite.model.Urgency
import com.example.panalsuite.util.adminUser
import com.example.panalsuite.util.commonUser
import com.example.panalsuite.util.operatorUser
import com.example.panalsuite.util.testUser
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkAll
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.IOException
import java.time.LocalDateTime

// Usuarios locales (cache de users-service). El Context se mockea; los usuarios se cargan con replaceAll.
class UserRepositoryTest {

    private val context = mockk<Context>(relaxed = true)
    private val repository = UserRepository(context)

    // Usuarios con clave para poder probar authenticate
    private val admin = adminUser.copy(password = "admin1")
    private val operator = operatorUser.copy(password = "oper1")
    private val common = commonUser.copy(password = "user1")

    @Before
    fun setUp() {
        RolePermissions.restore(emptyMap())
        TicketRepository.restore(emptyList())
        UserRepository.replaceAll(listOf(admin, operator, common))
    }

    @After
    fun tearDown() {
        unmockkAll()
        TicketRepository.restore(emptyList())
        UserRepository.replaceAll(emptyList())
    }

    // ---------- consultas ----------

    @Test
    fun `getUsers returns the stored users and nextUserId follows the highest id`() {
        assertEquals(listOf(30L, 10L, 1L), repository.getUsers().map { it.idUser })
        assertEquals(31L, repository.nextUserId())
    }

    @Test
    fun `getActiveOperators only returns active operators`() {
        UserRepository.replaceAll(listOf(admin, operator, testUser(11, Role.Operator, active = false), common))

        assertEquals(listOf(10L), repository.getActiveOperators().map { it.idUser })
    }

    @Test
    fun `authenticate accepts the email ignoring case and spaces, or the user id`() {
        assertEquals(10L, repository.authenticate("  U10@TEST.CL ", "oper1")?.idUser)
        assertEquals(10L, repository.authenticate("10", "oper1")?.idUser)
    }

    @Test
    fun `authenticate rejects wrong password, unknown user and inactive user`() {
        UserRepository.replaceAll(listOf(admin, operator.copy(active = false)))

        assertNull(repository.authenticate("u30@test.cl", "mala"))
        assertNull(repository.authenticate("nadie@test.cl", "admin1"))
        assertNull(repository.authenticate("u10@test.cl", "oper1"))
    }

    // ---------- crear ----------

    @Test
    fun `createUser adds an active user with trimmed data and the next id`() {
        val error = repository.createUser(admin, " Ana ", " Soto ", " ana@x.cl ", "clave", Role.Supervisor)

        assertNull(error)
        val created = repository.getUsers().last()
        assertEquals(31L, created.idUser)
        assertEquals("Ana", created.name)
        assertEquals("Soto", created.lastName)
        assertEquals("ana@x.cl", created.email)
        assertEquals(Role.Supervisor, created.role)
        assertTrue(created.active)
        assertEquals(32L, repository.nextUserId())
    }

    @Test
    fun `createUser generates an email from the id when it is blank`() {
        repository.createUser(admin, "Ana", "Soto", "  ", "clave", Role.CommonUser)

        assertEquals("31@gmail.com", repository.getUsers().last().email)
    }

    @Test
    fun `createUser validates permission, required fields and duplicated email`() {
        assertEquals(UserError.NotAllowed, repository.createUser(common, "A", "B", "a@b.cl", "1", Role.CommonUser))
        assertEquals(UserError.MissingFields, repository.createUser(admin, " ", "B", "a@b.cl", "1", Role.CommonUser))
        assertEquals(UserError.MissingFields, repository.createUser(admin, "A", " ", "a@b.cl", "1", Role.CommonUser))
        assertEquals(UserError.MissingFields, repository.createUser(admin, "A", "B", "a@b.cl", "", Role.CommonUser))
        assertEquals(UserError.EmailTaken, repository.createUser(admin, "A", "B", "U1@test.cl", "1", Role.CommonUser))
        assertEquals(3, repository.getUsers().size)
    }

    // ---------- actualizar ----------

    @Test
    fun `updateUser changes the data of another user`() {
        val error = repository.updateUser(admin, 1, " Luz ", " Vega ", " luz@x.cl ", "nueva", Role.Operator, true)

        assertNull(error)
        val updated = repository.getUsers().first { it.idUser == 1L }
        assertEquals("Luz", updated.name)
        assertEquals("luz@x.cl", updated.email)
        assertEquals(Role.Operator, updated.role)
        assertEquals("nueva", updated.password)
    }

    @Test
    fun `updateUser keeps the previous email when the new one is blank`() {
        repository.updateUser(admin, 1, "Luz", "Vega", " ", "x", Role.CommonUser, true)

        assertEquals("u1@test.cl", repository.getUsers().first { it.idUser == 1L }.email)
    }

    @Test
    fun `updateUser validates permission, fields, unknown user and duplicated email`() {
        assertEquals(UserError.NotAllowed, repository.updateUser(common, 1, "A", "B", "a@b.cl", "1", Role.CommonUser, true))
        assertEquals(UserError.MissingFields, repository.updateUser(admin, 1, "", "B", "a@b.cl", "1", Role.CommonUser, true))
        assertEquals(UserError.NotFound, repository.updateUser(admin, 99, "A", "B", "a@b.cl", "1", Role.CommonUser, true))
        assertEquals(UserError.EmailTaken, repository.updateUser(admin, 1, "A", "B", "u10@test.cl", "1", Role.CommonUser, true))
    }

    @Test
    fun `updateUser does not let the actor change their own role or deactivate themselves`() {
        assertEquals(
            UserError.CannotModifySelf,
            repository.updateUser(admin, 30, "A", "B", "u30@test.cl", "1", Role.Operator, true)
        )
        assertEquals(
            UserError.CannotModifySelf,
            repository.updateUser(admin, 30, "A", "B", "u30@test.cl", "1", Role.Administrator, false)
        )
        assertNull(repository.updateUser(admin, 30, "Nuevo", "B", "u30@test.cl", "1", Role.Administrator, true))
    }

    @Test
    fun `updateUser protects the last active administrator`() {
        val lastAdmin = testUser(31, Role.Administrator)
        UserRepository.replaceAll(listOf(lastAdmin, operator))

        assertEquals(
            UserError.LastAdministrator,
            repository.updateUser(admin, 31, "A", "B", "u31@test.cl", "1", Role.Operator, true)
        )
        assertEquals(
            UserError.LastAdministrator,
            repository.updateUser(admin, 31, "A", "B", "u31@test.cl", "1", Role.Administrator, false)
        )
    }

    @Test
    fun `updateUser releases the tickets when an operator stops being an active operator`() {
        val ticket = assignedTicket(operator.idUser)

        val error = repository.updateUser(admin, 10, "Nombre10", "Apellido10", "u10@test.cl", "x", Role.Operator, false)

        assertNull(error)
        val after = TicketRepository.snapshot().single { it.idTicket == ticket }
        assertNull(after.peopleInCharge)
        assertEquals("Unassigned", after.developmentHistory.last().newValue)
    }

    @Test
    fun `updateUser keeps the tickets when the operator stays active`() {
        val ticket = assignedTicket(operator.idUser)

        repository.updateUser(admin, 10, "Otro", "Nombre", "u10@test.cl", "x", Role.Operator, true)

        assertEquals(operator.idUser, TicketRepository.snapshot().single { it.idTicket == ticket }.peopleInCharge)
    }

    @Test
    fun `updateUser refreshes the session when it edits the logged in user`() {
        mockkObject(Persistence)
        every { Persistence.saveSession(any()) } returns Unit
        Session.currentUser = common

        repository.updateUser(admin, 1, "Luz", "Vega", "u1@test.cl", "x", Role.CommonUser, true)

        assertEquals("Luz", Session.currentUser!!.name)
        Session.currentUser = null
    }

    // ---------- eliminar ----------

    @Test
    fun `deleteUser removes the user and releases their tickets`() {
        val ticket = assignedTicket(operator.idUser)

        assertNull(repository.deleteUser(admin, 10))

        assertEquals(listOf(30L, 1L), repository.getUsers().map { it.idUser })
        assertNull(TicketRepository.snapshot().single { it.idTicket == ticket }.peopleInCharge)
    }

    @Test
    fun `deleteUser validates permission, unknown user, itself and the last administrator`() {
        assertEquals(UserError.NotAllowed, repository.deleteUser(common, 10))
        assertEquals(UserError.NotFound, repository.deleteUser(admin, 99))
        assertEquals(UserError.CannotModifySelf, repository.deleteUser(admin, 30))

        val lastAdmin = testUser(31, Role.Administrator)
        UserRepository.replaceAll(listOf(lastAdmin, operator))
        assertEquals(UserError.LastAdministrator, repository.deleteUser(admin, 31))
    }

    // ---------- carga inicial (assets / Persistence) ----------

    @Test
    fun `users are loaded from assets users json the first time`() {
        forceReload()
        mockkObject(Persistence)
        every { Persistence.loadUsers() } returns null
        every { context.assets.open("users.json") } returns ByteArrayInputStream(
            """[{"idUser":5,"name":"Eva","lastName":"Rojas","email":"eva@x.cl","password":"p","role":"Operator","active":true}]"""
                .toByteArray()
        )

        val users = repository.getUsers()

        assertEquals(listOf(5L), users.map { it.idUser })
        assertEquals(Role.Operator, users.single().role)
        assertEquals(6L, repository.nextUserId())
        assertNull(repository.lastError)
    }

    @Test
    fun `an invalid user in users json is skipped and reported in lastError`() {
        forceReload()
        mockkObject(Persistence)
        every { Persistence.loadUsers() } returns null
        every { context.assets.open("users.json") } returns ByteArrayInputStream(
            """[{"idUser":5,"name":"Eva","lastName":"Rojas","email":"eva@x.cl","password":"p","role":"Operator","active":true},
                {"idUser":6,"name":"Sin apellido"}]""".toByteArray()
        )

        val users = repository.getUsers()

        assertEquals(listOf(5L), users.map { it.idUser })
        assertNotNull(repository.lastError)
        assertTrue(repository.lastError!!.contains("Usuario #1"))
    }

    @Test
    fun `a missing users json is reported in lastError`() {
        forceReload()
        mockkObject(Persistence)
        every { Persistence.loadUsers() } returns null
        every { context.assets.open("users.json") } throws IOException("no existe")

        assertTrue(repository.getUsers().isEmpty())
        assertTrue(repository.lastError!!.contains("users.json"))
    }

    @Test
    fun `saved users win over the assets file`() {
        forceReload()
        mockkObject(Persistence)
        every { Persistence.loadUsers() } returns listOf(admin)

        assertEquals(listOf(30L), repository.getUsers().map { it.idUser })
        assertEquals(31L, repository.nextUserId())
    }

    // ---------- helpers ----------

    // Crea un ticket asignado al operator y devuelve su id
    private fun assignedTicket(operatorId: Long): Long =
        TicketRepository.importTicket(
            idUser = 1,
            title = "Falla",
            category = "Hardware",
            priority = Urgency.Low,
            branch = Location(1, "Centro"),
            description = "No enciende",
            status = TicketStatus.InProgress,
            createdAt = LocalDateTime.of(2026, 11, 1, 10, 0),
            lastUpdate = LocalDateTime.of(2026, 11, 1, 11, 0),
            peopleInCharge = operatorId,
            comments = emptyList()
        ).idTicket

    // Deja el repositorio como si fuera la primera vez que se abre la app (loaded = false)
    private fun forceReload() {
        UserRepository.replaceAll(emptyList())
        val field = UserRepository::class.java.getDeclaredField("loaded")
        field.isAccessible = true
        field.setBoolean(null, false)
    }
}
