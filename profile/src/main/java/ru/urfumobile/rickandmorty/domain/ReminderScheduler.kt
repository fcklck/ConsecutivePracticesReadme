package ru.urfumobile.rickandmorty.domain

internal fun interface ReminderScheduler {
    fun schedule(triggerAtMillis: Long, fullName: String)
}
