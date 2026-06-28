package com.mnetplus.livetally.ticket.domain;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** TicketType <-> 소문자 코드(free|paid). DB CHECK 제약과 일치. */
@Converter(autoApply = true)
public class TicketTypeConverter implements AttributeConverter<TicketType, String> {

    @Override
    public String convertToDatabaseColumn(TicketType attribute) {
        return attribute == null ? null : attribute.code();
    }

    @Override
    public TicketType convertToEntityAttribute(String dbData) {
        return dbData == null ? null : TicketType.fromCode(dbData);
    }
}
