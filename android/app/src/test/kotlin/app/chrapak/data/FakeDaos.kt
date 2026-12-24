package app.chrapak.data

/** In-memory DAOs for tests of the rules that write to the database. */
internal class FakeNights(val rows: MutableList<NightEntity>) : NightDao {
    override suspend fun insert(night: NightEntity) { rows += night }
    override suspend fun finish(id: String, endMs: Long) {
        rows.replaceAll { if (it.id == id) it.copy(sleepEndMs = endMs) else it }
    }
    override suspend fun open() = rows.filter { it.sleepEndMs == null }
    override suspend fun all() = rows.sortedByDescending { it.sleepStartMs }
    override suspend fun delete(id: String) { rows.removeAll { it.id == id } }
}

internal class FakeEvents(rows: List<SnoreEventEntity>) : SnoreEventDao {
    val rows = rows.toMutableList()
    override suspend fun insert(event: SnoreEventEntity) = error("not used")
    override suspend fun count(nightId: String) = rows.count { it.nightId == nightId }
    override suspend fun lastEventEndMs(nightId: String) =
        rows.filter { it.nightId == nightId }.maxOfOrNull { it.startMs + it.durationMs }
    override suspend fun forNight(nightId: String) = rows.filter { it.nightId == nightId }
    override suspend fun setStarred(id: String, starred: Boolean) = error("not used")
    override suspend fun setFalsePositive(id: String, falsePositive: Boolean) {
        rows.replaceAll { if (it.id == id) it.copy(falsePositive = falsePositive) else it }
    }
    override suspend fun delete(id: String) { rows.removeAll { it.id == id } }
    override suspend fun deleteForNight(nightId: String) { rows.removeAll { it.nightId == nightId } }
    override suspend fun unreviewedClipsBefore(beforeMs: Long) =
        rows.filter { !it.starred && it.userLabel == null && it.clipPath != null && it.startMs < beforeMs }
    override suspend fun setClipPath(id: String, clipPath: String?) {
        rows.replaceAll { if (it.id == id) it.copy(clipPath = clipPath) else it }
    }
    override suspend fun setUserLabel(id: String, label: String?) = error("not used")
    override suspend fun setBout(id: String, wins: Int?, voiced: Int?) {
        rows.replaceAll { if (it.id == id) it.copy(boutWins = wins, boutVoiced = voiced) else it }
    }
    override suspend fun labelled() = rows.filter { it.userLabel != null }
    override suspend fun unreviewedBefore(beforeMs: Long) =
        rows.filter { !it.starred && !it.falsePositive && it.userLabel == null && it.startMs < beforeMs }
}
