package com.trailmate.system.service;

import com.trailmate.system.dto.request.LoginRequest;
import com.trailmate.system.dto.request.RegisterRequest;
import com.trailmate.system.dto.response.AuthResponse;
import com.trailmate.system.dto.response.UserInfoResponse;

public interface AuthService {

    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request, String clientIp);

    UserInfoResponse currentUser();

    void logout();
}
