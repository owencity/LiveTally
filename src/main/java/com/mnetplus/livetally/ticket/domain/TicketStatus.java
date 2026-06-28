package com.mnetplus.livetally.ticket.domain;

/** 미사용/사용. DB에는 소문자 코드(unused|used)로 저장. 원자적 차감의 대상. */
public enum TicketStatus {
    UNUSED("unused"),
    USED("used");

    private final String code;

    TicketStatus(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }

    public static TicketStatus fromCode(String code) {
        for (TicketStatus s : values()) {
            if (s.code.equals(code)) {
                return s;
            }
        }
        throw new IllegalArgumentException("Unknown ticket status: " + code);
    }
}
