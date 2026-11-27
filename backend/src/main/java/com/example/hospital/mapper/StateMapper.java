package com.example.hospital.mapper;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.*;
import java.util.Map;
import org.springframework.stereotype.Repository;

/**
 * 文件存储层：把 JSON 文件读取成内存中的 Map，业务修改后再写回文件。
 * @Repository 让 Spring 管理这个对象。这里没有连接 MySQL，Mapper 只是项目中的存储类名称。
 */
@Repository
public class StateMapper {
  private final ObjectMapper json;
  private final Path file;
  private final Map<String, Object> state;

  public StateMapper(ObjectMapper json) throws IOException {
    this.json = json;
    // 优先使用环境变量指定的数据文件；未指定时使用相对当前工作目录的默认路径。
    file =
        Path.of(System.getenv().getOrDefault("HOSPITAL_DATA_PATH", "backend/data/state.json"))
            .toAbsolutePath();
    Files.createDirectories(file.getParent());
    // 已有文件就读取；第一次运行才用类路径中的 seed.json 初始化演示数据。
    // 已有文件解析失败会抛出异常，而不是用初始数据覆盖它。
    if (Files.exists(file)) {
      state = json.readValue(file.toFile(), new TypeReference<>() {});
    } else {
      try (var input = getClass().getResourceAsStream("/seed.json")) {
        if (input == null) throw new IOException("缺少初始演示数据");
        state = json.readValue(input, new TypeReference<>() {});
      }
      save();
    }
    // 检查业务必须用到的顶层集合，防止缺字段的数据继续进入业务流程。
    if (state == null
        || !state
            .keySet()
            .containsAll(
                java.util.Set.of(
                    "wards",
                    "patients",
                    "admissions",
                    "discharges",
                    "messages",
                    "treatmentPlans",
                    "checkRecords"))) throw new IOException("数据文件缺少必要字段");
  }

  /** 返回内存中的共享状态；调用方修改后还需调用 save() 才会写入文件。 */
  public Map<String, Object> state() {
    return state;
  }

  /** 先写临时文件，再替换正式文件，减少写入中断时破坏原文件的风险。 */
  public void save() throws IOException {
    Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
    json.writerWithDefaultPrettyPrinter().writeValue(tmp.toFile(), state);
    try {
      Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    } catch (AtomicMoveNotSupportedException e) {
      // 文件系统不支持原子替换时退回普通替换；这时不再保证原子性。
      Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
    }
  }
}
