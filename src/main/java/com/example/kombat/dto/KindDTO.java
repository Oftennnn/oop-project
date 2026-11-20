package com.example.kombat.dto;

/** ชนิดมินเนี่ยนที่ตกลงกันตอน setup: ชื่อ, defense factor (จำนวนเต็ม), กลยุทธ์ */
public record KindDTO(String name, long defense, String strategy) {
}
