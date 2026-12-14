/**
 * Shared kernel: value objects (Money), the error vocabulary and cross-cutting web concerns.
 * It is an OPEN module so every module may use it; it must never depend on a business module.
 */
@ApplicationModule(type = ApplicationModule.Type.OPEN)
package com.moneytransfer.shared;

import org.springframework.modulith.ApplicationModule;
