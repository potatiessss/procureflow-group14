package com.procureflow.notification.impl;

import java.util.Optional;

// Tells this module which role a user has, without depending on how users are stored.
public interface UserRoleLookup {

    // The user's role (ADMIN, MANAGER or EMPLOYEE), or empty if the user is unknown.
    Optional<String> findRole(String username);
}
