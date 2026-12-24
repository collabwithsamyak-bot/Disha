package com.disha.app

import com.disha.app.data.local.SeedDataProvider
import com.disha.app.data.remote.CloudflareR2PackClient
import com.disha.app.data.remote.DecodedContentPackPayload
import com.disha.app.data.remote.PackDownloadResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.io.path.createTempDirectory

class CloudflareR2PackClientTest {

    @Test
    fun `valid gzipped pack passes sha256 verification and decompresses cleanly`() {
        val tempDir = createTempDirectory("disha_r2_test").toFile()
        try {
            val client = CloudflareR2PackClient(tempDir)
            val payload = DecodedContentPackPayload(
                packId = "test-pack-v1",
                version = 1,
                questions = SeedDataProvider.questions.take(2),
                notes = SeedDataProvider.notes.take(1),
                flashcards = SeedDataProvider.flashcards.take(2),
            )
            val compressed = client.compressPayload(payload)
            val checksum = client.computeSha256Hex(compressed)

            val result = client.verifyAndDecompress(compressed, checksum)
            assertTrue(result is PackDownloadResult.VerifiedSuccess)
            val ok = result as PackDownloadResult.VerifiedSuccess
            assertEquals("test-pack-v1", ok.payload.packId)
            assertEquals(2, ok.payload.questions.size)
            assertEquals(1, ok.payload.notes.size)
            assertEquals(2, ok.payload.flashcards.size)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `tampered pack fails sha256 integrity verification`() {
        val tempDir = File(System.getProperty("java.io.tmpdir"), "disha_r2_tamper")
        val client = CloudflareR2PackClient(tempDir)
        val payload = DecodedContentPackPayload("p1", 1, SeedDataProvider.questions.take(1), emptyList())
        val compressed = client.compressPayload(payload)
        val result = client.verifyAndDecompress(compressed, expectedSha256 = "0000deadbeef")
        assertTrue(result is PackDownloadResult.IntegrityMismatch)
    }

    @Test
    fun `corrupted gzip stream fails gracefully without throwing`() {
        val tempDir = File(System.getProperty("java.io.tmpdir"), "disha_r2_corrupt")
        val client = CloudflareR2PackClient(tempDir)
        val badBytes = "not-a-gzip-stream".toByteArray()
        val sha = client.computeSha256Hex(badBytes)
        val result = client.verifyAndDecompress(badBytes, expectedSha256 = sha)
        assertTrue(result is PackDownloadResult.Failure)
    }
}
