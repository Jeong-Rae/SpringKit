package io.lyghtkit.workflow;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.util.Set;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;

class ChangeIdTest extends RepositoryTest {
  @Test
  void issuingAnIdDoesNotOpenASpace() throws Exception {
    assertEquals("C-1", developer.run("change id"));
    assertEquals("C-2", maintainer.run("change id"));
    assertEquals("", developer.run("space list"));
    developer.opens("C-2", "--goal", "G");
    assertEquals("C-3", developer.run("change id"));
  }

  @Test
  void agentsShareTheSequenceAcrossWorktrees() throws Exception {
    Files.writeString(
        repo.resolve(".workflow.toml"), "target = 'main'\n[change]\nprefix = 'lk-'\n");
    var other = maintainer.opens("lk-84", "--goal", "workflow");
    Files.writeString(other.directory().resolve(".workflow.toml"), "target = 'main'\n");
    try (var pool = Executors.newFixedThreadPool(2)) {
      var one = pool.submit(() -> developer.run("change id"));
      var two = pool.submit(() -> other.run("change id"));
      assertEquals(Set.of("lk-85", "lk-86"), Set.of(one.get(), two.get()));
    }
    assertEquals("lk-87", other.run("change id"));
  }
}
