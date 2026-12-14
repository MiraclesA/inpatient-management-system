package com.example.hospital.controller;

import com.example.hospital.service.HospitalService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * 消息与呼叫控制器：接收 /api/messages 下的请求。
 *
 * <p>站内消息、病人呼叫医护、定时提醒（如呼叫超时升级）都从这里进来，对应服务层是 MessageService。
 */
@RestController
@RequestMapping("/api/messages")
public class MessageController extends ApiSupport {

  public MessageController(HospitalService service) {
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
