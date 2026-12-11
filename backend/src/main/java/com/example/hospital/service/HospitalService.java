package com.example.hospital.service;

import com.example.hospital.entity.User;
import com.example.hospital.mapper.StateMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Service;

/**
 * 业务总入口：先处理公开请求，再验证身份，最后交给相应业务类。
 * 每个业务类只处理自己的业务；数据共享和并发仍由此入口统一管理。
 */
@Service
public class HospitalService {
  /** 业务错误由控制器转换为对应的 HTTP 状态码和提示。 */
  public static class ApiException extends RuntimeException {
    public final int status;
    public ApiException(int status, String message) { super(message); this.status = status; }
  }

  private final AuthService auth;
  private final PatientService patients;
  private final AdmissionService admissions;
  private final DischargeService discharges;
  private final MessageService messages;
  private final CheckService checks;
  private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

  public HospitalService(StateMapper mapper, ObjectMapper json) {
    auth = new AuthService(mapper, json);
    patients = new PatientService(mapper);
    admissions = new AdmissionService(mapper);
    discharges = new DischargeService(mapper);
    messages = new MessageService(mapper);
    checks = new CheckService(mapper);
  }

  @PostConstruct
  public void startTimers() {
    scheduler.scheduleWithFixedDelay(this::completeDueTimers, 0, 1, TimeUnit.SECONDS);
  }

  @PreDestroy
  public void stopTimers() { scheduler.shutdownNow(); }

  // 和 handle 使用同一把锁，避免提醒任务与请求同时修改共享数据。
  private synchronized void completeDueTimers() { messages.completeDueTimers(); }

  /** Controller 从这里进入；返回值随后会被 Controller 包装成 JSON。 */
  public synchronized Object handle(String method, String path, Map<String, String[]> params,
      String header, Map<String, Object> body) throws Exception {
    Object result = auth.login(method, path, body);
    if (result != HospitalSupport.UNHANDLED) return result;
    result = patients.handlePublic(method, path, body);
    if (result != HospitalSupport.UNHANDLED) return result;
    result = admissions.handlePublic(method, path, body);
    if (result != HospitalSupport.UNHANDLED) return result;
    result = discharges.handlePublic(method, path, body);
    if (result != HospitalSupport.UNHANDLED) return result;
    result = messages.handlePublic(method, path, body);
    if (result != HospitalSupport.UNHANDLED) return result;

    // 公开接口之外的请求都要先验证令牌；业务类还会检查具体角色。
    User user = auth.authenticate(header);
    result = patients.handleAuthenticated(method, path, params, user, body);
    if (result != HospitalSupport.UNHANDLED) return result;
    result = admissions.handleAuthenticated(method, path, params, user, body);
    if (result != HospitalSupport.UNHANDLED) return result;
    result = discharges.handleAuthenticated(method, path, params, user, body);
    if (result != HospitalSupport.UNHANDLED) return result;
    result = messages.handleAuthenticated(method, path, params, user, body);
    if (result != HospitalSupport.UNHANDLED) return result;
    result = checks.handleAuthenticated(method, path, params, user, body);
    if (result != HospitalSupport.UNHANDLED) return result;
    throw new ApiException(404, "接口不存在");
  }
}
