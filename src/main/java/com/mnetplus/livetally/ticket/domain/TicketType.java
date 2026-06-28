package com.mnetplus.livetally.ticket.domain;

/** 무료/유료 티켓. DB에는 소문자 코드(free|paid)로 저장 (RFC 6 데이터 모델). */
public enum TicketType {
    FREE("free"),
    PAID("paid");

    private final String code;

    TicketType(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }

    public static TicketType fromCode(String code) {
        for (TicketType t : values()) {
            if (t.code.equals(code)) {
                return t;
            }
        }
        throw new IllegalArgumentException("Unknown ticket type: " + code);
    }
}
