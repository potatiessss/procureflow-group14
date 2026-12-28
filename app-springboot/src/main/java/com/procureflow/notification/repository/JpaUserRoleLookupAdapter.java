package com.procureflow.notification.repository;

import com.procureflow.notification.impl.UserRoleLookup;
import com.workflow.repository.UserRepository;

import java.util.Optional;

// Looks up a user's role in the base app's users table.
public class JpaUserRoleLookupAdapter implements UserRoleLookup {

    private final UserRepository userRepository;

    public JpaUserRoleLookupAdapter(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public Optional<String> findRole(String username) {
        return userRepository.findByUsername(username).map(user -> user.getRole().name());
    }
}
