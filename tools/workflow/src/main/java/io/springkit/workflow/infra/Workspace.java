package io.springkit.workflow.infra;

import com.google.gson.Gson;
import io.springkit.workflow.domain.Change;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public class Workspace {
  public final Commands cmd;
  public final Path root, dir;
  public final String target;
  public static final Gson JSON = new Gson();

  public Workspace(Path at) throws Exception {
    cmd = new Commands(at.toAbsolutePath());
    var common = Path.of(cmd.git("rev-parse", "--path-format=absolute", "--git-common-dir"));
    root = common.getParent();
    dir = Files.createDirectories(common.resolve("workflow"));
    var config = root.resolve(".workflow.properties");
    if (!Files.exists(config))
      config = Path.of(cmd.git("rev-parse", "--show-toplevel")).resolve(".workflow.properties");
    var props = new Properties();
    if (Files.exists(config))
      try (var in = Files.newInputStream(config)) {
        props.load(in);
      }
    if (props.containsKey("target")) target = props.getProperty("target");
    else {
      var local = cmd.run("git", "config", "--local", "--get", "workflow.target");
      target =
          switch (local.status()) {
            case 0 -> local.output();
            case 1 -> "main";
            default -> throw new IOException("workflow.target 설정을 읽을 수 없습니다");
          };
    }
    cmd.git("check-ref-format", "--branch", target);
  }

  public Path path(String id) {
    return root.resolve(".worktree").resolve(Change.valid(id));
  }

  public Path file(String id) {
    return dir.resolve(Change.valid(id) + ".json");
  }

  public Change get(String id) throws Exception {
    var c = JSON.fromJson(Files.readString(file(id)), Change.class);
    if (!c.id().equals(id)) throw new IOException("Change ID 불일치");
    return c;
  }

  public Change findByIdOrBranch(String selector) throws Exception {
    var id = Change.idFromBranchOrId(selector);
    if (!Change.isValidId(id) || !Files.exists(file(id))) return null;
    return get(id);
  }

  public List<Change> all() throws Exception {
    var result = new ArrayList<Change>();
    try (var files = Files.newDirectoryStream(dir, "*.json")) {
      for (var f : files) result.add(get(f.getFileName().toString().replace(".json", "")));
    }
    return result;
  }

  public void save(Change c) throws IOException {
    var tmp = Files.createTempFile(dir, "change", ".tmp");
    Files.writeString(tmp, JSON.toJson(c));
    Files.move(
        tmp, file(c.id()), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
  }

  public void verify(Change c) throws Exception {
    var at = new Commands(path(c.id()));
    if (!at.git("branch", "--show-current").equals(c.branch())
        || !Path.of(at.git("rev-parse", "--show-toplevel")).equals(at.cwd())
        || !Path.of(at.git("rev-parse", "--path-format=absolute", "--git-common-dir"))
            .equals(dir.getParent())) throw new IOException("작업 공간 불일치");
  }

  public void clean(Path path) throws Exception {
    if (!new Commands(path).git("status", "--porcelain").isEmpty())
      throw new IOException("미커밋 작업이 있습니다 " + path);
  }

  public Change select(String id) throws Exception {
    if (id == null) return current();
    Change c = get(id);
    verify(c);
    return c;
  }

  public Change current() throws Exception {
    var top = Path.of(cmd.git("rev-parse", "--show-toplevel"));
    var c = get(top.getFileName().toString());
    if (!path(c.id()).equals(top)) throw new IOException("관리 대상 작업 공간이 아닙니다");
    verify(c);
    return c;
  }
}
