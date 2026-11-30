package com.lilarai.daybook

import com.google.gson.JsonObject
import com.lilarai.daybook.data.remote.FirestoreRestService
import com.lilarai.daybook.data.remote.FirestoreWrite
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class FirestoreRestServiceTest {

    private val service = FirestoreRestService()

    @Test
    fun buildResourceName_generatesCorrectPathPattern() {
        val path = service.buildResourceName("daybook-project", "uid123", "tasks", "task456")
        assertEquals(
            "projects/daybook-project/databases/(default)/documents/users/uid123/tasks/task456",
            path
        )
    }

    @Test
    fun buildCommitBody_atomicMultipleWrites_formatsJsonWritesArray() {
        val fields1 = JsonObject().apply { addProperty("title", "Task 1") }
        val fields2 = JsonObject().apply { addProperty("title", "Task 2") }

        val path1 = service.buildResourceName("proj", "uid", "tasks", "t1")
        val path2 = service.buildResourceName("proj", "uid", "tasks", "t2")

        val writes = listOf(
            FirestoreWrite.Update(path1, fields1),
            FirestoreWrite.Delete(path2)
        )

        val body = service.buildCommitBody(writes)
        val writesArr = body.getAsJsonArray("writes")

        assertEquals(2, writesArr.size())
        assertNotNull(writesArr[0].asJsonObject.getAsJsonObject("update"))
        assertEquals(path2, writesArr[1].asJsonObject.get("delete").asString)
    }
}
