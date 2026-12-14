package com.example.hospital.controller;

import com.example.hospital.service.HospitalService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * 病人与病房控制器：接收 /api/patients、/api/wards、/api/beds、/api/public、/api/treatment 下的请求。
 *
 * <p>病人总览、按条件筛选、病房平面图、空床查询、治疗情况单都从这里进来，对应服务层是 PatientService。
 */
@RestController
@RequestMapping({"/api/patients", "/api/wards", "/api/beds", "/api/public", "/api/treatment"})
public class PatientController extends ApiSupport {

  public PatientController(HospitalService service) {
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
