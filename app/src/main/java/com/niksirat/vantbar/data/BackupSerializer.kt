package com.niksirat.vantbar.data

import com.niksirat.vantbar.data.local.CustomerEntity
import com.niksirat.vantbar.data.local.DebtPaymentEntity
import com.niksirat.vantbar.data.local.ExpenseEntity
import com.niksirat.vantbar.data.local.OrderEntity
import org.json.JSONArray
import org.json.JSONObject

object BackupSerializer {
    private const val EXPECTED_APP_ID = "vantbar"
    private const val SCHEMA_VERSION = 1
    private val SUPPORTED_SCHEMA_VERSIONS = setOf(1)

    fun toJson(snapshot: BackupSnapshot): String {
        val root = JSONObject().apply {
            put("app", EXPECTED_APP_ID)
            put("schemaVersion", SCHEMA_VERSION)
            put("exportedAtMillis", System.currentTimeMillis())
            put("orders", JSONArray().apply {
                snapshot.orders.forEach { o ->
                    put(JSONObject().apply {
                        put("id", o.id)
                        put("dayKey", o.dayKey)
                        put("scheduledAtMillis", o.scheduledAtMillis)
                        put("status", o.status)
                        put("createdAtMillis", o.createdAtMillis)
                        put("enRouteAtMillis", o.enRouteAtMillis ?: JSONObject.NULL)
                        put("loadedAtMillis", o.loadedAtMillis ?: JSONObject.NULL)
                        put("deliveredAtMillis", o.deliveredAtMillis ?: JSONObject.NULL)
                        put("cancelledAtMillis", o.cancelledAtMillis ?: JSONObject.NULL)
                        put("customerName", o.customerName)
                        put("customerPhone", o.customerPhone)
                        put("originAddress", o.originAddress)
                        put("originNote", o.originNote)
                        put("destinationAddress", o.destinationAddress)
                        put("destinationNote", o.destinationNote)
                        put("cargoDescription", o.cargoDescription)
                        put("workerCount", o.workerCount)
                        put("fareAmount", o.fareAmount)
                        put("extraAmount", o.extraAmount)
                        put("paidAmount", o.paidAmount)
                        put("paymentMethod", o.paymentMethod)
                        put("notes", o.notes)
                        put("reminderMinutesBefore", o.reminderMinutesBefore)
                    })
                }
            })
            put("customers", JSONArray().apply {
                snapshot.customers.forEach { c ->
                    put(JSONObject().apply {
                        put("phone", c.phone)
                        put("name", c.name)
                        put("lastOriginAddress", c.lastOriginAddress)
                        put("lastDestinationAddress", c.lastDestinationAddress)
                        put("orderCount", c.orderCount)
                        put("lastOrderAtMillis", c.lastOrderAtMillis)
                        put("notes", c.notes)
                    })
                }
            })
            put("expenses", JSONArray().apply {
                snapshot.expenses.forEach { e ->
                    put(JSONObject().apply {
                        put("id", e.id)
                        put("dayKey", e.dayKey)
                        put("timestampMillis", e.timestampMillis)
                        put("category", e.category)
                        put("amount", e.amount)
                        put("title", e.title)
                        put("note", e.note)
                    })
                }
            })
            put("debtPayments", JSONArray().apply {
                snapshot.debtPayments.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("orderId", p.orderId)
                        put("customerPhone", p.customerPhone)
                        put("customerName", p.customerName)
                        put("amount", p.amount)
                        put("method", p.method)
                        put("paidAtMillis", p.paidAtMillis)
                        put("dayKey", p.dayKey)
                        put("note", p.note)
                    })
                }
            })
        }
        return root.toString(2)
    }

    fun fromJson(json: String): Result<BackupSnapshot> = runCatching {
        val root = JSONObject(json)
        val appId = root.optString("app", "")
        require(appId == EXPECTED_APP_ID) {
            "Invalid backup app identifier: '$appId'"
        }
        val schemaVersion = root.optInt("schemaVersion", -1)
        require(schemaVersion in SUPPORTED_SCHEMA_VERSIONS) {
            "Unsupported backup schemaVersion: $schemaVersion"
        }
        val ordersArr = root.optJSONArray("orders") ?: JSONArray()
        val customersArr = root.optJSONArray("customers") ?: JSONArray()
        val expensesArr = root.optJSONArray("expenses") ?: JSONArray()
        val paymentsArr = root.optJSONArray("debtPayments") ?: JSONArray()

        val orders = buildList {
            for (i in 0 until ordersArr.length()) {
                val o = ordersArr.getJSONObject(i)
                add(
                    OrderEntity(
                        id = o.optLong("id", 0L),
                        dayKey = o.getString("dayKey"),
                        scheduledAtMillis = o.optLong("scheduledAtMillis", System.currentTimeMillis()),
                        status = o.optString("status", "PENDING"),
                        createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                        enRouteAtMillis = o.optNullableLong("enRouteAtMillis"),
                        loadedAtMillis = o.optNullableLong("loadedAtMillis"),
                        deliveredAtMillis = o.optNullableLong("deliveredAtMillis"),
                        cancelledAtMillis = o.optNullableLong("cancelledAtMillis"),
                        customerName = o.optString("customerName", ""),
                        customerPhone = o.optString("customerPhone", ""),
                        originAddress = o.optString("originAddress", ""),
                        originNote = o.optString("originNote", ""),
                        destinationAddress = o.optString("destinationAddress", ""),
                        destinationNote = o.optString("destinationNote", ""),
                        cargoDescription = o.optString("cargoDescription", ""),
                        workerCount = o.optInt("workerCount", 0),
                        fareAmount = o.optLong("fareAmount", 0L),
                        extraAmount = o.optLong("extraAmount", 0L),
                        paidAmount = o.optLong("paidAmount", 0L),
                        paymentMethod = o.optString("paymentMethod", "CASH"),
                        notes = o.optString("notes", ""),
                        reminderMinutesBefore = o.optInt("reminderMinutesBefore", 30)
                    )
                )
            }
        }

        val customers = buildList {
            for (i in 0 until customersArr.length()) {
                val c = customersArr.getJSONObject(i)
                val phone = c.optString("phone", "")
                if (phone.isNotBlank()) {
                    add(
                        CustomerEntity(
                            phone = phone,
                            name = c.optString("name", ""),
                            lastOriginAddress = c.optString("lastOriginAddress", ""),
                            lastDestinationAddress = c.optString("lastDestinationAddress", ""),
                            orderCount = c.optInt("orderCount", 1),
                            lastOrderAtMillis = c.optLong("lastOrderAtMillis", System.currentTimeMillis()),
                            notes = c.optString("notes", "")
                        )
                    )
                }
            }
        }

        val expenses = buildList {
            for (i in 0 until expensesArr.length()) {
                val e = expensesArr.getJSONObject(i)
                add(
                    ExpenseEntity(
                        id = e.optLong("id", 0L),
                        dayKey = e.getString("dayKey"),
                        timestampMillis = e.optLong("timestampMillis", System.currentTimeMillis()),
                        category = e.optString("category", "OTHER"),
                        amount = e.optLong("amount", 0L),
                        title = e.optString("title", ""),
                        note = e.optString("note", "")
                    )
                )
            }
        }

        val payments = buildList {
            for (i in 0 until paymentsArr.length()) {
                val p = paymentsArr.getJSONObject(i)
                add(
                    DebtPaymentEntity(
                        id = p.optLong("id", 0L),
                        orderId = p.optLong("orderId", 0L),
                        customerPhone = p.optString("customerPhone", ""),
                        customerName = p.optString("customerName", ""),
                        amount = p.optLong("amount", 0L),
                        method = p.optString("method", "CASH"),
                        paidAtMillis = p.optLong("paidAtMillis", System.currentTimeMillis()),
                        dayKey = p.optString("dayKey", ""),
                        note = p.optString("note", "")
                    )
                )
            }
        }

        BackupSnapshot(
            orders = orders,
            customers = customers,
            expenses = expenses,
            debtPayments = payments
        )
    }

    private fun JSONObject.optNullableLong(key: String): Long? {
        if (!has(key) || isNull(key)) return null
        return optLong(key)
    }
}
