package io.springkit.workflow;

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
        repo.resolve(".workflow.toml"), "target = 'main'\n[change]\nprefix = 'sk-'\n");
    var other = maintainer.opens("sk-84", "--goal", "workflow");
    Files.writeString(other.directory().resolve(".workflow.toml"), "target = 'main'\n");
    try (var pool = Executors.newFixedThreadPool(2)) {
      var one = pool.submit(() -> developer.run("change id"));
      var two = pool.submit(() -> other.run("change id"));
      assertEquals(Set.of("sk-85", "sk-86"), Set.of(one.get(), two.get()));
    }
    assertEquals("sk-87", other.run("change id"));
  }
}
