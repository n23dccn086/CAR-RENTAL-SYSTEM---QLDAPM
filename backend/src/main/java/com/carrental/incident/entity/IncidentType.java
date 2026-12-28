package com.carrental.incident.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum IncidentType {
    ACCIDENT("Tai nạn / va chạm"),
    BREAKDOWN("Xe hỏng"),
    DELAY("Trễ giờ"),
    OTHER("Sự cố khác");

    private final String description;
}
