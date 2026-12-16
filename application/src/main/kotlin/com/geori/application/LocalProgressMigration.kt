package com.geori.application

/** Keeps the records available on this device when retiring account mode. */
class LocalProgressMigration(private val store: StudyUnitOfWork) {
    suspend fun run() = store.transact {
        val active = read()
        if (active.owner.ownerId == "guest") return@transact

        val guest = archived("guest") ?: StudyStore()
        val progress = guest.progress.toMutableMap()
        for ((id, current) in active.progress) {
            val previous = progress[id]
            if (previous == null || current.lastLearnedAt >= previous.lastLearnedAt) progress[id] = current
        }
        write(guest.copy(
            owner = guest.owner.copy(generation = Math.addExact(maxOf(guest.owner.generation, active.owner.generation), 1)),
            version = Math.addExact(maxOf(guest.version, active.version), 1),
            session = active.session,
            progress = progress,
            recentCommands = emptyList(),
            fences = emptyMap(),
            undo = null,
            outbox = emptyList(),
            accountAction = null,
            stamina = active.stamina,
            announcedBadgeIds = guest.announcedBadgeIds + active.announcedBadgeIds,
        ))
    }
}
