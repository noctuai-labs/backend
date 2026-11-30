package com.noctuai.commons.validation.zone

import com.noctuai.commons.types.Point
import com.noctuai.commons.types.Zone
import jakarta.validation.ConstraintValidator
import jakarta.validation.ConstraintValidatorContext
import java.awt.geom.Line2D
import java.awt.geom.Point2D
import kotlin.math.abs
import kotlin.math.hypot

private const val EPSILON = 0.00000001

class ZoneIntersectionValidator : ConstraintValidator<ZoneIntersectionValid, List<Zone>> {

    override fun isValid(value: List<Zone>?, context: ConstraintValidatorContext): Boolean {
        if (value.isNullOrEmpty()) return true
        return value.all { zone -> checkIfPolygonIsNotSelfIntersecting(zone) }
    }

    private fun checkIfPolygonIsNotSelfIntersecting(zone: Zone): Boolean {
        if (zone.isNotAPolygon()) return true
        val closedPolygonPoints = zone.points + zone.points.first()
        val segments = closedPolygonPoints
            .zipWithNext()
            .map { (p1, p2) -> createLine2D(p1, p2) }

        return segments
            .dropLast(1)
            .withIndex()
            .all { (index, segment) ->
                val unverifiedSegments = segments.drop(index + 1)
                unverifiedSegments.none { segment.intersects(it) }
            }
    }

    // https://stackoverflow.com/questions/18386108/implementing-a-brute-force-algorithm-for-detecting-a-self-intersecting-polygon
    private fun Line2D.intersects(comparedLine: Line2D): Boolean =
        when {
            // validating neighbour segments
            p2 == comparedLine.p1 -> comparedLine.p2.isOnSegment(this) || p1.isOnSegment(comparedLine)
            p1 == comparedLine.p2 -> comparedLine.p1.isOnSegment(this) || p2.isOnSegment(comparedLine)
            else -> this.intersectsLine(comparedLine)
        }

    private fun Zone.isNotAPolygon() = points.size < 3

    private fun calculateDistance(p1: Point2D, p2: Point2D) = hypot(p1.x - p2.x, p1.y - p2.y)

    private fun Point2D.isOnSegment(segment: Line2D) =
        abs(
            calculateDistance(segment.p1, this) + calculateDistance(this, segment.p2) -
                calculateDistance(segment.p1, segment.p2)
        ) < EPSILON

    private fun createLine2D(p1: Point, p2: Point) = Line2D.Double(p1.x, p1.y, p2.x, p2.y)
}
