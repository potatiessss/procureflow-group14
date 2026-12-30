package com.procureflow.workflow.osgi;

import com.procureflow.workflow.impl.UserDirectory;

import java.util.List;
import java.util.Optional;

/** The OSGi version has no login or users table, so it uses the same demo users as Module 4. */
class DemoUserDirectory implements UserDirectory {

    private static final List<UserAccount> USERS = List.of(
            new UserAccount("officer1", "EMPLOYEE", true),
            new UserAccount("officer2", "EMPLOYEE", true),
            new UserAccount("manager1", "MANAGER", true),
            new UserAccount("admin1", "ADMIN", true));

    @Override
    public Optional<UserAccount> findUser(String username) {
        return USERS.stream().filter(user -> user.username().equals(username)).findFirst();
    }

    @Override
    public List<String> findActiveUsernames(String role) {
        return USERS.stream().filter(user -> user.role().equals(role)).map(UserAccount::username).toList();
    }
}
