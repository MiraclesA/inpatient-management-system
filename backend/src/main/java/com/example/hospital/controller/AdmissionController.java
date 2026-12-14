package com.example.hospital.controller;

import com.example.hospital.service.HospitalService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * 住院申请控制器：接收 /api/admissions 下的请求。
 *
 * <p>病人提交住院申请、管理员审核并分配病床都从这里进来，对应服务层是 AdmissionService。
 */
@RestController
@RequestMapping("/api/admissions")
public class AdmissionController extends ApiSupport {

  public AdmissionController(HospitalService service) {
    super(service);
  }

  @RequestMapping("/**")
  public ResponseEntity<?> dispatch(
      HttpServletRequest request,
      @RequestHeader(value = "Authorization", required = false) String token,
      @RequestBody(required = false) Map<String, Object> body) {
    return handle(request, token, body);
  }
}
