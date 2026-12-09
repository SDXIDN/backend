package com.course.booking.room;

import com.course.booking.amenity.AmenityEntity;
import com.course.booking.booking.BookingEntity;
import com.course.booking.review.ReviewEntity;
import com.course.booking.venue.VenueEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import org.hibernate.envers.Audited;
import org.hibernate.envers.NotAudited;
import org.hibernate.envers.RelationTargetAuditMode;
import com.course.booking.audit.AuditableEntity;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Audited
@Table(name = "rooms")
@Getter
@Setter
@NoArgsConstructor
public class RoomEntity extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "capacity", nullable = false)
    private Integer capacity;

    @Column(name = "hourly_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal hourlyPrice;

    @Audited(targetAuditMode = RelationTargetAuditMode.NOT_AUDITED)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "venue_id", nullable = false)
    private VenueEntity venue;

    @NotAudited
    @OneToMany(mappedBy = "room")
    private Set<BookingEntity> bookings = new LinkedHashSet<>();

    @NotAudited
    @OneToMany(mappedBy = "room")
    private Set<ReviewEntity> reviews = new LinkedHashSet<>();

    /**
     * ManyToMany: власник зв'язку — кімната, таблиця зв'язку room_amenities.
     * Без cascade: зручності — довідникові дані, їх життєвий цикл не залежить від кімнати.
     */
    @NotAudited
    @ManyToMany
    @JoinTable(name = "room_amenities",
            joinColumns = @JoinColumn(name = "room_id"),
            inverseJoinColumns = @JoinColumn(name = "amenity_id"))
    private Set<AmenityEntity> amenities = new LinkedHashSet<>();
}
