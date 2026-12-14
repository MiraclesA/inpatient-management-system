package com.example.hospital.controller;

import com.example.hospital.service.HospitalService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.http.ResponseEntity;

/**
 * 各功能控制器共用的基类。
 *
 * <p>只做一件事：把 HTTP 请求原样交给 HospitalService.handle 分发，再把返回值或异常包装成统一格式的
 * JSON 响应。这样每个功能控制器只需要声明自己管哪一段路径（如 /api/admissions），不用重复写包装逻辑。
 */
public abstract class ApiSupport {

  private final HospitalService service;

  // 构造方法注入：Spring 创建控制器时，会把管理好的业务服务传进来。
  protected ApiSupport(HospitalService service) {
    this.service = service;
  }

  /**
   * 子类（各功能控制器）的统一入口。
   *
   * <p>例如 /api/patients 去掉前 4 个字符后变成 /patients；HTTP 方法、查询参数和请求体一并交给服务层。
   */
  protected ResponseEntity<?> handle(
      HttpServletRequest request, String token, Map<String, Object> body) {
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
