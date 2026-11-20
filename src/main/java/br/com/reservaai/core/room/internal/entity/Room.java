package br.com.reservaai.core.room.internal.entity;

import br.com.reservaai.core.room.internal.enums.RoomAvailability;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.ColumnDefault;

import java.util.UUID;

/**
 * Represents a room entity mapped to the {@code room} database table.
 * <p>
 * This class holds spatial and structural details about meeting or reservation spaces,
 * including seating capacity and physical location.
 * </p>

 * @author Luigi Barbieri Lombardo
 * @version 1.0
 */

@Entity
@Table(name = "room")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Room {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "capacity",nullable = false)
    private int capacity;

    @Column(name = "location",nullable = false)
    private String location;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @ColumnDefault("'AVAILABLE'")
    @Column(name = "availability", nullable = false)
    private RoomAvailability availability = RoomAvailability.AVAILABLE;
}
