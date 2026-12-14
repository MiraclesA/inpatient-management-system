package com.example.hospital.controller;

import com.example.hospital.service.HospitalService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * 认证控制器：只接收 /api/auth 下的请求（登录）。
 *
 * <p>控制器是 HTTP 请求的入口，相当于接待窗口：收集请求，交给业务层，再包装响应。
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController extends ApiSupport {

  public AuthController(HospitalService service) {
    super(service);
  }

  // 接收 /api/auth 下的请求，具体是登录还是别的，由服务层按路径区分。
  @RequestMapping("/**")
  public ResponseEntity<?> dispatch(
      HttpServletRequest request,
      @RequestHeader(value = "Authorization", required = false) String token,
      @RequestBody(required = false) Map<String, Object> body) {
    return handle(request, token, body);
  }
}
