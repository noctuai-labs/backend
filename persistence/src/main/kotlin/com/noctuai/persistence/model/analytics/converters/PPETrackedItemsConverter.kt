package com.noctuai.persistence.model.analytics.converters

import com.noctuai.commons.enums.PPETrackedItem
import com.noctuai.commons.utils.toEnumSet
import jakarta.persistence.AttributeConverter
import jakarta.persistence.Converter

@Converter(autoApply = true)
class PPETrackedItemsConverter : AttributeConverter<Set<PPETrackedItem>, String> {
    override fun convertToDatabaseColumn(values: Set<PPETrackedItem>): String =
        values.joinToString(VALUE_DELIMITER) { it.name }

    override fun convertToEntityAttribute(value: String): Set<PPETrackedItem> =
        value.split(VALUE_DELIMITER)
            .filter { it.isNotBlank() }
            .map { PPETrackedItem.valueOf(it) }
            .toEnumSet()

    companion object {
        private const val VALUE_DELIMITER = "|"
    }
}
