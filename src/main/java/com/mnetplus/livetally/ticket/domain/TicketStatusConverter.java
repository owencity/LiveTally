package com.mnetplus.livetally.ticket.domain;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** TicketStatus <-> 소문자 코드(unused|used). DB CHECK 제약과 일치. */
@Converter(autoApply = true)
public class TicketStatusConverter implements AttributeConverter<TicketStatus, String> {

    @Override
    public String convertToDatabaseColumn(TicketStatus attribute) {
        return attribute == null ? null : attribute.code();
    }

    @Override
    public TicketStatus convertToEntityAttribute(String dbData) {
        return dbData == null ? null : TicketStatus.fromCode(dbData);
    }
}
