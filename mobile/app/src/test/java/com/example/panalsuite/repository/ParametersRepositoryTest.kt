package com.example.panalsuite.repository

import com.example.panalsuite.model.Location
import com.example.panalsuite.model.RolePermissions
import com.example.panalsuite.util.adminUser
import com.example.panalsuite.util.commonUser
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class ParametersRepositoryTest {

    @Before
    fun setUp() {
        RolePermissions.restore(emptyMap())
        ParametersRepository.restore(
            listOf("Hardware", "Software", "Network"),
            listOf(Location(1, "Centro"), Location(2, "Norte"))
        )
    }

    @After
    fun tearDown() = RolePermissions.restore(emptyMap())

    // ---------- categorias ----------

    @Test
    fun `restore ignores empty lists and keeps the current data`() {
        ParametersRepository.restore(emptyList(), emptyList())

        assertEquals(listOf("Hardware", "Software", "Network"), ParametersRepository.getCategories())
        assertEquals(2, ParametersRepository.getLocations().size)
    }

    @Test
    fun `addCategory trims and adds the name`() {
        assertNull(ParametersRepository.addCategory(adminUser, "  Impresoras "))
        assertEquals("Impresoras", ParametersRepository.getCategories().last())
    }

    @Test
    fun `addCategory validates permission, empty and duplicated names`() {
        assertEquals(ParamError.NotAllowed, ParametersRepository.addCategory(commonUser, "X"))
        assertEquals(ParamError.Empty, ParametersRepository.addCategory(adminUser, "  "))
        assertEquals(ParamError.Duplicate, ParametersRepository.addCategory(adminUser, "hardware"))
    }

    @Test
    fun `renameCategory changes the name`() {
        assertNull(ParametersRepository.renameCategory(adminUser, "Software", " Aplicaciones "))
        assertEquals(listOf("Hardware", "Aplicaciones", "Network"), ParametersRepository.getCategories())
    }

    @Test
    fun `renameCategory validates every error`() {
        assertEquals(ParamError.NotAllowed, ParametersRepository.renameCategory(commonUser, "Software", "X"))
        assertEquals(ParamError.NotFound, ParametersRepository.renameCategory(adminUser, "Nada", "X"))
        assertEquals(ParamError.Empty, ParametersRepository.renameCategory(adminUser, "Software", " "))
        assertEquals(ParamError.Duplicate, ParametersRepository.renameCategory(adminUser, "Software", "NETWORK"))
    }

    @Test
    fun `renameCategory allows changing only the letter case of the same name`() {
        assertNull(ParametersRepository.renameCategory(adminUser, "Software", "SOFTWARE"))
        assertEquals("SOFTWARE", ParametersRepository.getCategories()[1])
    }

    @Test
    fun `deleteCategory removes it but never the last one`() {
        assertEquals(ParamError.NotAllowed, ParametersRepository.deleteCategory(commonUser, "Software"))
        assertEquals(ParamError.NotFound, ParametersRepository.deleteCategory(adminUser, "Nada"))
        assertNull(ParametersRepository.deleteCategory(adminUser, "Software"))
        assertNull(ParametersRepository.deleteCategory(adminUser, "Network"))

        assertEquals(ParamError.LastOne, ParametersRepository.deleteCategory(adminUser, "Hardware"))
        assertEquals(listOf("Hardware"), ParametersRepository.getCategories())
    }

    // ---------- sucursales ----------

    @Test
    fun `addLocation assigns the next id`() {
        assertNull(ParametersRepository.addLocation(adminUser, " Sur "))
        assertEquals(Location(3, "Sur"), ParametersRepository.getLocations().last())
    }

    @Test
    fun `addLocation validates permission, empty and duplicated names`() {
        assertEquals(ParamError.NotAllowed, ParametersRepository.addLocation(commonUser, "X"))
        assertEquals(ParamError.Empty, ParametersRepository.addLocation(adminUser, ""))
        assertEquals(ParamError.Duplicate, ParametersRepository.addLocation(adminUser, "centro"))
    }

    @Test
    fun `renameLocation changes the name keeping the id`() {
        assertNull(ParametersRepository.renameLocation(adminUser, 2, " Poniente "))
        assertEquals(Location(2, "Poniente"), ParametersRepository.getLocations()[1])
    }

    @Test
    fun `renameLocation validates every error`() {
        assertEquals(ParamError.NotAllowed, ParametersRepository.renameLocation(commonUser, 1, "X"))
        assertEquals(ParamError.NotFound, ParametersRepository.renameLocation(adminUser, 99, "X"))
        assertEquals(ParamError.Empty, ParametersRepository.renameLocation(adminUser, 1, " "))
        assertEquals(ParamError.Duplicate, ParametersRepository.renameLocation(adminUser, 1, "norte"))
    }

    @Test
    fun `deleteLocation removes it but never the last one`() {
        assertEquals(ParamError.NotAllowed, ParametersRepository.deleteLocation(commonUser, 1))
        assertEquals(ParamError.NotFound, ParametersRepository.deleteLocation(adminUser, 99))
        assertNull(ParametersRepository.deleteLocation(adminUser, 1))

        assertEquals(ParamError.LastOne, ParametersRepository.deleteLocation(adminUser, 2))
        assertEquals(listOf(Location(2, "Norte")), ParametersRepository.getLocations())
    }
}
