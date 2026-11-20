package com.example.kombat.dto;

import java.util.List;

/** ผู้เล่น 1 ส่งชนิดมินเนี่ยนแล้ว รอผู้เล่น 2 ยืนยัน */
public record KindsProposedResponse(String status, List<KindDTO> kinds) {
    public static KindsProposedResponse of(List<KindDTO> kinds) {
        return new KindsProposedResponse("KINDS_PROPOSED", kinds);
    }
}
