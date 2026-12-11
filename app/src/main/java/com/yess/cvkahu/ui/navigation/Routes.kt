package com.yess.cvkahu.ui.navigation

import com.yess.cvkahu.domain.model.UserRoles

internal fun homeRouteForRole(role: String?): String? = when (role) {
    UserRoles.OWNER -> "owner"
    UserRoles.VET -> "vet"
    else -> null
}
