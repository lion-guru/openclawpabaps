package dev.androidagent.calendar

import android.content.ContentValues
import android.content.Context
import android.provider.CalendarContract
import android.util.Log
import java.util.TimeZone

object CalendarManager {
    private const val TAG = "CalendarManager"

    /**
     * Inserts an event into the primary calendar.
     * @param context Application context
     * @param title Title of the event
     * @param startTimeEpoch Start time in milliseconds since epoch
     * @param endTimeEpoch End time in milliseconds since epoch (if null, defaults to start + 1 hour)
     */
    fun insertEvent(context: Context, title: String, startTimeEpoch: Long, endTimeEpoch: Long? = null) {
        try {
            val endEpoch = endTimeEpoch ?: (startTimeEpoch + 60 * 60 * 1000) // 1 hour default

            val primaryCalendarId = getPrimaryCalendarId(context)
            if (primaryCalendarId == null) {
                Log.e(TAG, "No primary calendar found")
                return
            }

            val values = ContentValues().apply {
                put(CalendarContract.Events.DTSTART, startTimeEpoch)
                put(CalendarContract.Events.DTEND, endEpoch)
                put(CalendarContract.Events.TITLE, title)
                put(CalendarContract.Events.CALENDAR_ID, primaryCalendarId)
                put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
            }

            val uri = context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
            if (uri != null) {
                Log.d(TAG, "Successfully added calendar event: $uri")
            } else {
                Log.e(TAG, "Failed to add calendar event")
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "Calendar permission denied", e)
        } catch (e: Exception) {
            Log.e(TAG, "Error inserting event", e)
        }
    }

    private fun getPrimaryCalendarId(context: Context): Long? {
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.IS_PRIMARY
        )
        
        try {
            context.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                projection,
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    do {
                        val idIndex = cursor.getColumnIndex(CalendarContract.Calendars._ID)
                        val primaryIndex = cursor.getColumnIndex(CalendarContract.Calendars.IS_PRIMARY)
                        
                        if (idIndex != -1 && primaryIndex != -1) {
                            val id = cursor.getLong(idIndex)
                            val isPrimary = cursor.getInt(primaryIndex)
                            
                            // Return the first primary calendar
                            if (isPrimary == 1) {
                                return id
                            }
                        }
                    } while (cursor.moveToNext())
                }
            }
            
            // If no primary calendar found, return the very first one as fallback
            context.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                arrayOf(CalendarContract.Calendars._ID),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idIndex = cursor.getColumnIndex(CalendarContract.Calendars._ID)
                    if (idIndex != -1) {
                        return cursor.getLong(idIndex)
                    }
                }
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "Calendar permission denied during query", e)
        } catch (e: Exception) {
            Log.e(TAG, "Error querying calendars", e)
        }
        
        return null
    }
}
