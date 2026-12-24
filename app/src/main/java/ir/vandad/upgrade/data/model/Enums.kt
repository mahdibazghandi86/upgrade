package ir.vandad.upgrade.data.model

/** Task priority, from low to urgent. */
enum class Priority { LOW, MEDIUM, HIGH, URGENT }

/** How a project shows its progress bar. */
enum class ProgressStyle { CIRCLE, LINEAR }

/** Recurrence rule of a task. */
enum class RecurrenceType {
    /** No recurrence. */
    NONE,

    /** Every day. */
    DAILY,

    /** Every week on the same weekday as the task date. */
    WEEKLY,

    /** Every month on the same day of month. */
    MONTHLY,

    /** Weekly on chosen weekdays (for example a weekly class). */
    WEEKLY_DAYS,
}

/** How a task reminds the user. */
enum class ReminderMode {
    /** No reminder. */
    NONE,

    /** One reminder at the task date and the chosen time. */
    ONCE,

    /** Every day at the chosen time (on task weekdays when the task is weekly). */
    DAILY,

    /** Several times per day, at the chosen times. */
    MULTIPLE,
}

/** Kind of file attached to a note or a task. */
enum class AttachmentType { IMAGE, FILE }
