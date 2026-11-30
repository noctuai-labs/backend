package com.noctuai.persistence.model.analytics.converters

import com.noctuai.commons.types.Point
import com.noctuai.commons.types.Zone
import jakarta.persistence.AttributeConverter
import jakarta.persistence.Converter

private const val POLYGON_DELIMITER = "~"
private const val POINT_DELIMITER = "|"
private const val COORDINATES_DELIMITER = ";"

@Converter
class SingleZoneConverter : AttributeConverter<Zone, String> {
    override fun convertToDatabaseColumn(attribute: Zone): String = attribute.toDBString()

    override fun convertToEntityAttribute(dbData: String): Zone = createZoneFromDBString(dbData)
}

@Converter
class ZoneListConverter : AttributeConverter<List<Zone>, String> {

    override fun convertToDatabaseColumn(attribute: List<Zone>): String =
        attribute.joinToString(POLYGON_DELIMITER) { zone -> zone.toDBString() }

    override fun convertToEntityAttribute(dbData: String): List<Zone> =
        dbData.split(POLYGON_DELIMITER)
            .filter { it.isNotBlank() }
            .map { polygonString -> createZoneFromDBString(polygonString) }
}

private fun createZoneFromDBString(dbData: String) = Zone(
    dbData
        .split(POINT_DELIMITER)
        .filter { it.isNotBlank() }
        .map { pointString ->
            pointString.split(COORDINATES_DELIMITER).let { (x, y) ->
                Point(x.toDouble(), y.toDouble())
            }
        }
)

private fun Zone.toDBString() = points.joinToString(POINT_DELIMITER) { "${it.x}${COORDINATES_DELIMITER}${it.y}" }
