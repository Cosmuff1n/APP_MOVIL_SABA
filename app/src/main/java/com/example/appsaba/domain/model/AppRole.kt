package com.example.appsaba.domain.model

enum class AppRole {
    CUSTOMER,
    PARKING_LEADER,
    MAINTENANCE_TEAM,
    ADMIN,
    UNASSIGNED;

    companion object {

        fun fromGroups(groups: Collection<String>): AppRole {
            val recognizedRoles = entries.filter { role ->
                role != UNASSIGNED && role.name in groups
            }

            return recognizedRoles.singleOrNull() ?: UNASSIGNED
        }
    }
}
