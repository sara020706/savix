package com.example.core.utils

import android.content.Context
import android.util.Log
import com.example.domain.models.Bill

/**
 * Stub service simulating notification scheduling and cancellation for paid/unpaid bills.
 */
object NotificationService {

    private const val TAG = "NotificationService"

    fun cancelForBill(billId: String) {
        Log.d(TAG, "Cancelled scheduled alerts for bill: $billId")
    }

    fun rescheduleForBill(bill: Bill) {
        Log.d(TAG, "Rescheduled alerts for bill: ${bill.id} - ${bill.name} due on ${bill.dueDate}")
    }
}
