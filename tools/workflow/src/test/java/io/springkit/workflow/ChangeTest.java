package io.springkit.workflow;

import static org.junit.jupiter.api.Assertions.*;

import io.springkit.workflow.domain.Change;
import org.junit.jupiter.api.Test;

class ChangeTest {
  @Test
  void base() {
    assertEquals("main", new Change("A", "G", null, null, null).base("main"));
    assertThrows(IllegalArgumentException.class, () -> new Change("A", "G", "G", "A", null));
    assertThrows(IllegalArgumentException.class, () -> Change.valid("../x"));
  }
}
