package com.luxeretail.user_service.dto;

import com.luxeretail.user_service.model.UserRole;
import jakarta.validation.constraints.NotNull;

public record RoleUpdateRequest(@NotNull UserRole role) {
}
