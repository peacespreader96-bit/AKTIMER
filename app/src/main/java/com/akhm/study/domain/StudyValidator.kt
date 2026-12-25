package com.akhm.study.domain

import java.util.Base64

object StudyValidator {
    private val SAFE_ID_REGEX = Regex("^[A-Za-z0-9_.:@/-]{1,140}$")
    private const val JPEG_DATA_PREFIX = "data:image/jpeg;base64,"

    fun isFiniteTime(value: Long, nowMs: Long): Boolean =
        value > 0L && value < nowMs + 365L * StudyTime.DAY_MS

    fun isSafeId(id: String?): Boolean = !id.isNullOrEmpty() && SAFE_ID_REGEX.matches(id)

    fun cleanText(value: String?, maxLength: Int): String =
        value?.trim()?.take(maxLength) ?: ""

    fun validateClosedIntervals(
        raw: List<Pair<Long, Long>>,
        nowMs: Long
    ): List<ClosedInterval>? {
        if (raw.isEmpty() || raw.size > StudyTime.MAX_INTERVALS) return null
        val out = ArrayList<ClosedInterval>(raw.size)
        var previousEnd = Long.MIN_VALUE
        for ((start, end) in raw) {
            if (!isFiniteTime(start, nowMs) || !isFiniteTime(end, nowMs)) return null
            if (start < previousEnd || end <= start) return null
            out.add(ClosedInterval(start, end))
            previousEnd = end
        }
        return out
    }

    fun validateActiveIntervals(
        raw: List<Pair<Long, Long?>>,
        nowMs: Long
    ): List<ActiveInterval>? {
        if (raw.isEmpty() || raw.size > StudyTime.MAX_INTERVALS) return null
        val out = ArrayList<ActiveInterval>(raw.size)
        var previousEnd = Long.MIN_VALUE
        var openSeen = false
        for (i in raw.indices) {
            val (start, end) = raw[i]
            if (!isFiniteTime(start, nowMs) || start < previousEnd) return null
            if (end == null) {
                if (openSeen || i != raw.lastIndex) return null
                openSeen = true
                out.add(ActiveInterval(start, null))
                previousEnd = Long.MAX_VALUE
            } else {
                if (!isFiniteTime(end, nowMs) || end <= start) return null
                out.add(ActiveInterval(start, end))
                previousEnd = end
            }
        }
        return out
    }

    fun sanitizeBlock(
        id: String?,
        rawIntervals: List<Pair<Long, Long>>,
        subject: String?,
        createdAt: Long?,
        updatedAt: Long?,
        deletedAt: Long?,
        nowMs: Long
    ): StudyBlock? {
        if (!isSafeId(id)) return null
        val intervals = validateClosedIntervals(rawIntervals, nowMs) ?: return null
        if (deletedAt != null && !isFiniteTime(deletedAt, nowMs)) return null
        val resolvedCreated = createdAt?.takeIf { isFiniteTime(it, nowMs) } ?: intervals.first().startMs
        val maxIntervalEnd = intervals.maxOf { it.endMs }
        val resolvedUpdated = updatedAt?.takeIf { isFiniteTime(it, nowMs) } ?: maxIntervalEnd
        return StudyBlock(
            id = id!!,
            intervals = intervals,
            subject = cleanText(subject, StudyTime.MAX_SUBJECT_TEXT),
            createdAt = resolvedCreated,
            updatedAt = maxOf(resolvedUpdated, deletedAt ?: 0L),
            deletedAt = deletedAt
        )
    }

    fun sanitizeActive(
        id: String?,
        rawIntervals: List<Pair<Long, Long?>>,
        subject: String?,
        createdAt: Long?,
        updatedAt: Long?,
        lastSeenMs: Long? = null,
        nowMs: Long
    ): ActiveSession? {
        if (!isSafeId(id)) return null
        val intervals = validateActiveIntervals(rawIntervals, nowMs) ?: return null
        val resolvedCreated = createdAt?.takeIf { isFiniteTime(it, nowMs) } ?: intervals.first().startMs
        val resolvedUpdated = updatedAt?.takeIf { isFiniteTime(it, nowMs) } ?: nowMs
        val resolvedSeen = lastSeenMs?.takeIf { isFiniteTime(it, nowMs) } ?: resolvedUpdated
        return ActiveSession(
            id = id!!,
            intervals = intervals,
            subject = cleanText(subject, StudyTime.MAX_SUBJECT_TEXT),
            createdAt = resolvedCreated,
            updatedAt = resolvedUpdated,
            lastSeenMs = resolvedSeen
        )
    }

    fun isValidJpegDataUrl(dataUrl: String?): Boolean {
        if (dataUrl == null || !dataUrl.startsWith(JPEG_DATA_PREFIX)) return false
        if (dataUrl.length >= StudyTime.MAX_PHOTO_DATA_URL_LEN) return false
        val payload = dataUrl.substring(JPEG_DATA_PREFIX.length)
        if (payload.isEmpty()) return false
        return runCatching {
            val decoded = Base64.getDecoder().decode(payload)
            decoded.isNotEmpty() && decoded.size <= StudyTime.MAX_PHOTO_BYTES
        }.getOrDefault(false)
    }

    fun validateMissedBlock(
        startMs: Long,
        endMs: Long,
        archive: StudyArchive,
        nowMs: Long
    ): String? {
        if (!isFiniteTime(startMs, nowMs) || !isFiniteTime(endMs, nowMs) || endMs <= startMs) {
            return "Choose a valid start time and a later end time."
        }
        if (endMs > nowMs + StudyTime.FUTURE_SKEW_MS) {
            return "The end time cannot be in the future."
        }
        if (endMs - startMs > StudyTime.MAX_MISSED_BLOCK_MS) {
            return "A missed block cannot be longer than seven days."
        }
        val overlapsSaved = archive.visibleBlocks().any { block ->
            block.intervals.any { iv -> startMs < iv.endMs && endMs > iv.startMs }
        }
        val overlapsActive = archive.active?.intervals?.any { iv ->
            val effectiveEnd = maxOf(iv.startMs, iv.endMs ?: nowMs)
            startMs < effectiveEnd && endMs > iv.startMs
        } == true
        if (overlapsSaved || overlapsActive) {
            return "That time overlaps an existing study session."
        }
        return null
    }

    fun mergeBlocks(local: List<StudyBlock>, incoming: List<StudyBlock>): List<StudyBlock> {
        val map = LinkedHashMap<String, StudyBlock>(local.size + incoming.size)
        for (candidate in local + incoming) {
            val existing = map[candidate.id]
            if (existing == null || shouldReplace(existing, candidate)) {
                map[candidate.id] = candidate
            }
        }
        return map.values.sortedBy { it.startMs }.take(StudyTime.MAX_BLOCKS)
    }

    private fun shouldReplace(existing: StudyBlock, candidate: StudyBlock): Boolean {
        if (candidate.updatedAt != existing.updatedAt) {
            return candidate.updatedAt > existing.updatedAt
        }
        val existingDel = existing.deletedAt
        val candidateDel = candidate.deletedAt
        return when {
            candidateDel != null && existingDel == null -> true
            candidateDel == null && existingDel != null -> false
            candidateDel != null && existingDel != null -> candidateDel > existingDel
            else -> false
        }
    }

    fun mergeArchives(
        local: StudyArchive,
        incoming: StudyArchive,
        nowMs: Long,
        recoverDeleted: Boolean = false,
        restoreProfile: Boolean = true,
        restorePhotos: Boolean = true
    ): StudyArchive {
        val existingById = local.blocks.associateBy { it.id }
        val adjustedIncoming = if (recoverDeleted) {
            incoming.blocks.map { inc ->
                val ex = existingById[inc.id]
                if (inc.deletedAt == null && ex != null && ex.deletedAt != null) {
                    inc.copy(updatedAt = maxOf(nowMs, ex.updatedAt + 1L), deletedAt = null)
                } else {
                    inc
                }
            }
        } else {
            incoming.blocks
        }
        val mergedBlocks = mergeBlocks(local.blocks, adjustedIncoming)
        val useIncomingProfile = restoreProfile && incoming.profile != null &&
            (local.profile == null || incoming.profileUpdatedAt >= local.profileUpdatedAt)
        val useIncomingActive = incoming.activeUpdatedAt > local.activeUpdatedAt
        val mergedPhotos = if (restorePhotos) {
            (local.photos + incoming.photos).distinct().take(StudyTime.MAX_PHOTOS)
        } else {
            local.photos
        }
        return StudyArchive(
            schema = StudyTime.SCHEMA_VERSION,
            profile = if (useIncomingProfile) incoming.profile else local.profile,
            profileUpdatedAt = if (useIncomingProfile) maxOf(incoming.profileUpdatedAt, nowMs) else local.profileUpdatedAt,
            blocks = mergedBlocks,
            active = if (useIncomingActive) incoming.active else local.active,
            activeUpdatedAt = if (useIncomingActive) incoming.activeUpdatedAt else local.activeUpdatedAt,
            photos = mergedPhotos,
            updatedAt = maxOf(local.updatedAt, incoming.updatedAt, nowMs)
        )
    }
}
