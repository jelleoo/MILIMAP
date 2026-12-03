package com.example.milipercent.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BenefitMigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        BenefitDatabase::class.java,
    )

    @Test
    fun migrate1To2PreservesMmaRowAndAddsNullableColumns() {
        var database = helper.createDatabase(TEST_DATABASE, 1)
        database.execSQL(
            """
            INSERT INTO benefits (
                id, sourceType, sourceRowNumber, name, address, phone, benefitType,
                district, latitude, longitude, syncedAt
            ) VALUES (
                'mma_fixture', 'MMA_API', 37, '기존 업체', '서울특별시 마포구',
                '02-1234-5678', '면제', '마포구', 37.5, 126.9, 123456
            )
            """.trimIndent(),
        )
        database.close()

        database = helper.runMigrationsAndValidate(
            TEST_DATABASE,
            2,
            true,
            MIGRATION_1_2,
        )

        database.query("SELECT * FROM benefits WHERE id = 'mma_fixture'").use { cursor ->
            assertEquals(1, cursor.count)
            cursor.moveToFirst()
            assertEquals("mma_fixture", cursor.getString(cursor.getColumnIndexOrThrow("id")))
            assertEquals("MMA_API", cursor.getString(cursor.getColumnIndexOrThrow("sourceType")))
            assertEquals(37, cursor.getInt(cursor.getColumnIndexOrThrow("sourceRowNumber")))
            assertEquals("기존 업체", cursor.getString(cursor.getColumnIndexOrThrow("name")))
            assertEquals("서울특별시 마포구", cursor.getString(cursor.getColumnIndexOrThrow("address")))
            assertEquals("02-1234-5678", cursor.getString(cursor.getColumnIndexOrThrow("phone")))
            assertEquals("면제", cursor.getString(cursor.getColumnIndexOrThrow("benefitType")))
            assertEquals("마포구", cursor.getString(cursor.getColumnIndexOrThrow("district")))
            assertEquals(37.5, cursor.getDouble(cursor.getColumnIndexOrThrow("latitude")), 0.0)
            assertEquals(126.9, cursor.getDouble(cursor.getColumnIndexOrThrow("longitude")), 0.0)
            assertEquals(123456L, cursor.getLong(cursor.getColumnIndexOrThrow("syncedAt")))

            NEW_COLUMNS.forEach { column ->
                assertNull(cursor.getString(cursor.getColumnIndexOrThrow(column)))
            }
        }

        database.query("PRAGMA table_info(benefits)").use { cursor ->
            var foundSourceRowNumber = false
            while (cursor.moveToNext()) {
                if (cursor.getString(cursor.getColumnIndexOrThrow("name")) == "sourceRowNumber") {
                    foundSourceRowNumber = true
                    assertEquals(0, cursor.getInt(cursor.getColumnIndexOrThrow("notnull")))
                }
            }
            assertTrue(foundSourceRowNumber)
        }
        database.close()
    }

    @Test
    fun migrate2To3PreservesOldFieldsAndAddsFinalContract() {
        var database = helper.createDatabase(TEST_DATABASE, 2)
        database.execSQL(
            """
            INSERT INTO benefits (
                id, sourceType, sourceRowNumber, name, address, phone, benefitType,
                district, latitude, longitude, syncedAt, benefitDescription, eligibleTarget,
                usageCondition, verificationMethod, sourceUrl, lastVerifiedDate, status
            ) VALUES (
                'mma_v2_fixture', 'MMA_API', 37, '기존 업체', '서울특별시 마포구',
                '02-1234-5678', '면제', '마포구', 37.5, 126.9, 123456,
                '기존 설명', '병역의무자', '신분증 제시', '전화 확인',
                'https://example.com/v2', '2026-08-31', NULL
            )
            """.trimIndent(),
        )
        database.close()

        database = helper.runMigrationsAndValidate(
            TEST_DATABASE,
            3,
            true,
            MIGRATION_2_3,
        )

        database.query("SELECT * FROM benefits WHERE id = 'mma_v2_fixture'").use { cursor ->
            assertEquals(1, cursor.count)
            cursor.moveToFirst()
            assertEquals("기존 업체", cursor.getString(cursor.getColumnIndexOrThrow("name")))
            assertEquals("서울특별시 마포구", cursor.getString(cursor.getColumnIndexOrThrow("address")))
            assertEquals("면제", cursor.getString(cursor.getColumnIndexOrThrow("benefitType")))
            assertEquals("기존 설명", cursor.getString(cursor.getColumnIndexOrThrow("benefitDescription")))
            assertEquals("병역의무자", cursor.getString(cursor.getColumnIndexOrThrow("eligibleTarget")))
            assertEquals("신분증 제시", cursor.getString(cursor.getColumnIndexOrThrow("usageCondition")))
            assertEquals("전화 확인", cursor.getString(cursor.getColumnIndexOrThrow("verificationMethod")))
            assertEquals("https://example.com/v2", cursor.getString(cursor.getColumnIndexOrThrow("sourceUrl")))
            assertEquals("기타", cursor.getString(cursor.getColumnIndexOrThrow("category")))
            assertEquals("병무청 나라사랑가게 API", cursor.getString(cursor.getColumnIndexOrThrow("sourceLabel")))
            assertEquals("2026-08-31", cursor.getString(cursor.getColumnIndexOrThrow("lastVerifiedAt")))
            assertEquals("NEEDS_VERIFICATION", cursor.getString(cursor.getColumnIndexOrThrow("status")))
        }
        database.close()
    }

    @Test
    fun migrate3To4AddsEmptyAccountTablesAndPreservesBenefits() {
        var database = helper.createDatabase(TEST_DATABASE, 3)
        database.execSQL(
            """
            INSERT INTO benefits (
                id, sourceType, sourceRowNumber, name, address, latitude, longitude,
                category, benefitType, benefitDescription, phone, eligibleTarget,
                usageCondition, verificationMethod, sourceLabel, sourceUrl,
                lastVerifiedAt, status, district, syncedAt
            ) VALUES (
                'v3_fixture', 'MMA_API', 1, '기존 혜택', '서울특별시 마포구', NULL, NULL,
                '기타', '할인', '기존 설명', NULL, NULL, NULL, NULL,
                '병무청 나라사랑가게 API', NULL, NULL, 'NEEDS_VERIFICATION', '마포구', 1
            )
            """.trimIndent(),
        )
        database.close()

        database = helper.runMigrationsAndValidate(
            TEST_DATABASE,
            4,
            true,
            MIGRATION_3_4,
        )

        database.query("SELECT id FROM benefits WHERE id = 'v3_fixture'").use { cursor ->
            assertEquals(1, cursor.count)
        }
        database.query("SELECT COUNT(*) FROM users").use { cursor ->
            cursor.moveToFirst()
            assertEquals(0, cursor.getInt(0))
        }
        database.query("SELECT COUNT(*) FROM favorites").use { cursor ->
            cursor.moveToFirst()
            assertEquals(0, cursor.getInt(0))
        }
        database.close()
    }

    @Test
    fun migrate4To5PreservesAccountsFavoritesAndSeedState() {
        var db = helper.createDatabase("social-migration-test", 4)
        db.execSQL("INSERT INTO users(id,email,displayName,passwordSalt,passwordHash,isAdmin) VALUES(7,'migration@example.invalid','기존 계정','salt','hash',1)")
        db.execSQL("INSERT INTO benefits(id,sourceType,sourceRowNumber,name,address,latitude,longitude,category,benefitType,benefitDescription,phone,eligibleTarget,usageCondition,verificationMethod,sourceLabel,sourceUrl,lastVerifiedAt,status,district,syncedAt) VALUES('preserved','MANUAL_LOCAL',NULL,'기존 혜택','서울특별시',37.5,127.0,'음식','할인','기존 설명',NULL,NULL,NULL,NULL,'직접 확인',NULL,NULL,'ACTIVE','마포구',123)")
        db.execSQL("INSERT INTO favorites(userId,benefitId,createdAt) VALUES(7,'preserved',456)")
        db.execSQL("INSERT INTO seed_state(name,version,installedAt) VALUES('bundled',4,789)")
        db.close()
        db = helper.runMigrationsAndValidate("social-migration-test", 5, true, MIGRATION_4_5)
        listOf("users", "benefits", "favorites", "seed_state").forEach { table -> db.query("SELECT COUNT(*) FROM $table").use { cursor -> cursor.moveToFirst(); assertEquals(1, cursor.getInt(0)) } }
        db.query("SELECT passwordHash FROM users WHERE id=7").use { it.moveToFirst(); assertEquals("hash", it.getString(0)) }
        db.execSQL("INSERT INTO social_cache(scope,name,payload,updatedAt) VALUES('user:a','favorites','[]',1)")
        db.execSQL("INSERT INTO social_cache(scope,name,payload,updatedAt) VALUES('user:b','favorites','[]',2)")
        db.query("SELECT COUNT(*) FROM social_cache").use { it.moveToFirst(); assertEquals(2, it.getInt(0)) }
        db.close()
    }

    private companion object {
        const val TEST_DATABASE = "benefit-migration-test"
        val NEW_COLUMNS = listOf(
            "benefitDescription",
            "eligibleTarget",
            "usageCondition",
            "verificationMethod",
            "sourceUrl",
            "lastVerifiedDate",
            "status",
        )
    }
}
