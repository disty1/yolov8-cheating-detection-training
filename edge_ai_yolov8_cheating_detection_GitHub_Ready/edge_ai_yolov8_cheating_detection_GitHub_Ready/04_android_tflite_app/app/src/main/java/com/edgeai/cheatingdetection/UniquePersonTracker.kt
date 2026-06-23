package com.edgeai.cheatingdetection

import kotlin.math.hypot

data class TrackedDetection(
    val trackId: Int,
    val box: Yolov8Detector.BoundingBox,
    val shouldSaveCheating: Boolean,
    val evidenceSaved: Boolean = false
)

class UniquePersonTracker(
    private val iouThreshold: Float = 0.30f,
    private val centerDistanceThreshold: Float = 130f,
    private val maxMissedFrames: Int = 20
) {

    private val saveConfidenceThreshold: Float = 0.60f
    private val minCheatingFramesBeforeSave: Int = 3

    private data class PersonTrack(
        val id: Int,
        var box: Yolov8Detector.BoundingBox,
        var missedFrames: Int = 0,
        var evidenceSaved: Boolean = false,
        var saveInProgress: Boolean = false,
        var cheatingFrameCount: Int = 0
    )

    private val tracks = mutableListOf<PersonTrack>()
    private var nextTrackId = 1

    fun update(detections: List<Yolov8Detector.BoundingBox>): List<TrackedDetection> {
        if (detections.isEmpty()) {
            ageUnmatchedTracks(emptySet())
            return emptyList()
        }

        val usedTrackIds = mutableSetOf<Int>()
        val trackedResults = mutableListOf<TrackedDetection>()
        val sortedDetections = detections.sortedByDescending { it.cnf }

        for (det in sortedDetections) {
            val matchedTrack = findBestTrack(det, usedTrackIds)
                ?: PersonTrack(id = nextTrackId++, box = det).also { tracks.add(it) }

            matchedTrack.box = det
            matchedTrack.missedFrames = 0
            usedTrackIds.add(matchedTrack.id)

            val isCheating = det.className.equals("cheating", ignoreCase = true)
            val isHighConfidence = det.cnf >= saveConfidenceThreshold

            if (isCheating && isHighConfidence) {
                matchedTrack.cheatingFrameCount++
            } else {
                matchedTrack.cheatingFrameCount = 0
            }

            var shouldSave = false

            if (
                isCheating &&
                isHighConfidence &&
                matchedTrack.cheatingFrameCount >= minCheatingFramesBeforeSave &&
                !matchedTrack.evidenceSaved &&
                !matchedTrack.saveInProgress
            ) {
                shouldSave = true
                matchedTrack.saveInProgress = true
            }

            trackedResults.add(
                TrackedDetection(
                    trackId = matchedTrack.id,
                    box = det,
                    shouldSaveCheating = shouldSave,
                    evidenceSaved = matchedTrack.evidenceSaved
                )
            )
        }

        ageUnmatchedTracks(usedTrackIds)
        return trackedResults
    }

    fun onSaveResult(trackId: Int, success: Boolean) {
        val track = tracks.firstOrNull { it.id == trackId } ?: return
        track.saveInProgress = false

        if (success) {
            track.evidenceSaved = true
        }
    }

    fun reset() {
        tracks.clear()
        nextTrackId = 1
    }

    private fun findBestTrack(
        detection: Yolov8Detector.BoundingBox,
        usedTrackIds: Set<Int>
    ): PersonTrack? {
        var bestTrack: PersonTrack? = null
        var bestScore = Float.NEGATIVE_INFINITY

        for (track in tracks) {
            if (track.id in usedTrackIds) continue

            val iou = calculateIoU(detection, track.box)
            val distance = centerDistance(detection, track.box)
            val centerMatch = distance <= centerDistanceThreshold

            val score = iou - (distance / 1000f)

            if ((iou >= iouThreshold || centerMatch) && score > bestScore) {
                bestScore = score
                bestTrack = track
            }
        }

        return bestTrack
    }

    private fun ageUnmatchedTracks(matchedTrackIds: Set<Int>) {
        val iterator = tracks.iterator()

        while (iterator.hasNext()) {
            val track = iterator.next()

            if (track.id !in matchedTrackIds) {
                track.missedFrames++
                track.cheatingFrameCount = 0
            }

            if (track.missedFrames > maxMissedFrames) {
                iterator.remove()
            }
        }
    }

    private fun centerDistance(
        a: Yolov8Detector.BoundingBox,
        b: Yolov8Detector.BoundingBox
    ): Float {
        return hypot(a.cx - b.cx, a.cy - b.cy)
    }

    private fun calculateIoU(
        a: Yolov8Detector.BoundingBox,
        b: Yolov8Detector.BoundingBox
    ): Float {
        val x1 = maxOf(a.x1, b.x1)
        val y1 = maxOf(a.y1, b.y1)
        val x2 = minOf(a.x2, b.x2)
        val y2 = minOf(a.y2, b.y2)

        val intersection = maxOf(0f, x2 - x1) * maxOf(0f, y2 - y1)

        val areaA = maxOf(0f, a.x2 - a.x1) * maxOf(0f, a.y2 - a.y1)
        val areaB = maxOf(0f, b.x2 - b.x1) * maxOf(0f, b.y2 - b.y1)

        val union = areaA + areaB - intersection

        return if (union <= 0f) 0f else intersection / union
    }
}