package com.daymark.app.model

data class ShareCircle(
    val id: String,
    val name: String
)

enum class ShareStatus(val label: String) {
    PENDING("Pending"),
    APPROVED("Approved"),
    DECLINED("Declined")
}

data class OutgoingShare(
    val personId: String,
    val circleId: String,
    val status: ShareStatus
)

data class ShareRequest(
    val id: String,
    val senderName: String,
    val eventType: String,
    val eventMonth: Int,
    val eventDay: Int,
    val circleId: String
) {
    val senderInitials: String
        get() = senderName.split(" ").filter { it.isNotBlank() }.take(2)
            .joinToString("") { it.first().uppercase() }
}

data class ApprovedShare(
    val request: ShareRequest,
    val linkedPersonId: String? = null
)
