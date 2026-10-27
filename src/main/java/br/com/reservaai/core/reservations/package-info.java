@org.springframework.modulith.ApplicationModule(
        displayName = "Reservations",
        allowedDependencies = { "identity", "room", "devices", "shared" }
)
package br.com.reservaai.core.reservations;