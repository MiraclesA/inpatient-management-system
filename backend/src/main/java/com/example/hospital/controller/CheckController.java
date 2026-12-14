package com.example.hospital.controller;

import com.example.hospital.service.HospitalService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * 检查记录控制器：接收 /api/checks 下的请求。
 *
 * <p>给病人开检查单、查询检查记录都从这里进来，对应服务层是 CheckService。
 */
@RestController
@RequestMapping("/api/checks")
public class CheckController extends ApiSupport {

  public CheckController(HospitalService service) {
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
