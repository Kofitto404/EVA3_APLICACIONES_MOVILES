package com.example.panalsuite.model

import com.example.panalsuite.util.adminUser
import com.example.panalsuite.util.commonUser
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class RolePermissionsTest {

    @Before
    @After
    fun reset() = RolePermissions.restore(emptyMap())

    @Test
    fun `roles are cumulative`() {
        assertTrue(Role.CommonUser.defaultPermits.all { it in Role.Operator.defaultPermits })
        assertTrue(Role.Operator.defaultPermits.all { it in Role.Supervisor.defaultPermits })
        assertTrue(Permissions.Reassign in Role.Supervisor.defaultPermits)
        assertFalse(Permissions.Reassign in Role.Operator.defaultPermits)
    }

    @Test
    fun `of returns the defaults when there is no override`() {
        assertEquals(Role.Operator.defaultPermits, RolePermissions.of(Role.Operator))
        assertFalse(RolePermissions.isCustomized(Role.Operator))
    }

    @Test
    fun `an administrator can customize permissions of another role`() {
        val custom = setOf(Permissions.OpenTicket)

        assertTrue(RolePermissions.update(adminUser, Role.CommonUser, custom))

        assertEquals(custom, RolePermissions.of(Role.CommonUser))
        assertTrue(RolePermissions.isCustomized(Role.CommonUser))
    }

    @Test
    fun `a user without ManagePermissions cannot change or reset permissions`() {
        assertFalse(RolePermissions.update(commonUser, Role.CommonUser, setOf(Permissions.ManageUsers)))
        assertFalse(RolePermissions.reset(commonUser, Role.CommonUser))
        assertEquals(Role.CommonUser.defaultPermits, RolePermissions.of(Role.CommonUser))
    }

    @Test
    fun `administrator always keeps its locked permissions`() {
        RolePermissions.update(adminUser, Role.Administrator, emptySet())

        assertTrue(RolePermissions.lockedForAdministrator.all { it in RolePermissions.of(Role.Administrator) })
        assertTrue(RolePermissions.isLocked(Role.Administrator, Permissions.ManageUsers))
        assertFalse(RolePermissions.isLocked(Role.Operator, Permissions.ManageUsers))
    }

    @Test
    fun `setting the defaults again removes the override`() {
        RolePermissions.update(adminUser, Role.Operator, setOf(Permissions.OpenTicket))
        RolePermissions.update(adminUser, Role.Operator, Role.Operator.defaultPermits)
        assertFalse(RolePermissions.isCustomized(Role.Operator))
    }

    @Test
    fun `reset restores the default permissions`() {
        RolePermissions.update(adminUser, Role.Operator, setOf(Permissions.OpenTicket))

        assertTrue(RolePermissions.reset(adminUser, Role.Operator))

        assertEquals(Role.Operator.defaultPermits, RolePermissions.of(Role.Operator))
    }

    @Test
    fun `permits of a role reflects the overrides`() {
        RolePermissions.update(adminUser, Role.CommonUser, setOf(Permissions.ViewHistory))
        assertEquals(setOf(Permissions.ViewHistory), Role.CommonUser.permits)
    }
}
