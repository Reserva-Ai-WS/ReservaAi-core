/**
 * Shared module.
 * Contains resources used by all modules, such as base exceptions,
 * global error handling and general configuration.
 * It is an open module, so all its subpackages are visible to other modules,
 * and it must never depend on any business module.
 *
 * @since v1.0
 * @author Vinícius Gabriel Zick
 */
@org.springframework.modulith.ApplicationModule(
        type = ApplicationModule.Type.OPEN
)

package br.com.reservaai.core.shared;

import org.springframework.modulith.ApplicationModule;