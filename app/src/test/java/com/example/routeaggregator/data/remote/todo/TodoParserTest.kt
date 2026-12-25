package com.example.routeaggregator.data.remote.todo

import com.example.routeaggregator.domain.model.FreeSeats
import com.example.routeaggregator.domain.model.RouteItem
import com.example.routeaggregator.domain.model.RoutePriority
import com.example.routeaggregator.domain.model.TransportType
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Тесты маппинга `RouteItem ↔ StorageObject` и разбора ответов бэкенда курса.
 *
 * Проверяют главное свойство контракта: `id` — стабильный UUID, а `payload`
 * крутится туда-обратно без потерь; битые ответы не роняют приложение.
 */
class TodoParserTest {

    private fun sample(): RouteItem = RouteItem(
        uid = "KIROVGRAD|Автобус|2026-12-20T07:00",
        routeName = "Автобус",
        departureDateTime = LocalDateTime(2026, 12, 20, 7, 0),
        arrivalDateTime = LocalDateTime(2026, 12, 20, 9, 20),
        totalSeats = 45,
        freeSeats = FreeSeats("12"),
        priority = RoutePriority.HIGH,
        color = 0xFF2196F3.toInt(),
        transportType = TransportType.DIRECT_BUS,
        transferInfo = null,
        isSelected = true,
    )

    @Test
    fun toBackendId_manualUuidIsPreserved() {
        val uuid = "e1b2c3d4-5678-4abc-9def-0123456789ab"
        assertEquals(uuid, uuid.toBackendId())
    }

    @Test
    fun toBackendId_deterministicUidIsStableUuid() {
        val uid = "KIROVGRAD|Автобус|2026-12-20T07:00"
        assertEquals(uid.toBackendId(), uid.toBackendId())
        // Результат — валидный UUID.
        java.util.UUID.fromString(uid.toBackendId())
    }

    @Test
    fun toBackendId_differentUidsGiveDifferentIds() {
        val a = "KIROVGRAD|Автобус|2026-12-20T07:00"
        val b = "KIROVGRAD|Автобус|2026-12-20T08:00"
        assertNotEquals(a.toBackendId(), b.toBackendId())
    }

    @Test
    fun toStorageObject_roundTripsThroughPayload() {
        val item = sample()
        val obj = item.toStorageObject(deviceId = "test-device")

        assertEquals(item.uid.toBackendId(), obj.id)
        assertEquals("test-device", obj.lastUpdatedBy)
        assertEquals(item, obj.toRouteItem())
    }

    @Test
    fun toRouteItem_brokenPayload_returnsNull() {
        val obj = StorageObject(
            id = "550e8400-e29b-41d4-a716-446655440000",
            payload = buildJsonObject { put("foo", 1) },
            createdAt = 1700000000L,
            changedAt = 1700000050L,
            lastUpdatedBy = "test-device",
        )
        assertNull(obj.toRouteItem())
    }

    @Test
    fun parseObjectsResponse_validBody() {
        val body = """
            {
              "status": "ok",
              "objects": [
                {
                  "id": "550e8400-e29b-41d4-a716-446655440000",
                  "payload": {"uid":"e1b2c3d4-5678-4abc-9def-0123456789ab","routeName":"Автобус","departureTime":"2026-12-20T07:00","arrivalTime":"2026-12-20T09:20","totalSeats":45,"freeSeats":"12","isSelected":false},
                  "created_at": 1700000000,
                  "changed_at": 1700000050,
                  "last_updated_by": "test-device"
                }
              ],
              "revision": 42
            }
        """.trimIndent()

        val response = parseObjectsResponse(body)
        assertNotNull(response)
        assertEquals(42L, response!!.revision)
        assertEquals(1, response.objects.size)

        val item = response.objects[0].toRouteItem()
        assertNotNull(item)
        assertEquals("e1b2c3d4-5678-4abc-9def-0123456789ab", item!!.uid)
    }

    @Test
    fun parseObjectsResponse_malformed_returnsNull() {
        assertNull(parseObjectsResponse(""))
        assertNull(parseObjectsResponse("{not json}"))
    }

    @Test
    fun parseObjectResponse_validBody() {
        val body = """
            {"status":"ok","object":{"id":"550e8400-e29b-41d4-a716-446655440000","payload":{"routeName":"Автобус"},"created_at":1700000000,"changed_at":1700000050,"last_updated_by":"test-device"},"revision":43}
        """.trimIndent()

        val response = parseObjectResponse(body)
        assertNotNull(response)
        assertEquals(43L, response!!.revision)
        assertEquals("550e8400-e29b-41d4-a716-446655440000", response.item?.id)
    }

    @Test
    fun parseErrorBody_extractsFirstMessage() {
        assertEquals("unsynchronizedData", parseErrorBody("""{"errors":["unsynchronizedData"]}"""))
        assertEquals("a; b", parseErrorBody("""{"errors":["a","b"]}"""))
    }

    @Test
    fun parseErrorBody_missingOrMalformed_returnsNull() {
        assertNull(parseErrorBody("""{"errors":[]}"""))
        assertNull(parseErrorBody("not json"))
    }
}
