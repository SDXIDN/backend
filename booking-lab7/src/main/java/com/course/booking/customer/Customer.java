package com.course.booking.customer;

import com.course.booking.common.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Модель 3: клієнт, який бронює кімнати та залишає відгуки. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Customer extends BaseEntity {
    private String fullName;
    private String email;
    private String phone;
}
