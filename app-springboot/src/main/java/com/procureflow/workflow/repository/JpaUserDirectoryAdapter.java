package com.procureflow.workflow.repository;

import com.procureflow.workflow.impl.UserDirectory;
import com.workflow.entity.User;
import com.workflow.enums.Role;
import com.workflow.repository.UserRepository;

import java.util.List;
import java.util.Optional;

/** Reads users and roles from the base app's users table. */
public class JpaUserDirectoryAdapter implements UserDirectory {

    private final UserRepository userRepository;

    public JpaUserDirectoryAdapter(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public Optional<UserAccount> findUser(String username) {
        return userRepository.findByUsername(username)
                .map(user -> new UserAccount(user.getUsername(), user.getRole().name(), user.isActive()));
    }

    @Override
    public List<String> findActiveUsernames(String role) {
        return userRepository.findByRole(Role.valueOf(role)).stream()
                .filter(User::isActive)
                .map(User::getUsername)
                .toList();
    }
}
