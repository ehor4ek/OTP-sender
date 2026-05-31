package com.otpservice.service;

import com.otpservice.dao.UserDao;
import com.otpservice.model.User;
import com.otpservice.util.JwtUtil;
import org.mindrot.jbcrypt.BCrypt;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;

public class AuthService {
    private static final Logger logger = LoggerFactory.getLogger(AuthService.class);
    private final UserDao userDao = new UserDao();

    public User register(String login, String password, User.Role role) {
        if (userDao.findByLogin(login).isPresent()) {
            throw new IllegalArgumentException("User with login '" + login + "' already exists");
        }
        if (role == User.Role.ADMIN && userDao.adminExists()) {
            throw new IllegalArgumentException("Admin already exists. Only one admin is allowed.");
        }
        String hash = BCrypt.hashpw(password, BCrypt.gensalt());
        User user = new User(login, hash, role);
        userDao.save(user);
        logger.info("User registered: login={}, role={}", login, role);
        return user;
    }

    public String login(String login, String password) {
        Optional<User> userOpt = userDao.findByLogin(login);
        if (userOpt.isEmpty()) {
            throw new IllegalArgumentException("Invalid login or password");
        }
        User user = userOpt.get();
        if (!BCrypt.checkpw(password, user.getPasswordHash())) {
            throw new IllegalArgumentException("Invalid login or password");
        }
        String token = JwtUtil.generateToken(user);
        logger.info("User logged in: login={}", login);
        return token;
    }
}
