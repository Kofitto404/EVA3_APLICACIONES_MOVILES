package com.example.panalsuite.repository

import com.example.panalsuite.util.adminUser
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockkObject
import io.mockk.unmockkAll
import io.mockk.verify
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class SessionTest {

    @Before
    fun setUp() {
        mockkObject(Persistence)
        every { Persistence.saveSession(any()) } just Runs
    }

    @After
    fun tearDown() {
        Session.currentUser = null
        unmockkAll()
    }

    @Test
    fun `setting the user stores the session with its id`() {
        Session.currentUser = adminUser

        assertEquals(adminUser, Session.currentUser)
        verify { Persistence.saveSession(adminUser.idUser) }
    }

    @Test
    fun `clearing the user stores an empty session`() {
        Session.currentUser = adminUser
        Session.currentUser = null

        assertNull(Session.currentUser)
        verify { Persistence.saveSession(null) }
    }
}
