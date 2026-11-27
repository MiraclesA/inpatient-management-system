package com.example.hospital.controller;

import com.example.hospital.service.HospitalService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** 统一接收前端 API 请求，业务校验由服务层负责。 */
@RestController
@RequestMapping("/api")
public class ApiController {
  private final HospitalService service;

  public ApiController(HospitalService service) {
    this.service = service;
  }

  @RequestMapping("/**")
  public ResponseEntity<?> dispatch(
      HttpServletRequest request,
      @RequestHeader(value = "Authorization", required = false) String token,
      @RequestBody(required = false) Map<String, Object> body) {
    try {
      Object result =
          service.handle(
              request.getMethod(),
              request.getRequestURI().substring(4),
              request.getParameterMap(),
              token,
              body == null ? Map.of() : body);
      return ResponseEntity.ok(Map.of("code", 200, "message", "ok", "data", result));
    } catch (HospitalService.ApiException e) {
      return ResponseEntity.status(e.status)
          .body(Map.of("code", e.status, "message", e.getMessage(), "data", ""));
    } catch (Exception e) {
      return ResponseEntity.internalServerError()
          .body(Map.of("code", 500, "message", "服务器处理失败", "data", ""));
    }
  }
}
