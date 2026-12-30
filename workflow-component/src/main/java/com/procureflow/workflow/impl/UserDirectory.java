package com.procureflow.workflow.impl;

import java.util.List;
import java.util.Optional;

/** Tells this module who the users are, without depending on how they are stored. */
public interface UserDirectory {

    record UserAccount(String username, String role, boolean active) {
    }

    Optional<UserAccount> findUser(String username);

    List<String> findActiveUsernames(String role);
}
