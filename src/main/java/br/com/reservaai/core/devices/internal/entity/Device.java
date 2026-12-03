package br.com.reservaai.core.devices.internal.entity;

import br.com.reservaai.core.devices.enums.DeviceAvailability;
import br.com.reservaai.core.devices.enums.DeviceCategories;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.ColumnDefault;

import java.util.UUID;

/**
 * Represents a device entity persisted in the database.
 *
 * @since v1.0
 * @author Enzo Venturi
 */
@Entity
@Table(name = "device")
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
public class Device {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "category",
            nullable = false
    )
    private DeviceCategories deviceCategories;

    @Column(
            name = "serial_number",
            unique = true,
            nullable = false
    )
    private String serialNumber;

    /**
     * Current availability of the device. Defaults to {@link DeviceAvailability#AVAILABLE}
     * when the device is registered.
     */
    @Builder.Default
    @Enumerated(EnumType.STRING)
    @ColumnDefault("'AVAILABLE'")
    @Column(
            name = "availability",
            nullable = false
    )
    private DeviceAvailability deviceAvailability = DeviceAvailability.AVAILABLE;
}
