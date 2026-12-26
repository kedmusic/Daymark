package com.daymark.app.data

import com.daymark.app.model.OutgoingShare
import com.daymark.app.model.ShareRequest
import com.daymark.app.model.ShareStatus

object FakeSharingData {
    val outgoingShares = listOf(
        OutgoingShare("1", "family", ShareStatus.APPROVED),
        OutgoingShare("3", "friends", ShareStatus.PENDING),
        OutgoingShare("4", "family", ShareStatus.DECLINED)
    )

    val incomingRequests = listOf(
        ShareRequest("request-sarah", "Sarah Jenkins", "Birthday", 5, 15, "family"),
        ShareRequest("request-maya", "Maya Chen", "Anniversary", 8, 3, "friends"),
        ShareRequest("request-jordan", "Jordan Lee", "Birthday", 11, 22, "family"),
        ShareRequest("request-oliver", "Oliver Brooks", "Anniversary", 2, 14, "work")
    )
}
