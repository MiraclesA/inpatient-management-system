package com.example.hospital.controller;

import com.example.hospital.service.HospitalService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * 控制器是 HTTP 请求的入口，相当于接待窗口：收集请求，交给业务层，再包装响应。
 * @RestController 表示方法返回值会由 Spring 转成 JSON；类上的 /api 是统一路径前缀。
 */
@RestController
@RequestMapping("/api")
public class ApiController {
  private final HospitalService service;

  // 构造方法注入：Spring 创建控制器时，会把管理好的业务服务传进来。
  public ApiController(HospitalService service) {
    this.service = service;
  }

  // 接收 /api 下的请求。具体的 HTTP 方法和路径由 service.handle 再进行区分。
  @RequestMapping("/**")
  public ResponseEntity<?> dispatch(
      HttpServletRequest request,
      @RequestHeader(value = "Authorization", required = false) String token,
      @RequestBody(required = false) Map<String, Object> body) {
    try {
      // 例如 /api/patients 去掉前 4 个字符后变成 /patients；查询参数和请求体一并交给服务层。
      Object result =
          service.handle(
              request.getMethod(),
              request.getRequestURI().substring(4),
              request.getParameterMap(),
              token,
              body == null ? Map.of() : body);
      return ResponseEntity.ok(Map.of("code", 200, "message", "ok", "data", result));
    } catch (HospitalService.ApiException e) {
      // 业务异常携带合适的 HTTP 状态码，例如未登录 401、无权限 403。
      return ResponseEntity.status(e.status)
          .body(Map.of("code", e.status, "message", e.getMessage(), "data", ""));
    } catch (Exception e) {
      // 未预料到的异常返回通用信息，避免把内部错误细节直接展示给前端。
      return ResponseEntity.internalServerError()
          .body(Map.of("code", 500, "message", "服务器处理失败", "data", ""));
    }
  }
}
