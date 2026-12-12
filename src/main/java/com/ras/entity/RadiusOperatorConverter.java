package com.ras.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * Stores {@link RadiusOperator} as its literal symbol ({@code ":="}, {@code "=="}...)
 * in the {@code CHAR(2)} op column, because that is what rlm_sql reads.
 * MySQL pads CHAR columns on storage and strips trailing spaces on read, so
 * one-character operators such as {@code "="} round-trip cleanly.
 */
@Converter(autoApply = true)
public class RadiusOperatorConverter implements AttributeConverter<RadiusOperator, String> {

    @Override
    public String convertToDatabaseColumn(RadiusOperator attribute) {
        return attribute == null ? null : attribute.symbol();
    }

    @Override
    public RadiusOperator convertToEntityAttribute(String dbData) {
        return dbData == null ? null : RadiusOperator.fromSymbol(dbData);
    }
}
