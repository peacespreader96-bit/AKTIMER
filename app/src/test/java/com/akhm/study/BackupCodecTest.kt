package com.akhm.study

import com.akhm.study.data.BackupCodec
import com.akhm.study.domain.ClosedInterval
import com.akhm.study.domain.StudyArchive
import com.akhm.study.domain.StudyBlock
import com.akhm.study.domain.StudyProfile
import com.akhm.study.domain.StudyTime
import com.akhm.study.domain.StudyValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCodecTest {

    @Test
    fun v3RoundTripVerifiesChecksumAndPreviewCounts() {
        val now = 1_750_000_000_000L
        val block = StudyBlock(
            id = "blk-1",
            intervals = listOf(ClosedInterval(now - 3_600_000L, now - 1_800_000L)),
            subject = "Algorithms",
            createdAt = now - 3_600_000L,
            updatedAt = now - 1_800_000L,
            deletedAt = null
        )
        val archive = StudyArchive(
            profile = StudyProfile("Afroz Khan", "AKHM Study"),
            profileUpdatedAt = now,
            blocks = listOf(block),
            updatedAt = now
        )
        val json = BackupCodec.encodeV3Backup(archive, now)
        val preview = BackupCodec.inspectBackup(json, StudyArchive(), nowMs = now)

        assertEquals(true, preview.checksumValid)
        assertEquals(1, preview.totalActiveBlocks)
        assertEquals(1, preview.newBlocksCount)
        assertEquals(0, preview.skippedInvalidCount)
        assertEquals("Afroz Khan", preview.archive.profile?.name)
    }

    @Test
    fun chronoGlassV2BackupImportsCleanly() {
        val now = 1_750_000_000_000L
        val s1 = now - 7_200_000L
        val e1 = now - 3_600_000L
        val v2Json = """
            {
              "schemaVersion": 2,
              "checksum": "a1b2c3d4e5f60708",
              "profile": { "name": "Student", "timer": "CHRONO//GLASS", "u": $now },
              "months": {
                "m_2025-06": {
                  "blocks": [
                    { "id": "cg-1", "seg": [$s1, $e1], "sub": "Physics", "u": $e1, "del": 0 }
                  ]
                }
              }
            }
        """.trimIndent()

        val preview = BackupCodec.inspectBackup(v2Json, StudyArchive(), nowMs = now)
        assertEquals("CHRONO//GLASS v2 Backup", preview.formatLabel)
        assertEquals(1, preview.totalActiveBlocks)
        assertEquals("Physics", preview.archive.blocks.first().subject)
    }

    @Test
    fun selectiveRecoverDeletedRestoresTombstonedBlocks() {
        val now = 1_750_000_000_000L
        val s1 = now - 5_000_000L
        val e1 = now - 4_000_000L
        val localDeleted = StudyBlock("b-del", listOf(ClosedInterval(s1, e1)), "Math", s1, now - 100L, deletedAt = now - 100L)
        val incomingActive = StudyBlock("b-del", listOf(ClosedInterval(s1, e1)), "Math", s1, e1, deletedAt = null)

        val localArchive = StudyArchive(blocks = listOf(localDeleted), updatedAt = now)
        val incomingArchive = StudyArchive(blocks = listOf(incomingActive), updatedAt = e1)

        val mergedNoRecover = StudyValidator.mergeArchives(localArchive, incomingArchive, now, recoverDeleted = false)
        assertNotNull(mergedNoRecover.blocks.first().deletedAt)

        val mergedRecover = StudyValidator.mergeArchives(localArchive, incomingArchive, now, recoverDeleted = true)
        assertTrue(mergedRecover.visibleBlocks().any { it.id == "b-del" })
        assertEquals(StudyTime.SCHEMA_VERSION, mergedRecover.schema)
    }
}
