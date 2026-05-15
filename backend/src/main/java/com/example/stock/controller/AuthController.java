package com.example.stock.controller;

import com.example.stock.dto.*;
import com.example.stock.entity.User;
import com.example.stock.service.AsyncStockUpdateService;
import com.example.stock.service.CaptchaService;
import com.example.stock.service.JwtService;
import com.example.stock.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Base64;

@Slf4j
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Validated
public class AuthController {

    private final UserService userService;
    private final JwtService jwtService;
    private final CaptchaService captchaService;
    private final AsyncStockUpdateService asyncStockUpdateService;

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<User>> register(@RequestBody @Validated RegisterRequest request) {
        try {
            User user = userService.register(request);
            return ResponseEntity.ok(ApiResponse.success("注册成功", user));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>> login(@RequestBody @Validated LoginRequest request) {
        if (!captchaService.validateCaptcha(request.getCaptchaId(), request.getCaptchaCode())) {
            return ResponseEntity.badRequest().body(ApiResponse.error("验证码错误"));
        }

        User user = userService.findByUsername(request.getUsername())
                .orElse(null);

        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.error("用户名或密码错误"));
        }

        if (!userService.validatePassword(user, request.getPassword())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.error("用户名或密码错误"));
        }

        if (!user.getIsActive()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.error("账号已被禁用"));
        }

        String token = jwtService.generateToken(user.getId(), user.getUsername(), user.getRole());

        LoginResponse response = LoginResponse.builder()
                .token(token)
                .username(user.getUsername())
                .role(user.getRole())
                .expiresIn(jwtService.getExpiration())
                .build();

        // 异步更新股票数据（不阻塞登录响应）
        asyncStockUpdateService.updateStockDataAfterLogin(user.getUsername());

        return ResponseEntity.ok(ApiResponse.success("登录成功，正在更新股票数据...", response));
    }

    @GetMapping("/userinfo")
    public ResponseEntity<ApiResponse<UserResponse>> getUserInfo(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(ApiResponse.error("未授权，请重新登录"));
            }

            String token = authHeader.replace("Bearer ", "");

            if (!jwtService.validateToken(token)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(ApiResponse.error("令牌无效或已过期，请重新登录"));
            }

            String username = jwtService.getUsernameFromToken(token);

            User user = userService.findByUsername(username)
                    .orElseThrow(() -> new IllegalArgumentException("用户不存在"));

            UserResponse response = UserResponse.builder()
                    .id(user.getId())
                    .username(user.getUsername())
                    .email(user.getEmail())
                    .role(user.getRole())
                    .isActive(user.getIsActive())
                    .createdAt(user.getCreatedAt())
                    .build();

            return ResponseEntity.ok(ApiResponse.success("获取成功", response));
        } catch (IllegalArgumentException e) {
            log.error("获取用户信息失败: {}", e.getMessage());
            if ("用户不存在".equals(e.getMessage())) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(ApiResponse.error("用户不存在，请重新登录"));
            }
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            log.error("获取用户信息失败", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("服务器错误，请稍后重试"));
        }
    }

    @PutMapping("/update-email")
    public ResponseEntity<ApiResponse<UserResponse>> updateEmail(
            @RequestHeader("Authorization") String authHeader,
            @RequestBody UpdateEmailRequest request) {
        try {
            String username = getUsernameFromAuth(authHeader);
            if (username == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(ApiResponse.error("未授权，请重新登录"));
            }

            User user = userService.updateEmail(username, request.getEmail());

            UserResponse response = buildUserResponse(user);
            return ResponseEntity.ok(ApiResponse.success("邮箱更新成功", response));
        } catch (IllegalArgumentException e) {
            log.error("更新邮箱失败: {}", e.getMessage());
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            log.error("更新邮箱失败", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("服务器错误，请稍后重试"));
        }
    }

    @PutMapping("/change-password")
    public ResponseEntity<ApiResponse<String>> changePassword(
            @RequestHeader("Authorization") String authHeader,
            @RequestBody ChangePasswordRequest request) {
        try {
            String username = getUsernameFromAuth(authHeader);
            if (username == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(ApiResponse.error("未授权，请重新登录"));
            }

            userService.changePassword(username, request.getOldPassword(), request.getNewPassword());
            return ResponseEntity.ok(ApiResponse.success("密码修改成功，请重新登录", null));
        } catch (IllegalArgumentException e) {
            log.error("修改密码失败: {}", e.getMessage());
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            log.error("修改密码失败", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("服务器错误，请稍后重试"));
        }
    }

    private String getUsernameFromAuth(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return null;
        }
        String token = authHeader.replace("Bearer ", "");
        if (!jwtService.validateToken(token)) {
            return null;
        }
        return jwtService.getUsernameFromToken(token);
    }

    private UserResponse buildUserResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .role(user.getRole())
                .isActive(user.getIsActive())
                .createdAt(user.getCreatedAt())
                .build();
    }

    @GetMapping("/captcha")
    public ResponseEntity<CaptchaResponse> getCaptcha() {
        String captchaId = captchaService.generateCaptcha();
        try {
            byte[] imageBytes = captchaService.generateCaptchaImage(captchaId);
            String base64Image = Base64.getEncoder().encodeToString(imageBytes);

            CaptchaResponse response = CaptchaResponse.builder()
                    .captchaId(captchaId)
                    .captchaImage("data:image/png;base64," + base64Image)
                    .build();

            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            log.error("Failed to generate captcha", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}