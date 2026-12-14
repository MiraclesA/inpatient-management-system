package com.example.hospital.controller;

import com.example.hospital.service.HospitalService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * 出院控制器：接收 /api/discharges 下的请求。
 *
 * <p>病人提交出院申请、管理员审核出院都从这里进来，对应服务层是 DischargeService。
 */
@RestController
@RequestMapping("/api/discharges")
public class DischargeController extends ApiSupport {

  public DischargeController(HospitalService service) {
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
