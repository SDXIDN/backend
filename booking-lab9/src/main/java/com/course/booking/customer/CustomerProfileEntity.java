package com.course.booking.customer;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * OneToOne із спільним первинним ключем (@MapsId): customer_profiles.customer_id є одночасно PK і FK на customers.
 * Зв'язок односпрямований: зворотний @OneToOne на CustomerEntity навмисно не додано, бо inverse-сторона
 * OneToOne не може бути LAZY без bytecode enhancement і породжувала б додатковий запит (ще один N+1) на кожного клієнта.
 */
@Entity
@Table(name = "customer_profiles")
@Getter
@Setter
@NoArgsConstructor
public class CustomerProfileEntity {

    @Id
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "customer_id")
    private CustomerEntity customer;

    @Column(name = "preferred_language", nullable = false, length = 8)
    private String preferredLanguage;

    @Column(name = "loyalty_points", nullable = false)
    private Integer loyaltyPoints;

    @Column(name = "notes", length = 500)
    private String notes;
}
