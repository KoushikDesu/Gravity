package com.kingtech1120.gravity.core.database

import org.junit.Assert.assertEquals
import org.junit.Test

class MigrationIntegrityTest {

    @Test
    fun `database migrations cover versions 1 through 4 sequentially`() {
        assertEquals(1, DatabaseModule.MIGRATION_1_2.startVersion)
        assertEquals(2, DatabaseModule.MIGRATION_1_2.endVersion)
        assertEquals(2, DatabaseModule.MIGRATION_2_3.startVersion)
        assertEquals(3, DatabaseModule.MIGRATION_2_3.endVersion)
        assertEquals(3, DatabaseModule.MIGRATION_3_4.startVersion)
        assertEquals(4, DatabaseModule.MIGRATION_3_4.endVersion)
    }
}
