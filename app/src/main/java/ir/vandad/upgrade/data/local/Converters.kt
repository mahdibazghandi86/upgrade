package ir.vandad.upgrade.data.local

import androidx.room.TypeConverter
import ir.vandad.upgrade.data.model.AttachmentType
import ir.vandad.upgrade.data.model.Priority
import ir.vandad.upgrade.data.model.ProgressStyle
import ir.vandad.upgrade.data.model.RecurrenceType
import ir.vandad.upgrade.data.model.ReminderMode

/** Room type converters for enums. */
class Converters {
    @TypeConverter
    fun priorityToString(value: Priority): String = value.name

    @TypeConverter
    fun stringToPriority(value: String): Priority = Priority.valueOf(value)

    @TypeConverter
    fun progressStyleToString(value: ProgressStyle): String = value.name

    @TypeConverter
    fun stringToProgressStyle(value: String): ProgressStyle = ProgressStyle.valueOf(value)

    @TypeConverter
    fun recurrenceTypeToString(value: RecurrenceType): String = value.name

    @TypeConverter
    fun stringToRecurrenceType(value: String): RecurrenceType = RecurrenceType.valueOf(value)

    @TypeConverter
    fun reminderModeToString(value: ReminderMode): String = value.name

    @TypeConverter
    fun stringToReminderMode(value: String): ReminderMode =
        runCatching { ReminderMode.valueOf(value) }.getOrDefault(ReminderMode.NONE)

    @TypeConverter
    fun attachmentTypeToString(value: AttachmentType): String = value.name

    @TypeConverter
    fun stringToAttachmentType(value: String): AttachmentType = AttachmentType.valueOf(value)
}
