package com.example.panalsuite.util

import com.example.panalsuite.model.Role
import com.example.panalsuite.model.User
import com.example.panalsuite.remote.dto.BranchDto
import com.example.panalsuite.remote.dto.TicketDto
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response

// Usuarios de prueba, uno por rol
fun testUser(id: Long, role: Role, active: Boolean = true) = User(
    idUser = id,
    name = "Nombre$id",
    lastName = "Apellido$id",
    email = "u$id@test.cl",
    password = "",
    role = role,
    active = active
)

val commonUser = testUser(1, Role.CommonUser)
val otherCommonUser = testUser(2, Role.CommonUser)
val operatorUser = testUser(10, Role.Operator)
val supervisorUser = testUser(20, Role.Supervisor)
val managementUser = testUser(40, Role.Management)
val adminUser = testUser(30, Role.Administrator)

// Error HTTP como lo lanza Retrofit
fun httpError(code: Int, body: String = ""): HttpException =
    HttpException(Response.error<Any>(code, body.toResponseBody("application/json".toMediaType())))

fun ticketDto(
    id: Long = 1,
    idUser: Long = 1,
    title: String = "Impresora",
    status: String? = "New",
    priority: String? = "Low",
    pinned: Boolean = false
) = TicketDto(
    idTicket = id,
    idUser = idUser,
    title = title,
    description = "No imprime",
    category = "Hardware",
    type = null,
    priority = priority,
    impact = null,
    status = status,
    createdAt = "2026-11-26T15:04:05",
    lastUpdate = "2026-11-26T16:00:00",
    branch = BranchDto(1, "Centro"),
    team = null,
    peopleInCharge = null,
    pinned = pinned,
    commentary = null,
    developmentHistory = null,
    evidences = null
)
