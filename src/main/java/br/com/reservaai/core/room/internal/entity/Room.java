package br.com.reservaai.core.room.internal.entity;

import jakarta.persistence.*;
import lombok.*;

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
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Room {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "capacity",nullable = false)
    private int capacity;

    @Column(name = "location",nullable = false)
    private String location;
}
