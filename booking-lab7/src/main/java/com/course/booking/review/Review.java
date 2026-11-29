package com.course.booking.review;

import com.course.booking.common.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Модель 5: відгук клієнта про кімнату (оцінка 1–5). */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Review extends BaseEntity {
    private Long roomId;
    private Long customerId;
    private Integer rating;
    private String comment;
}
